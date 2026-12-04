package com.solecraft;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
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

import com.solecraft.auth.repository.PasswordResetTokenRepository;
import com.solecraft.role.entity.RoleName;
import com.solecraft.user.entity.User;
import com.solecraft.user.repository.UserRepository;
import com.solecraft.user.service.UserRoleService;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class CustomerShoppingPrepIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private UserRoleService userRoleService;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordResetTokenRepository resetTokenRepository;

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
    void cartWishlistAndOwnershipProtection_shouldWorkEndToEnd() throws Exception {
        String adminToken = login("admin@solecraft.com", "Admin@123");
        String custAToken = login("customer@solecraft.com", "Customer@123");

        userRoleService.createUser("Second Customer", "customer2.test@solecraft.com", "Cust2@1234", RoleName.CUSTOMER);
        String custBToken = login("customer2.test@solecraft.com", "Cust2@1234");

        // Setup category & product (stock = 4, price = 1500.00 -> under free-shipping threshold 2999)
        MvcResult catRes = mockMvc.perform(post("/api/v1/admin/categories")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Everyday Sneakers\",\"description\":\"Daily comfort\"}"))
                .andExpect(status().isCreated())
                .andReturn();
        Long categoryId = objectMapper.readTree(catRes.getResponse().getContentAsString()).get("id").asLong();

        MvcResult prodRes = mockMvc.perform(post("/api/v1/admin/products")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "Solecraft Street Glide",
                                  "slug": "solecraft-street-glide",
                                  "price": 1500.00,
                                  "brand": "Solecraft",
                                  "categoryId": %d,
                                  "variants": [
                                    { "sku": "SC-GLIDE-9-WHT", "size": "9", "color": "White", "stockQuantity": 4 },
                                    { "sku": "SC-GLIDE-10-BLK", "size": "10", "color": "Black", "stockQuantity": 0 }
                                  ]
                                }
                                """.formatted(categoryId)))
                .andExpect(status().isCreated())
                .andReturn();

        JsonNode prodNode = objectMapper.readTree(prodRes.getResponse().getContentAsString());
        Long productId = prodNode.get("id").asLong();
        Long inStockVariantId = prodNode.get("variants").get(0).get("id").asLong();
        Long outOfStockVariantId = prodNode.get("variants").get(1).get("id").asLong();

        // Admin cannot access customer cart -> 403
        mockMvc.perform(get("/api/v1/customer/cart")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isForbidden());

        // Add out-of-stock variant -> 409 INSUFFICIENT_STOCK
        mockMvc.perform(post("/api/v1/customer/cart/items")
                        .header("Authorization", "Bearer " + custAToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"variantId\":" + outOfStockVariantId + ",\"quantity\":1}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error").value("INSUFFICIENT_STOCK"));

        // Customer A adds 2 units -> subtotal = 3000.00 (>= 2999 so shipping = 0)
        MvcResult addCartRes = mockMvc.perform(post("/api/v1/customer/cart/items")
                        .header("Authorization", "Bearer " + custAToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"variantId\":" + inStockVariantId + ",\"quantity\":2}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.totalItems").value(1))
                .andExpect(jsonPath("$.totalQuantity").value(2))
                .andExpect(jsonPath("$.subtotal").value(3000.00))
                .andExpect(jsonPath("$.estimatedShipping").value(0))
                .andReturn();

        Long cartItemId = objectMapper.readTree(addCartRes.getResponse().getContentAsString())
                .get("items").get(0).get("id").asLong();

        // Adding 3 more (2 + 3 = 5 > stock 4) -> 409 INSUFFICIENT_STOCK
        mockMvc.perform(post("/api/v1/customer/cart/items")
                        .header("Authorization", "Bearer " + custAToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"variantId\":" + inStockVariantId + ",\"quantity\":3}"))
                .andExpect(status().isConflict());

        // Customer B tries to update Customer A's cart item -> 403 ACCESS_DENIED
        mockMvc.perform(put("/api/v1/customer/cart/items/" + cartItemId)
                        .header("Authorization", "Bearer " + custBToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"quantity\":1}"))
                .andExpect(status().isForbidden());

        // Customer A updates quantity to 1 -> subtotal 1500 + shipping 149 = 1649
        mockMvc.perform(put("/api/v1/customer/cart/items/" + cartItemId)
                        .header("Authorization", "Bearer " + custAToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"quantity\":1}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.subtotal").value(1500.00))
                .andExpect(jsonPath("$.estimatedShipping").value(149.00))
                .andExpect(jsonPath("$.total").value(1649.00));

        // Remove item & clear
        mockMvc.perform(delete("/api/v1/customer/cart/items/" + cartItemId)
                        .header("Authorization", "Bearer " + custAToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items", hasSize(0)));

        // Wishlist flow: add, duplicate -> 409, status check, remove
        mockMvc.perform(post("/api/v1/customer/wishlist")
                        .header("Authorization", "Bearer " + custAToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"productId\":" + productId + "}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.totalItems").value(1));

        mockMvc.perform(post("/api/v1/customer/wishlist")
                        .header("Authorization", "Bearer " + custAToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"productId\":" + productId + "}"))
                .andExpect(status().isConflict());

        mockMvc.perform(get("/api/v1/customer/wishlist/status/" + productId)
                        .header("Authorization", "Bearer " + custAToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.inWishlist").value(true));

        mockMvc.perform(delete("/api/v1/customer/wishlist/" + productId)
                        .header("Authorization", "Bearer " + custAToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalItems").value(0));
    }

    @Test
    void addressProfileAndPasswordReset_shouldWorkEndToEnd() throws Exception {
        String custAToken = login("customer@solecraft.com", "Customer@123");
        userRoleService.createUser("Other Customer", "other.cust@solecraft.com", "Other@1234", RoleName.CUSTOMER);
        String custBToken = login("other.cust@solecraft.com", "Other@1234");

        // Create first address (auto-default = true)
        MvcResult addrRes1 = mockMvc.perform(post("/api/v1/customer/addresses")
                        .header("Authorization", "Bearer " + custAToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "fullName": "Aarav Sharma",
                                  "phone": "9876543210",
                                  "addressLine1": "12 MG Road",
                                  "city": "Bengaluru",
                                  "state": "Karnataka",
                                  "postalCode": "560001",
                                  "country": "India",
                                  "addressType": "HOME"
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.defaultAddress").value(true))
                .andReturn();
        Long addr1Id = objectMapper.readTree(addrRes1.getResponse().getContentAsString()).get("id").asLong();

        // Create second address & set as default
        MvcResult addrRes2 = mockMvc.perform(post("/api/v1/customer/addresses")
                        .header("Authorization", "Bearer " + custAToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "fullName": "Aarav Office",
                                  "phone": "9876543211",
                                  "addressLine1": "Tech Park Tower B",
                                  "city": "Pune",
                                  "state": "Maharashtra",
                                  "postalCode": "411001",
                                  "country": "India",
                                  "addressType": "WORK"
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.defaultAddress").value(false))
                .andReturn();
        Long addr2Id = objectMapper.readTree(addrRes2.getResponse().getContentAsString()).get("id").asLong();

        mockMvc.perform(patch("/api/v1/customer/addresses/" + addr2Id + "/default")
                        .header("Authorization", "Bearer " + custAToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.defaultAddress").value(true));

        // Customer B cannot read or delete Customer A's address -> 403
        mockMvc.perform(get("/api/v1/customer/addresses/" + addr1Id)
                        .header("Authorization", "Bearer " + custBToken))
                .andExpect(status().isForbidden());

        // Profile get & update
        mockMvc.perform(get("/api/v1/customer/profile")
                        .header("Authorization", "Bearer " + custAToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("customer@solecraft.com"))
                .andExpect(jsonPath("$.password").doesNotExist());

        mockMvc.perform(put("/api/v1/customer/profile")
                        .header("Authorization", "Bearer " + custAToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Solecraft VIP Customer\",\"phone\":\"9123456789\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Solecraft VIP Customer"));

        // Change password
        mockMvc.perform(post("/api/v1/customer/profile/change-password")
                        .header("Authorization", "Bearer " + custAToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"currentPassword\":\"Customer@123\",\"newPassword\":\"NewPass@123\"}"))
                .andExpect(status().isOk());

        login("customer@solecraft.com", "NewPass@123");

        // Forgot password & reset password flow
        mockMvc.perform(post("/api/v1/auth/forgot-password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"customer@solecraft.com\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));

        User customer = userRepository.findByEmail("customer@solecraft.com").orElseThrow();
        String token = resetTokenRepository.findAll().stream()
                .filter(t -> t.getUser().getId().equals(customer.getId()) && !t.isUsed())
                .findFirst()
                .orElseThrow()
                .getToken();

        mockMvc.perform(post("/api/v1/auth/reset-password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"token\":\"" + token + "\",\"newPassword\":\"ResetPass@123\"}"))
                .andExpect(status().isOk());

        login("customer@solecraft.com", "ResetPass@123");
    }
}
