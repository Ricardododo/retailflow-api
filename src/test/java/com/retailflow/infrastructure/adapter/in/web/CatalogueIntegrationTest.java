package com.retailflow.infrastructure.adapter.in.web;

import com.jayway.jsonpath.JsonPath;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class CatalogueIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private EntityManager entityManager;

    @Test
    void shouldExecuteFullCatalogueLifecycle() throws Exception {
        UUID companyId = UUID.randomUUID();
        UUID categoryId = createCategory(companyId, "Electronics", "Electronic products");
        String sku = "SKU-" + UUID.randomUUID();
        UUID productId = createProduct(companyId, sku, "Laptop", "999.99", categoryId);

        mockMvc.perform(get("/api/v1/products/" + productId)
                        .header("X-Company-Id", companyId.toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.categoryId").value(categoryId.toString()));

        mockMvc.perform(put("/api/v1/categories/" + categoryId)
                        .header("X-Company-Id", companyId.toString())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "name": "Technology",
                                    "description": "Updated category"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Technology"))
                .andExpect(jsonPath("$.description").value("Updated category"));

        mockMvc.perform(put("/api/v1/products/" + productId)
                        .header("X-Company-Id", companyId.toString())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "name": "Gaming Laptop",
                                    "description": "Updated product",
                                    "price": 1299.99,
                                    "categoryId": "%s"
                                }
                                """.formatted(categoryId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Gaming Laptop"))
                .andExpect(jsonPath("$.price").value(1299.99))
                .andExpect(jsonPath("$.categoryId").value(categoryId.toString()));

        mockMvc.perform(get("/api/v1/categories")
                        .header("X-Company-Id", companyId.toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value(categoryId.toString()))
                .andExpect(jsonPath("$[0].name").value("Technology"));

        mockMvc.perform(get("/api/v1/products")
                        .header("X-Company-Id", companyId.toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value(productId.toString()))
                .andExpect(jsonPath("$[0].sku").value(sku))
                .andExpect(jsonPath("$[0].categoryId").value(categoryId.toString()));

        mockMvc.perform(patch("/api/v1/categories/" + categoryId + "/deactivation")
                        .header("X-Company-Id", companyId.toString()))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/v1/categories/" + categoryId)
                        .header("X-Company-Id", companyId.toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.active").value(false));

        mockMvc.perform(post("/api/v1/products")
                        .header("X-Company-Id", companyId.toString())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "sku": "SKU-%s",
                                    "name": "Tablet",
                                    "description": "Product with inactive category",
                                    "price": 299.99,
                                    "categoryId": "%s"
                                }
                                """.formatted(UUID.randomUUID(), categoryId)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.code").value("INVALID_PRODUCT_CATEGORY"));

        mockMvc.perform(patch("/api/v1/products/" + productId + "/deactivation")
                        .header("X-Company-Id", companyId.toString()))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/v1/products/" + productId)
                        .header("X-Company-Id", companyId.toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.active").value(false))
                .andExpect(jsonPath("$.categoryId").value(categoryId.toString()));
    }

    @Test
    void shouldPersistCatalogueDataInPostgres() throws Exception {
        UUID companyId = UUID.randomUUID();
        UUID categoryId = createCategory(companyId, "Electronics", "Electronic products");
        UUID secondCategoryId = createCategory(companyId, "Furniture", "Home furniture");
        String sku = "SKU-" + UUID.randomUUID();
        UUID productId = createProduct(companyId, sku, "Laptop", "999.99", categoryId);
        entityManager.flush();

        assertEquals(
                "Electronics",
                jdbcTemplate.queryForObject(
                        "SELECT name FROM categories WHERE id = ?",
                        String.class,
                        categoryId
                )
        );
        assertEquals(
                categoryId,
                jdbcTemplate.queryForObject(
                        "SELECT category_id FROM products WHERE id = ?",
                        UUID.class,
                        productId
                )
        );

        mockMvc.perform(put("/api/v1/categories/" + categoryId)
                        .header("X-Company-Id", companyId.toString())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "name": "Technology",
                                    "description": "Persisted update"
                                }
                                """))
                .andExpect(status().isOk());

        mockMvc.perform(put("/api/v1/products/" + productId)
                        .header("X-Company-Id", companyId.toString())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "name": "Laptop",
                                    "description": "Category reassigned",
                                    "price": 999.99,
                                    "categoryId": "%s"
                                }
                                """.formatted(secondCategoryId)))
                .andExpect(status().isOk());

        mockMvc.perform(patch("/api/v1/categories/" + categoryId + "/deactivation")
                        .header("X-Company-Id", companyId.toString()))
                .andExpect(status().isNoContent());
        entityManager.flush();

        assertEquals(
                "Technology",
                jdbcTemplate.queryForObject(
                        "SELECT name FROM categories WHERE id = ?",
                        String.class,
                        categoryId
                )
        );
        assertEquals(
                Boolean.FALSE,
                jdbcTemplate.queryForObject(
                        "SELECT active FROM categories WHERE id = ?",
                        Boolean.class,
                        categoryId
                )
        );
        assertEquals(
                secondCategoryId,
                jdbcTemplate.queryForObject(
                        "SELECT category_id FROM products WHERE id = ?",
                        UUID.class,
                        productId
                )
        );
    }

    @Test
    void shouldIsolateCatalogueDataBetweenCompanies() throws Exception {
        UUID companyA = UUID.randomUUID();
        UUID companyB = UUID.randomUUID();
        UUID categoryAId = createCategory(companyA, "Electronics", "Company A category");
        String sku = "SKU-" + UUID.randomUUID();
        UUID productAId = createProduct(companyA, sku, "Laptop", "999.99", categoryAId);

        UUID categoryBId = createCategory(companyB, "Electronics", "Company B category");
        String productBResponse = createProductResponse(
                companyB,
                sku,
                "Laptop",
                "999.99",
                categoryBId
        );
        UUID productBId = UUID.fromString(JsonPath.read(productBResponse, "$.id"));

        mockMvc.perform(get("/api/v1/categories")
                        .header("X-Company-Id", companyB.toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value(categoryBId.toString()));

        mockMvc.perform(get("/api/v1/products")
                        .header("X-Company-Id", companyB.toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value(productBId.toString()));

        mockMvc.perform(get("/api/v1/categories/" + categoryAId)
                        .header("X-Company-Id", companyB.toString()))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("CATEGORY_NOT_FOUND"));

        mockMvc.perform(get("/api/v1/products/" + productAId)
                        .header("X-Company-Id", companyB.toString()))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("PRODUCT_NOT_FOUND"));

        mockMvc.perform(put("/api/v1/categories/" + categoryAId)
                        .header("X-Company-Id", companyB.toString())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "name": "Hijacked category",
                                    "description": "Unauthorized"
                                }
                                """))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("CATEGORY_NOT_FOUND"));

        mockMvc.perform(put("/api/v1/products/" + productAId)
                        .header("X-Company-Id", companyB.toString())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "name": "Hijacked product",
                                    "description": "Unauthorized",
                                    "price": 1.00
                                }
                                """))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("PRODUCT_NOT_FOUND"));

        mockMvc.perform(patch("/api/v1/categories/" + categoryAId + "/deactivation")
                        .header("X-Company-Id", companyB.toString()))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("CATEGORY_NOT_FOUND"));

        mockMvc.perform(patch("/api/v1/products/" + productAId + "/deactivation")
                        .header("X-Company-Id", companyB.toString()))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("PRODUCT_NOT_FOUND"));

        mockMvc.perform(post("/api/v1/products")
                        .header("X-Company-Id", companyB.toString())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "sku": "SKU-%s",
                                    "name": "Cross-company product",
                                    "description": "Invalid category owner",
                                    "price": 99.99,
                                    "categoryId": "%s"
                                }
                                """.formatted(UUID.randomUUID(), categoryAId)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.code").value("INVALID_PRODUCT_CATEGORY"));

        mockMvc.perform(get("/api/v1/categories/" + categoryAId)
                        .header("X-Company-Id", companyA.toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Electronics"))
                .andExpect(jsonPath("$.active").value(true));

        mockMvc.perform(get("/api/v1/products/" + productAId)
                        .header("X-Company-Id", companyA.toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Laptop"))
                .andExpect(jsonPath("$.categoryId").value(categoryAId.toString()))
                .andExpect(jsonPath("$.active").value(true));
    }

    @Test
    void shouldReturnDocumentedErrorsForInvalidCatalogueRequests() throws Exception {
        UUID companyId = UUID.randomUUID();
        UUID missingCategoryId = UUID.randomUUID();
        UUID missingProductId = UUID.randomUUID();

        mockMvc.perform(post("/api/v1/categories")
                        .header("X-Company-Id", companyId.toString())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "name": "",
                                    "description": "Invalid"
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));

        mockMvc.perform(post("/api/v1/products")
                        .header("X-Company-Id", companyId.toString())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "sku": "",
                                    "name": "",
                                    "description": "Invalid",
                                    "price": -1.00
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));

        mockMvc.perform(put("/api/v1/categories/" + missingCategoryId)
                        .header("X-Company-Id", companyId.toString())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "name": "Updated",
                                    "description": "Missing category"
                                }
                                """))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.code").value("CATEGORY_NOT_FOUND"));

        mockMvc.perform(patch("/api/v1/categories/" + missingCategoryId + "/deactivation")
                        .header("X-Company-Id", companyId.toString()))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.code").value("CATEGORY_NOT_FOUND"));

        mockMvc.perform(put("/api/v1/products/" + missingProductId)
                        .header("X-Company-Id", companyId.toString())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "name": "Updated",
                                    "description": "Missing product",
                                    "price": 10.00
                                }
                                """))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.code").value("PRODUCT_NOT_FOUND"));

        mockMvc.perform(patch("/api/v1/products/" + missingProductId + "/deactivation")
                        .header("X-Company-Id", companyId.toString()))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.code").value("PRODUCT_NOT_FOUND"));

        createCategory(companyId, "Electronics", "First category");
        mockMvc.perform(post("/api/v1/categories")
                        .header("X-Company-Id", companyId.toString())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "name": "Electronics",
                                    "description": "Duplicate category"
                                }
                                """))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.code").value("CATEGORY_NAME_DUPLICATE"));

        String sku = "SKU-" + UUID.randomUUID();
        createProduct(companyId, sku, "Laptop", "999.99", null);
        mockMvc.perform(post("/api/v1/products")
                        .header("X-Company-Id", companyId.toString())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "sku": "%s",
                                    "name": "Duplicate product",
                                    "description": "Duplicate SKU",
                                    "price": 10.00
                                }
                                """.formatted(sku)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.code").value("PRODUCT_SKU_DUPLICATE"));

        mockMvc.perform(post("/api/v1/products")
                        .header("X-Company-Id", companyId.toString())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "sku": "SKU-%s",
                                    "name": "Orphan category product",
                                    "description": "Unknown category",
                                    "price": 10.00,
                                    "categoryId": "%s"
                                }
                                """.formatted(UUID.randomUUID(), UUID.randomUUID())))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.code").value("INVALID_PRODUCT_CATEGORY"));
    }

    private UUID createCategory(UUID companyId, String name, String description) throws Exception {
        String response = mockMvc.perform(post("/api/v1/categories")
                        .header("X-Company-Id", companyId.toString())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "name": "%s",
                                    "description": "%s"
                                }
                                """.formatted(name, description)))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();

        return UUID.fromString(JsonPath.read(response, "$.id"));
    }

    private UUID createProduct(
            UUID companyId,
            String sku,
            String name,
            String price,
            UUID categoryId
    ) throws Exception {
        String response = createProductResponse(
                companyId,
                sku,
                name,
                price,
                categoryId
        );

        return UUID.fromString(JsonPath.read(response, "$.id"));
    }

    private String createProductResponse(
            UUID companyId,
            String sku,
            String name,
            String price,
            UUID categoryId
    ) throws Exception {
        String categoryField = categoryId == null
                ? ""
                : ",\n    \"categoryId\": \"%s\"".formatted(categoryId);

        return mockMvc.perform(post("/api/v1/products")
                        .header("X-Company-Id", companyId.toString())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "sku": "%s",
                                    "name": "%s",
                                    "description": "Catalogue integration product",
                                    "price": %s%s
                                }
                                """.formatted(sku, name, price, categoryField)))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();
    }
}
