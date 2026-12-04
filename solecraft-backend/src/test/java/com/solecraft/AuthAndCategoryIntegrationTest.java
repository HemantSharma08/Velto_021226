package com.solecraft;

import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.notNullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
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

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class AuthAndCategoryIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    private String loginAndGetToken(String email, String password) throws Exception {
        String payload = """
                {
                  "email": "%s",
                  "password": "%s"
                }
                """.formatted(email, password);

        MvcResult result = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken", notNullValue()))
                .andReturn();

        JsonNode node = objectMapper.readTree(result.getResponse().getContentAsString());
        return node.get("accessToken").asText();
    }

    @Test
    void registerCustomer_shouldSucceedAndRejectDuplicateEmail() throws Exception {
        String registerPayload = """
                {
                  "name": "Test Runner",
                  "email": "test.runner@solecraft.com",
                  "password": "Password@123",
                  "phone": "9876543210"
                }
                """;

        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(registerPayload))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.email").value("test.runner@solecraft.com"))
                .andExpect(jsonPath("$.roles", hasItem("CUSTOMER")));

        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(registerPayload))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error").value("EMAIL_ALREADY_EXISTS"));
    }

    @Test
    void registerCustomer_withInvalidPayload_shouldReturn400() throws Exception {
        String invalidPayload = """
                {
                  "name": "A",
                  "email": "not-an-email",
                  "password": "short"
                }
                """;

        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(invalidPayload))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("VALIDATION_FAILED"))
                .andExpect(jsonPath("$.details.name", notNullValue()))
                .andExpect(jsonPath("$.details.email", notNullValue()))
                .andExpect(jsonPath("$.details.password", notNullValue()));
    }

    @Test
    void login_withInvalidPassword_shouldReturn401() throws Exception {
        String payload = """
                {
                  "email": "admin@solecraft.com",
                  "password": "WrongPassword"
                }
                """;

        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error").value("AUTHENTICATION_FAILED"));
    }

    @Test
    void roleProtectedEndpoints_shouldEnforceJwtAndRoles() throws Exception {
        String adminToken = loginAndGetToken("admin@solecraft.com", "Admin@123");
        String managerToken = loginAndGetToken("manager@solecraft.com", "Manager@123");
        String customerToken = loginAndGetToken("customer@solecraft.com", "Customer@123");

        // No token -> 401
        mockMvc.perform(get("/api/v1/admin/test"))
                .andExpect(status().isUnauthorized());

        // Invalid token -> 401
        mockMvc.perform(get("/api/v1/admin/test")
                        .header("Authorization", "Bearer invalid.jwt.token"))
                .andExpect(status().isUnauthorized());

        // Admin access
        mockMvc.perform(get("/api/v1/admin/test")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk());

        // Customer blocked from admin/manager -> 403
        mockMvc.perform(get("/api/v1/admin/test")
                        .header("Authorization", "Bearer " + customerToken))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/v1/manager/test")
                        .header("Authorization", "Bearer " + customerToken))
                .andExpect(status().isForbidden());

        // Manager access
        mockMvc.perform(get("/api/v1/manager/test")
                        .header("Authorization", "Bearer " + managerToken))
                .andExpect(status().isOk());

        // Customer access
        mockMvc.perform(get("/api/v1/customer/test")
                        .header("Authorization", "Bearer " + customerToken))
                .andExpect(status().isOk());
    }

    @Test
    void categoryCrudAndPublicRead_shouldWorkEndToEnd() throws Exception {
        String adminToken = loginAndGetToken("admin@solecraft.com", "Admin@123");
        String customerToken = loginAndGetToken("customer@solecraft.com", "Customer@123");

        String createPayload = """
                {
                  "name": "Trail Running",
                  "description": "High grip trail shoes"
                }
                """;

        // Customer cannot create category -> 403
        mockMvc.perform(post("/api/v1/admin/categories")
                        .header("Authorization", "Bearer " + customerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createPayload))
                .andExpect(status().isForbidden());

        // Admin creates category -> 201
        MvcResult createResult = mockMvc.perform(post("/api/v1/admin/categories")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createPayload))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.name").value("Trail Running"))
                .andExpect(jsonPath("$.active").value(true))
                .andReturn();

        Long categoryId = objectMapper.readTree(createResult.getResponse().getContentAsString())
                .get("id").asLong();

        // Duplicate name -> 409
        mockMvc.perform(post("/api/v1/admin/categories")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createPayload))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error").value("DUPLICATE_RESOURCE"));

        // Public GET without token -> 200
        mockMvc.perform(get("/api/v1/categories/" + categoryId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Trail Running"));

        // Admin updates category -> 200
        String updatePayload = """
                {
                  "name": "Trail Runners",
                  "description": "Updated trail category"
                }
                """;
        mockMvc.perform(put("/api/v1/admin/categories/" + categoryId)
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(updatePayload))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Trail Runners"));

        // Admin deactivates category -> 204
        mockMvc.perform(delete("/api/v1/admin/categories/" + categoryId)
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isNoContent());

        // Public GET for deactivated category -> 404
        mockMvc.perform(get("/api/v1/categories/" + categoryId))
                .andExpect(status().isNotFound());
    }
}
