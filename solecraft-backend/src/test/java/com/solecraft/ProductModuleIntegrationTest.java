package com.solecraft;

import static org.hamcrest.Matchers.greaterThanOrEqualTo;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.notNullValue;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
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
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class ProductModuleIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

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

    private Long createCategory(String adminToken, String name) throws Exception {
        String payload = """
                {
                  "name": "%s",
                  "description": "Category for testing"
                }
                """.formatted(name);

        MvcResult result = mockMvc.perform(post("/api/v1/admin/categories")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isCreated())
                .andReturn();

        return objectMapper.readTree(result.getResponse().getContentAsString())
                .get("id").asLong();
    }

    @Test
    void createUpdateFilterStatusAndPublicBrowse_shouldWorkEndToEnd() throws Exception {
        String adminToken = login("admin@solecraft.com", "Admin@123");
        String managerToken = login("manager@solecraft.com", "Manager@123");
        String customerToken = login("customer@solecraft.com", "Customer@123");

        Long categoryId = createCategory(adminToken, "Performance Sneakers");

        String createProductJson = """
                {
                  "name": "Solecraft Apex Runner",
                  "slug": "solecraft-apex-runner",
                  "shortDescription": "Lightweight road running shoe",
                  "description": "Engineered mesh upper with responsive foam midsole.",
                  "price": 4999.00,
                  "brand": "Solecraft",
                  "categoryId": %d,
                  "featured": true,
                  "variants": [
                    {
                      "sku": "SC-APEX-9-BLK",
                      "size": "9",
                      "color": "Black",
                      "stockQuantity": 15
                    },
                    {
                      "sku": "SC-APEX-10-WHT",
                      "size": "10",
                      "color": "White",
                      "price": 5299.00,
                      "stockQuantity": 10
                    }
                  ],
                  "images": [
                    {
                      "imageUrl": "https://cdn.solecraft.local/apex-1.jpg",
                      "altText": "Apex Runner Side",
                      "primaryImage": false,
                      "displayOrder": 1
                    }
                  ]
                }
                """.formatted(categoryId);

        // Customer forbidden from creating product -> 403
        mockMvc.perform(post("/api/v1/admin/products")
                        .header("Authorization", "Bearer " + customerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createProductJson))
                .andExpect(status().isForbidden());

        // Admin creates product -> 201
        MvcResult createResult = mockMvc.perform(post("/api/v1/admin/products")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createProductJson))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.name").value("Solecraft Apex Runner"))
                .andExpect(jsonPath("$.totalStock").value(25))
                .andExpect(jsonPath("$.featured").value(true))
                .andExpect(jsonPath("$.variants", hasSize(2)))
                .andExpect(jsonPath("$.images[0].primaryImage").value(true))
                .andReturn();

        JsonNode createdNode = objectMapper.readTree(createResult.getResponse().getContentAsString());
        Long productId = createdNode.get("id").asLong();
        Long firstVariantId = createdNode.get("variants").get(0).get("id").asLong();

        // Duplicate slug -> 409
        mockMvc.perform(post("/api/v1/admin/products")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createProductJson))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error").value("DUPLICATE_RESOURCE"));

        // Update product keeping existing SKUs (regression test for old SKU bug) -> 200 and preserves variant ID
        String updateProductJson = """
                {
                  "name": "Solecraft Apex Runner Pro",
                  "slug": "solecraft-apex-runner",
                  "shortDescription": "Updated road running shoe",
                  "description": "Updated foam midsole.",
                  "price": 5199.00,
                  "brand": "Solecraft",
                  "categoryId": %d,
                  "featured": true,
                  "variants": [
                    {
                      "id": %d,
                      "sku": "SC-APEX-9-BLK",
                      "size": "9",
                      "color": "Black",
                      "stockQuantity": 20
                    },
                    {
                      "sku": "SC-APEX-10-WHT",
                      "size": "10",
                      "color": "White",
                      "price": 5399.00,
                      "stockQuantity": 12
                    }
                  ],
                  "images": [
                    {
                      "imageUrl": "https://cdn.solecraft.local/apex-1.jpg",
                      "altText": "Apex Runner Side",
                      "primaryImage": true,
                      "displayOrder": 1
                    }
                  ]
                }
                """.formatted(categoryId, firstVariantId);

        MvcResult updateResult = mockMvc.perform(put("/api/v1/admin/products/" + productId)
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(updateProductJson))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Solecraft Apex Runner Pro"))
                .andExpect(jsonPath("$.totalStock").value(32))
                .andReturn();

        Long updatedFirstVariantId = objectMapper.readTree(updateResult.getResponse().getContentAsString())
                .get("variants").get(0).get("id").asLong();
        assertEquals(firstVariantId, updatedFirstVariantId);

        // Public catalog filter + search + pagination (no auth required)
        mockMvc.perform(get("/api/v1/products")
                        .param("keyword", "Apex")
                        .param("categoryId", categoryId.toString())
                        .param("shoeSize", "9")
                        .param("color", "Black")
                        .param("minPrice", "4000")
                        .param("maxPrice", "6000")
                        .param("featured", "true")
                        .param("inStockOnly", "true")
                        .param("page", "0")
                        .param("size", "5"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(greaterThanOrEqualTo(1))))
                .andExpect(jsonPath("$.content[0].slug").value("solecraft-apex-runner"));

        // Public slug lookup
        mockMvc.perform(get("/api/v1/products/slug/solecraft-apex-runner"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(productId));

        // Manager list products
        mockMvc.perform(get("/api/v1/manager/products")
                        .header("Authorization", "Bearer " + managerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(greaterThanOrEqualTo(1))));

        // Deactivate product -> hidden from public, visible to admin, reactivated via PATCH status
        mockMvc.perform(delete("/api/v1/admin/products/" + productId)
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/v1/products/" + productId))
                .andExpect(status().isNotFound());

        mockMvc.perform(patch("/api/v1/admin/products/" + productId + "/status")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"ACTIVE\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ACTIVE"));

        mockMvc.perform(get("/api/v1/products/" + productId))
                .andExpect(status().isOk());
    }

    @Test
    void variantAndImageEndpoints_shouldManageVariantsAndUploadImages() throws Exception {
        String adminToken = login("admin@solecraft.com", "Admin@123");
        Long categoryId = createCategory(adminToken, "Court Classics");

        String createProductJson = """
                {
                  "name": "Solecraft Court Low",
                  "slug": "solecraft-court-low",
                  "price": 3499.00,
                  "brand": "Solecraft",
                  "categoryId": %d,
                  "variants": [
                    {
                      "sku": "SC-COURT-8-WHT",
                      "size": "8",
                      "color": "White",
                      "stockQuantity": 5
                    }
                  ]
                }
                """.formatted(categoryId);

        MvcResult createResult = mockMvc.perform(post("/api/v1/admin/products")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createProductJson))
                .andExpect(status().isCreated())
                .andReturn();

        JsonNode created = objectMapper.readTree(createResult.getResponse().getContentAsString());
        Long productId = created.get("id").asLong();
        Long firstVariantId = created.get("variants").get(0).get("id").asLong();

        // Add second variant
        MvcResult addVariantRes = mockMvc.perform(post("/api/v1/admin/products/" + productId + "/variants")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "sku": "SC-COURT-9-NVY",
                                  "size": "9",
                                  "color": "Navy",
                                  "price": 3699.00,
                                  "stockQuantity": 8
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.effectivePrice").value(3699.00))
                .andReturn();

        Long secondVariantId = objectMapper.readTree(addVariantRes.getResponse().getContentAsString())
                .get("id").asLong();

        // Update variant
        mockMvc.perform(put("/api/v1/admin/variants/" + secondVariantId)
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "sku": "SC-COURT-9-NVY",
                                  "size": "9",
                                  "color": "Navy",
                                  "price": 3599.00,
                                  "stockQuantity": 14,
                                  "active": true
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.stockQuantity").value(14));

        // Deactivate second variant -> 204
        mockMvc.perform(delete("/api/v1/admin/variants/" + secondVariantId)
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isNoContent());

        // Cannot deactivate last remaining active variant -> 400
        mockMvc.perform(delete("/api/v1/admin/variants/" + firstVariantId)
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isBadRequest());

        // Upload valid PNG image -> 201
        MockMultipartFile validPng = new MockMultipartFile(
                "file",
                "shoe.png",
                "image/png",
                new byte[] {(byte) 137, 80, 78, 71, 13, 10, 26, 10}
        );

        MvcResult uploadRes = mockMvc.perform(multipart("/api/v1/admin/products/" + productId + "/images/upload")
                        .file(validPng)
                        .param("altText", "Court Low Front")
                        .param("primaryImage", "true")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.imageUrl", notNullValue()))
                .andExpect(jsonPath("$.primaryImage").value(true))
                .andReturn();

        Long uploadedImageId = objectMapper.readTree(uploadRes.getResponse().getContentAsString())
                .get("id").asLong();

        // Reject unsupported file type -> 400
        MockMultipartFile invalidTxt = new MockMultipartFile(
                "file",
                "notes.txt",
                "text/plain",
                "hello".getBytes()
        );
        mockMvc.perform(multipart("/api/v1/admin/products/" + productId + "/images/upload")
                        .file(invalidTxt)
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isBadRequest());

        // Delete uploaded image -> 204 (cleans up local file)
        mockMvc.perform(delete("/api/v1/admin/products/" + productId + "/images/" + uploadedImageId)
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isNoContent());
    }
}
