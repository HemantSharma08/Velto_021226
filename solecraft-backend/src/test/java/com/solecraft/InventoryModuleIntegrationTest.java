package com.solecraft;

import static org.hamcrest.Matchers.greaterThanOrEqualTo;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

import com.solecraft.role.entity.RoleName;
import com.solecraft.user.service.UserRoleService;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class InventoryModuleIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private UserRoleService userRoleService;

    private String login(String email, String password) throws Exception {
        String body = """
                {
                  "email": "%s",
                  "password": "%s"
                }
                """.formatted(email, password);

        MvcResult result = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk())
                .andReturn();

        return objectMapper.readTree(result.getResponse().getContentAsString())
                .get("accessToken").asText();
    }

    @Test
    void stockInStockOutAdjustAndAuditHistory_shouldWorkAndPreventNegativeStock() throws Exception {
        String adminToken = login("admin@solecraft.com", "Admin@123");

        userRoleService.createUser("Inv Mgr", "invmgr.test@solecraft.com", "InvMgr@123", RoleName.INVENTORY_MANAGER);
        String invMgrToken = login("invmgr.test@solecraft.com", "InvMgr@123");

        // Create category + product with 2 variants (one low stock=3, one out of stock=0)
        MvcResult catRes = mockMvc.perform(post("/api/v1/admin/categories")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Running Lab\",\"description\":\"Performance running\"}"))
                .andExpect(status().isCreated())
                .andReturn();
        Long categoryId = objectMapper.readTree(catRes.getResponse().getContentAsString()).get("id").asLong();

        MvcResult prodRes = mockMvc.perform(post("/api/v1/admin/products")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "Solecraft Tempo 2",
                                  "slug": "solecraft-tempo-2",
                                  "price": 5999.00,
                                  "brand": "Solecraft",
                                  "categoryId": %d,
                                  "variants": [
                                    { "sku": "SC-TMP-9-RED", "size": "9", "color": "Red", "stockQuantity": 3 },
                                    { "sku": "SC-TMP-10-BLK", "size": "10", "color": "Black", "stockQuantity": 0 }
                                  ]
                                }
                                """.formatted(categoryId)))
                .andExpect(status().isCreated())
                .andReturn();

        JsonNode prodNode = objectMapper.readTree(prodRes.getResponse().getContentAsString());
        Long variant1Id = prodNode.get("variants").get(0).get("id").asLong();

        // Inventory Manager adds 10 units via stock-in (3 -> 13)
        mockMvc.perform(post("/api/v1/inventory/stock-in")
                        .header("Authorization", "Bearer " + invMgrToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "variantId": %d,
                                  "quantity": 10,
                                  "reason": "Supplier shipment batch #101"
                                }
                                """.formatted(variant1Id)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.previousQuantity").value(3))
                .andExpect(jsonPath("$.quantityChanged").value(10))
                .andExpect(jsonPath("$.newQuantity").value(13))
                .andExpect(jsonPath("$.transactionType").value("STOCK_IN"))
                .andExpect(jsonPath("$.performedByEmail").value("invmgr.test@solecraft.com"));

        // Reduce 9 units by SKU (13 -> 4, triggers LOW_STOCK status since threshold=5)
        mockMvc.perform(post("/api/v1/inventory/stock-out")
                        .header("Authorization", "Bearer " + invMgrToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "sku": "SC-TMP-9-RED",
                                  "quantity": 9,
                                  "reason": "Retail pop-up allocation"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.previousQuantity").value(13))
                .andExpect(jsonPath("$.quantityChanged").value(-9))
                .andExpect(jsonPath("$.newQuantity").value(4))
                .andExpect(jsonPath("$.transactionType").value("STOCK_OUT"));

        // Attempt reduction beyond available stock (4 < 10) -> 409 Conflict
        mockMvc.perform(post("/api/v1/inventory/stock-out")
                        .header("Authorization", "Bearer " + invMgrToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "variantId": %d,
                                  "quantity": 10,
                                  "reason": "Invalid over-reduction"
                                }
                                """.formatted(variant1Id)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error").value("INSUFFICIENT_STOCK"));

        // Verify SKU lookup shows LOW_STOCK
        mockMvc.perform(get("/api/v1/inventory/sku/SC-TMP-9-RED")
                        .header("Authorization", "Bearer " + invMgrToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.stockQuantity").value(4))
                .andExpect(jsonPath("$.stockStatus").value("LOW_STOCK"));

        // Verify low-stock & out-of-stock endpoints
        mockMvc.perform(get("/api/v1/inventory/low-stock")
                        .header("Authorization", "Bearer " + invMgrToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[*].sku", hasItem("SC-TMP-9-RED")));

        mockMvc.perform(get("/api/v1/inventory/out-of-stock")
                        .header("Authorization", "Bearer " + invMgrToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[*].sku", hasItem("SC-TMP-10-BLK")));

        // Adjust stock via SET (4 -> 20)
        mockMvc.perform(post("/api/v1/inventory/adjustments")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "variantId": %d,
                                  "operation": "SET",
                                  "quantity": 20,
                                  "reason": "Monthly warehouse stock count"
                                }
                                """.formatted(variant1Id)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.previousQuantity").value(4))
                .andExpect(jsonPath("$.quantityChanged").value(16))
                .andExpect(jsonPath("$.newQuantity").value(20))
                .andExpect(jsonPath("$.transactionType").value("ADJUSTMENT"));

        // Verify transaction history has 3 movements for variant1Id
        mockMvc.perform(get("/api/v1/inventory/transactions")
                        .param("variantId", variant1Id.toString())
                        .header("Authorization", "Bearer " + invMgrToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(3)));

        // Verify summary endpoint
        mockMvc.perform(get("/api/v1/inventory/summary")
                        .header("Authorization", "Bearer " + invMgrToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.activeVariants", greaterThanOrEqualTo(2)));
    }

    @Test
    void granularAuthorization_shouldRestrictManagerOrderManagerAndCustomer() throws Exception {
        userRoleService.createUser("Pure Mgr", "puremgr.test@solecraft.com", "Mgr@1234", RoleName.MANAGER);
        userRoleService.createUser("Order Mgr", "ordermgr.test@solecraft.com", "OrdMgr@123", RoleName.ORDER_MANAGER);

        String pureMgrToken = login("puremgr.test@solecraft.com", "Mgr@1234");
        String orderMgrToken = login("ordermgr.test@solecraft.com", "OrdMgr@123");
        String customerToken = login("customer@solecraft.com", "Customer@123");

        // MANAGER (without INVENTORY_MANAGER) can read inventory & summary
        mockMvc.perform(get("/api/v1/inventory")
                        .header("Authorization", "Bearer " + pureMgrToken))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/v1/inventory/summary")
                        .header("Authorization", "Bearer " + pureMgrToken))
                .andExpect(status().isOk());

        // MANAGER (without INVENTORY_MANAGER) cannot mutate stock -> 403
        mockMvc.perform(post("/api/v1/inventory/adjustments")
                        .header("Authorization", "Bearer " + pureMgrToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "variantId": 1,
                                  "operation": "ADD",
                                  "quantity": 5,
                                  "reason": "Unauthorized attempt"
                                }
                                """))
                .andExpect(status().isForbidden());

        // ORDER_MANAGER cannot access inventory endpoints -> 403
        mockMvc.perform(get("/api/v1/inventory")
                        .header("Authorization", "Bearer " + orderMgrToken))
                .andExpect(status().isForbidden());

        // CUSTOMER cannot access inventory endpoints -> 403
        mockMvc.perform(get("/api/v1/inventory")
                        .header("Authorization", "Bearer " + customerToken))
                .andExpect(status().isForbidden());
    }
}
