package com.solecraft;

import static org.hamcrest.Matchers.greaterThanOrEqualTo;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.notNullValue;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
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

import com.solecraft.role.entity.RoleName;
import com.solecraft.user.entity.User;
import com.solecraft.user.repository.UserRepository;
import com.solecraft.user.service.UserRoleService;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class ReviewAndDashboardIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private UserRoleService userRoleService;

    @Autowired
    private UserRepository userRepository;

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
    void verifiedPurchaseReviewsAndModeration_shouldWorkEndToEnd() throws Exception {
        String adminToken = login("admin@solecraft.com", "Admin@123");
        String custAToken = login("customer@solecraft.com", "Customer@123");
        userRoleService.createUser("Non Buyer", "nonbuyer.rev@solecraft.com", "Buyer@123", RoleName.CUSTOMER);
        String custBToken = login("nonbuyer.rev@solecraft.com", "Buyer@123");

        // Create category + product
        MvcResult catRes = mockMvc.perform(post("/api/v1/admin/categories")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Review Sneakers\",\"description\":\"Review test\"}"))
                .andExpect(status().isCreated())
                .andReturn();
        Long categoryId = objectMapper.readTree(catRes.getResponse().getContentAsString()).get("id").asLong();

        MvcResult prodRes = mockMvc.perform(post("/api/v1/admin/products")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "Solecraft Nova",
                                  "slug": "solecraft-nova-rev",
                                  "price": 3200.00,
                                  "brand": "Solecraft",
                                  "categoryId": %d,
                                  "variants": [
                                    { "sku": "SC-NOVA-9-BLK", "size": "9", "color": "Black", "stockQuantity": 10 }
                                  ]
                                }
                                """.formatted(categoryId)))
                .andExpect(status().isCreated())
                .andReturn();
        JsonNode prodNode = objectMapper.readTree(prodRes.getResponse().getContentAsString());
        Long productId = prodNode.get("id").asLong();
        Long variantId = prodNode.get("variants").get(0).get("id").asLong();

        // Customer A adds to cart & places COD order (CONFIRMED, not yet DELIVERED)
        mockMvc.perform(post("/api/v1/customer/cart/items")
                        .header("Authorization", "Bearer " + custAToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"variantId\":" + variantId + ",\"quantity\":1}"))
                .andExpect(status().isCreated());

        MvcResult orderRes = mockMvc.perform(post("/api/v1/customer/orders")
                        .header("Authorization", "Bearer " + custAToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "paymentMethod": "COD",
                                  "shippingAddress": {
                                    "fullName": "Karan Mehta",
                                    "phone": "9822334455",
                                    "addressLine1": "15 Jubilee Hills",
                                    "city": "Hyderabad",
                                    "state": "Telangana",
                                    "postalCode": "500033",
                                    "country": "India"
                                  }
                                }
                                """))
                .andExpect(status().isCreated())
                .andReturn();
        Long orderId = objectMapper.readTree(orderRes.getResponse().getContentAsString()).get("id").asLong();

        // Before DELIVERED -> review blocked (400)
        mockMvc.perform(post("/api/v1/customer/reviews")
                        .header("Authorization", "Bearer " + custAToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "productId": %d,
                                  "orderId": %d,
                                  "rating": 5,
                                  "title": "Great fit",
                                  "comment": "Very comfortable cushioning!"
                                }
                                """.formatted(productId, orderId)))
                .andExpect(status().isBadRequest());

        // Advance order to DELIVERED
        for (String statusVal : new String[] {"PACKED", "SHIPPED", "OUT_FOR_DELIVERY", "DELIVERED"}) {
            mockMvc.perform(put("/api/v1/admin/orders/" + orderId + "/status")
                            .header("Authorization", "Bearer " + adminToken)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"status\":\"" + statusVal + "\"}"))
                    .andExpect(status().isOk());
        }

        // Non-buyer cannot review -> 400
        mockMvc.perform(post("/api/v1/customer/reviews")
                        .header("Authorization", "Bearer " + custBToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "productId": %d,
                                  "rating": 4,
                                  "comment": "Trying to review without buying"
                                }
                                """.formatted(productId)))
                .andExpect(status().isBadRequest());

        // Buyer submits review -> 201
        MvcResult revRes = mockMvc.perform(post("/api/v1/customer/reviews")
                        .header("Authorization", "Bearer " + custAToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "productId": %d,
                                  "orderId": %d,
                                  "rating": 5,
                                  "title": "Super comfortable",
                                  "comment": "Best daily trainer from Solecraft!"
                                }
                                """.formatted(productId, orderId)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.verifiedPurchase").value(true))
                .andExpect(jsonPath("$.rating").value(5))
                .andReturn();
        Long reviewId = objectMapper.readTree(revRes.getResponse().getContentAsString()).get("id").asLong();

        // Duplicate review for same order+product -> 409
        mockMvc.perform(post("/api/v1/customer/reviews")
                        .header("Authorization", "Bearer " + custAToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "productId": %d,
                                  "orderId": %d,
                                  "rating": 4,
                                  "comment": "Duplicate attempt"
                                }
                                """.formatted(productId, orderId)))
                .andExpect(status().isConflict());

        // Customer B cannot update Customer A's review -> 403
        mockMvc.perform(put("/api/v1/customer/reviews/" + reviewId)
                        .header("Authorization", "Bearer " + custBToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"rating\":1,\"comment\":\"Tampered review\"}"))
                .andExpect(status().isForbidden());

        // Public product reviews summary
        mockMvc.perform(get("/api/v1/products/" + productId + "/reviews"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.averageRating").value(5.0))
                .andExpect(jsonPath("$.ratingCount").value(1));

        // Admin hides review -> public ratingCount drops to 0
        mockMvc.perform(patch("/api/v1/admin/reviews/" + reviewId + "/moderate")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"approved\":false}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.approved").value(false));

        mockMvc.perform(get("/api/v1/products/" + productId + "/reviews"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.ratingCount").value(0));
    }

    @Test
    void adminUserManagementAndRoleScopedDashboards_shouldWorkEndToEnd() throws Exception {
        String adminToken = login("admin@solecraft.com", "Admin@123");
        String customerToken = login("customer@solecraft.com", "Customer@123");

        // Admin creates staff user with ORDER_MANAGER role
        MvcResult createStaffRes = mockMvc.perform(post("/api/v1/admin/users")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "Warehouse Staff",
                                  "email": "staff.dash@solecraft.com",
                                  "password": "Staff@1234",
                                  "phone": "9876501234",
                                  "roles": ["ORDER_MANAGER"]
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.email").value("staff.dash@solecraft.com"))
                .andExpect(jsonPath("$.password").doesNotExist())
                .andExpect(jsonPath("$.roles", hasItem("ORDER_MANAGER")))
                .andReturn();
        Long staffId = objectMapper.readTree(createStaffRes.getResponse().getContentAsString()).get("id").asLong();

        // Admin updates staff roles & status
        mockMvc.perform(put("/api/v1/admin/users/" + staffId + "/roles")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"roles\":[\"INVENTORY_MANAGER\"]}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.roles", hasItem("INVENTORY_MANAGER")));

        mockMvc.perform(patch("/api/v1/admin/users/" + staffId + "/status")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"ACTIVE\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ACTIVE"));

        // Admin cannot deactivate self -> 400
        User adminUser = userRepository.findByEmail("admin@solecraft.com").orElseThrow();
        mockMvc.perform(patch("/api/v1/admin/users/" + adminUser.getId() + "/status")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"INACTIVE\"}"))
                .andExpect(status().isBadRequest());

        // Customer blocked from admin dashboard -> 403
        mockMvc.perform(get("/api/v1/admin/dashboard")
                        .header("Authorization", "Bearer " + customerToken))
                .andExpect(status().isForbidden());

        // Admin dashboard & sales report
        mockMvc.perform(get("/api/v1/admin/dashboard")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalUsers", greaterThanOrEqualTo(3)))
                .andExpect(jsonPath("$.totalSales", notNullValue()))
                .andExpect(jsonPath("$.salesChart", notNullValue()));

        mockMvc.perform(get("/api/v1/admin/reports")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalRevenue", notNullValue()));

        // Role-scoped Manager dashboard checks:
        // 1. INVENTORY_MANAGER sees inventorySummary, order fields null, /reports -> 403
        String invMgrToken = login("staff.dash@solecraft.com", "Staff@1234");
        mockMvc.perform(get("/api/v1/manager/dashboard")
                        .header("Authorization", "Bearer " + invMgrToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.inventorySummary", notNullValue()))
                .andExpect(jsonPath("$.pendingOrders", nullValue()));

        mockMvc.perform(get("/api/v1/manager/reports")
                        .header("Authorization", "Bearer " + invMgrToken))
                .andExpect(status().isForbidden());

        // 2. MANAGER sees reports -> 200
        String mgrToken = login("manager@solecraft.com", "Manager@123");
        mockMvc.perform(get("/api/v1/manager/reports")
                        .header("Authorization", "Bearer " + mgrToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalRevenue", notNullValue()));

        // 3. Customer dashboard
        mockMvc.perform(get("/api/v1/customer/dashboard")
                        .header("Authorization", "Bearer " + customerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.recentOrders", notNullValue()));
    }
}
