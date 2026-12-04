package com.solecraft;

import static org.hamcrest.Matchers.hasSize;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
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

import com.solecraft.product.repository.ProductVariantRepository;
import com.solecraft.role.entity.RoleName;
import com.solecraft.user.service.UserRoleService;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class OrderModuleIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private UserRoleService userRoleService;

    @Autowired
    private ProductVariantRepository variantRepository;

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

    private Long setupProductWithStock(String adminToken, String slug, String sku, int stock) throws Exception {
        MvcResult catRes = mockMvc.perform(post("/api/v1/admin/categories")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Cat " + slug + "\",\"description\":\"Order test category\"}"))
                .andExpect(status().isCreated())
                .andReturn();
        Long categoryId = objectMapper.readTree(catRes.getResponse().getContentAsString()).get("id").asLong();

        MvcResult prodRes = mockMvc.perform(post("/api/v1/admin/products")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "Solecraft Velocity",
                                  "slug": "%s",
                                  "price": 2000.00,
                                  "brand": "Solecraft",
                                  "categoryId": %d,
                                  "variants": [
                                    { "sku": "%s", "size": "9", "color": "Black", "stockQuantity": %d }
                                  ]
                                }
                                """.formatted(slug, categoryId, sku, stock)))
                .andExpect(status().isCreated())
                .andReturn();

        return objectMapper.readTree(prodRes.getResponse().getContentAsString())
                .get("variants").get(0).get("id").asLong();
    }

    @Test
    void checkoutIdempotencyCancelAndStockRestoration_shouldWorkEndToEnd() throws Exception {
        String adminToken = login("admin@solecraft.com", "Admin@123");
        String custAToken = login("customer@solecraft.com", "Customer@123");
        userRoleService.createUser("Other Buyer", "buyer2.order@solecraft.com", "Buyer2@123", RoleName.CUSTOMER);
        String custBToken = login("buyer2.order@solecraft.com", "Buyer2@123");

        Long variantId = setupProductWithStock(adminToken, "velocity-order-1", "SC-VEL-9-BLK", 5);

        String inlineCheckoutJson = """
                {
                  "paymentMethod": "COD",
                  "idempotencyKey": "idem-key-001",
                  "notes": "Leave at reception",
                  "shippingAddress": {
                    "fullName": "Rohan Verma",
                    "phone": "9876543210",
                    "addressLine1": "42 Park Street",
                    "city": "Kolkata",
                    "state": "West Bengal",
                    "postalCode": "700016",
                    "country": "India",
                    "addressType": "HOME"
                  }
                }
                """;

        // Empty cart checkout -> 400
        mockMvc.perform(post("/api/v1/customer/orders")
                        .header("Authorization", "Bearer " + custAToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(inlineCheckoutJson))
                .andExpect(status().isBadRequest());

        // Add 2 units to cart -> subtotal 4000 (>= 2999 so shipping = 0)
        mockMvc.perform(post("/api/v1/customer/cart/items")
                        .header("Authorization", "Bearer " + custAToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"variantId\":" + variantId + ",\"quantity\":2}"))
                .andExpect(status().isCreated());

        // Place COD order
        MvcResult orderRes = mockMvc.perform(post("/api/v1/customer/orders")
                        .header("Authorization", "Bearer " + custAToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(inlineCheckoutJson))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.orderStatus").value("CONFIRMED"))
                .andExpect(jsonPath("$.paymentStatus").value("PENDING"))
                .andExpect(jsonPath("$.subtotal").value(4000.00))
                .andExpect(jsonPath("$.totalAmount").value(4000.00))
                .andExpect(jsonPath("$.items", hasSize(1)))
                .andExpect(jsonPath("$.items[0].sku").value("SC-VEL-9-BLK"))
                .andExpect(jsonPath("$.statusHistory", hasSize(1)))
                .andReturn();

        JsonNode orderNode = objectMapper.readTree(orderRes.getResponse().getContentAsString());
        Long orderId = orderNode.get("id").asLong();
        String orderNumber = orderNode.get("orderNumber").asText();

        // Stock reduced 5 -> 3
        assertEquals(3, variantRepository.findById(variantId).orElseThrow().getStockQuantity());

        // Cart cleared
        mockMvc.perform(get("/api/v1/customer/cart")
                        .header("Authorization", "Bearer " + custAToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalItems").value(0));

        // Duplicate checkout with same idempotencyKey returns existing order without extra stock deduction
        mockMvc.perform(post("/api/v1/customer/orders")
                        .header("Authorization", "Bearer " + custAToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(inlineCheckoutJson))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.orderNumber").value(orderNumber));
        assertEquals(3, variantRepository.findById(variantId).orElseThrow().getStockQuantity());

        // Customer B cannot access Customer A's order -> 403
        mockMvc.perform(get("/api/v1/customer/orders/" + orderId)
                        .header("Authorization", "Bearer " + custBToken))
                .andExpect(status().isForbidden());

        // Customer A cancels order -> stock restored 3 -> 5
        mockMvc.perform(post("/api/v1/customer/orders/" + orderId + "/cancel")
                        .header("Authorization", "Bearer " + custAToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"reason\":\"Ordered wrong size\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.orderStatus").value("CANCELLED"))
                .andExpect(jsonPath("$.statusHistory", hasSize(2)));

        assertEquals(5, variantRepository.findById(variantId).orElseThrow().getStockQuantity());
    }

    @Test
    void orderFulfillmentLifecycleAndRbac_shouldEnforceTransitionsAndRoles() throws Exception {
        String adminToken = login("admin@solecraft.com", "Admin@123");
        String custToken = login("customer@solecraft.com", "Customer@123");

        userRoleService.createUser("Order Mgr", "ordermgr.flow@solecraft.com", "OrdMgr@123", RoleName.ORDER_MANAGER);
        userRoleService.createUser("Inv Only", "invonly.flow@solecraft.com", "InvOnly@123", RoleName.INVENTORY_MANAGER);
        String orderMgrToken = login("ordermgr.flow@solecraft.com", "OrdMgr@123");
        String invOnlyToken = login("invonly.flow@solecraft.com", "InvOnly@123");

        Long variantId = setupProductWithStock(adminToken, "velocity-order-2", "SC-VEL-10-WHT", 8);

        mockMvc.perform(post("/api/v1/customer/cart/items")
                        .header("Authorization", "Bearer " + custToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"variantId\":" + variantId + ",\"quantity\":1}"))
                .andExpect(status().isCreated());

        MvcResult orderRes = mockMvc.perform(post("/api/v1/customer/orders")
                        .header("Authorization", "Bearer " + custToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "paymentMethod": "COD",
                                  "shippingAddress": {
                                    "fullName": "Priya Nair",
                                    "phone": "9988776655",
                                    "addressLine1": "88 Residency Road",
                                    "city": "Bengaluru",
                                    "state": "Karnataka",
                                    "postalCode": "560025",
                                    "country": "India"
                                  }
                                }
                                """))
                .andExpect(status().isCreated())
                .andReturn();
        Long orderId = objectMapper.readTree(orderRes.getResponse().getContentAsString()).get("id").asLong();

        // INVENTORY_MANAGER cannot access manager orders -> 403
        mockMvc.perform(get("/api/v1/manager/orders")
                        .header("Authorization", "Bearer " + invOnlyToken))
                .andExpect(status().isForbidden());

        // Invalid transition CONFIRMED -> DELIVERED -> 400 INVALID_ORDER_STATUS
        mockMvc.perform(put("/api/v1/manager/orders/" + orderId + "/status")
                        .header("Authorization", "Bearer " + orderMgrToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"DELIVERED\",\"remarks\":\"Skip steps\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("INVALID_ORDER_STATUS"));

        // Valid fulfillment lifecycle: CONFIRMED -> PACKED -> SHIPPED -> OUT_FOR_DELIVERY -> DELIVERED
        for (String nextStatus : new String[] {"PACKED", "SHIPPED", "OUT_FOR_DELIVERY", "DELIVERED"}) {
            mockMvc.perform(put("/api/v1/manager/orders/" + orderId + "/status")
                            .header("Authorization", "Bearer " + orderMgrToken)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"status\":\"" + nextStatus + "\"}"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.orderStatus").value(nextStatus));
        }

        // Delivered COD order automatically marks paymentStatus = SUCCESS
        mockMvc.perform(get("/api/v1/customer/orders/" + orderId)
                        .header("Authorization", "Bearer " + custToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.paymentStatus").value("SUCCESS"));

        // Delivered order cannot be cancelled by customer -> 400
        mockMvc.perform(post("/api/v1/customer/orders/" + orderId + "/cancel")
                        .header("Authorization", "Bearer " + custToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"reason\":\"Too late\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("INVALID_ORDER_STATUS"));

        // Customer requests return -> Admin completes return (restores stock 7 -> 8)
        mockMvc.perform(post("/api/v1/customer/orders/" + orderId + "/return")
                        .header("Authorization", "Bearer " + custToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"reason\":\"Sole too tight\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.orderStatus").value("RETURN_REQUESTED"));

        mockMvc.perform(put("/api/v1/admin/orders/" + orderId + "/status")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"RETURNED\",\"remarks\":\"Item received in good condition\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.orderStatus").value("RETURNED"))
                .andExpect(jsonPath("$.paymentStatus").value("REFUNDED"));

        assertEquals(8, variantRepository.findById(variantId).orElseThrow().getStockQuantity());
    }
}
