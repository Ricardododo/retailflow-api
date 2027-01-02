package com.retailflow.infrastructure.adapter.in.web;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;


import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
public class ProductControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void shouldCreateProduct() throws Exception {
        UUID companyId = UUID.randomUUID();
        String sku = "SKU-" + UUID.randomUUID();

        String requestBody = """
                {
                    "sku": "%s",
                    "name": "Test product",
                    "description": "Integration test product",
                    "price": 19.99
                }
                """.formatted(sku);

        mockMvc.perform(post("/api/v1/products")
                        .header("X-Company-Id", companyId.toString())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody))
                .andExpect(status().isCreated())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.id").exists())
                .andExpect(jsonPath("$.companyId").value(companyId.toString()))
                .andExpect(jsonPath("$.sku").value(sku))
                .andExpect(jsonPath("$.name").value("Test product"))
                .andExpect(jsonPath("$.price").value(19.99))
                .andExpect(jsonPath("$.active").value(true));
    }

    @Test
    void shouldListProductsForCompany() throws Exception {
        UUID companyId = UUID.randomUUID();
        String sku = "SKU-" + UUID.randomUUID();

        String requestBody = """
            {
                "sku": "%s",
                "name": "Product to list",
                "description": "Integration test product",
                "price": 29.99
            }
            """.formatted(sku);

        mockMvc.perform(post("/api/v1/products")
                        .header("X-Company-Id", companyId.toString())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody))
                .andExpect(status().isCreated());

        mockMvc.perform(get("/api/v1/products")
                        .header("X-Company-Id", companyId.toString()))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$[0].companyId").value(companyId.toString()))
                .andExpect(jsonPath("$[0].sku").value(sku))
                .andExpect(jsonPath("$[0].name").value("Product to list"))
                .andExpect(jsonPath("$[0].price").value(29.99));
    }

    @Test
    void shouldGetProductById() throws Exception {
        UUID companyId = UUID.randomUUID();
        String sku = "SKU-" + UUID.randomUUID();

        String requestBody = """
            {
                "sku": "%s",
                "name": "Product to retrieve",
                "description": "Integration test product",
                "price": 39.99
            }
            """.formatted(sku);

        String response = mockMvc.perform(post("/api/v1/products")
                        .header("X-Company-Id", companyId.toString())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();

        UUID productId = UUID.fromString(
                com.jayway.jsonpath.JsonPath.read(response, "$.id")
        );

        mockMvc.perform(get("/api/v1/products/" + productId)
                        .header("X-Company-Id", companyId.toString()))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.id").value(productId.toString()))
                .andExpect(jsonPath("$.companyId").value(companyId.toString()))
                .andExpect(jsonPath("$.sku").value(sku))
                .andExpect(jsonPath("$.name").value("Product to retrieve"))
                .andExpect(jsonPath("$.price").value(39.99));
    }

    @Test
    void shouldReturnNotFoundWhenProductDoesNotExist() throws Exception {
        UUID companyId = UUID.randomUUID();
        UUID productId = UUID.randomUUID();

        mockMvc.perform(get("/api/v1/products/" + productId)
                        .header("X-Company-Id", companyId.toString()))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.code").value("PRODUCT_NOT_FOUND"))
                .andExpect(jsonPath("$.message").exists());
    }

    @Test
    void shouldUpdateProduct() throws Exception {
        UUID companyId = UUID.randomUUID();
        String sku = "SKU-" + UUID.randomUUID();

        String createRequest = """
            {
                "sku": "%s",
                "name": "Original product",
                "description": "Original description",
                "price": 39.99
            }
            """.formatted(sku);

        String response = mockMvc.perform(post("/api/v1/products")
                        .header("X-Company-Id", companyId.toString())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createRequest))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();

        UUID productId = UUID.fromString(
                com.jayway.jsonpath.JsonPath.read(response, "$.id")
        );

        String updateRequest = """
            {
                "name": "Updated product",
                "description": "Updated description",
                "price": 49.99
            }
            """;

        mockMvc.perform(put("/api/v1/products/" + productId)
                        .header("X-Company-Id", companyId.toString())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(updateRequest))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.id").value(productId.toString()))
                .andExpect(jsonPath("$.name").value("Updated product"))
                .andExpect(jsonPath("$.description").value("Updated description"))
                .andExpect(jsonPath("$.price").value(49.99))
                .andExpect(jsonPath("$.active").value(true));
    }

    @Test
    void shouldDeactivateProduct() throws Exception {
        UUID companyId = UUID.randomUUID();
        String sku = "SKU-" + UUID.randomUUID();

        String createRequest = """
            {
                "sku": "%s",
                "name": "Product to deactivate",
                "description": "Integration test product",
                "price": 59.99
            }
            """.formatted(sku);

        String response = mockMvc.perform(post("/api/v1/products")
                        .header("X-Company-Id", companyId.toString())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createRequest))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();

        UUID productId = UUID.fromString(
                com.jayway.jsonpath.JsonPath.read(response, "$.id")
        );

        mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders
                        .patch("/api/v1/products/" + productId + "/deactivation")
                        .header("X-Company-Id", companyId.toString()))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/v1/products/" + productId)
                        .header("X-Company-Id", companyId.toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.active").value(false));
    }

    @Test
    void shouldReturnBadRequestWhenCreatingProductWithInvalidData() throws Exception {
        UUID companyId = UUID.randomUUID();

        String requestBody = """
            {
                "sku": "",
                "name": "",
                "description": "Invalid product",
                "price": -10.00
            }
            """;

        mockMvc.perform(post("/api/v1/products")
                        .header("X-Company-Id", companyId.toString())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
    }

    @Test
    void shouldReturnConflictWhenCreatingProductWithDuplicateSku() throws Exception {
        UUID companyId = UUID.randomUUID();
        String sku = "SKU-" + UUID.randomUUID();

        String requestBody = """
            {
                "sku": "%s",
                "name": "First product",
                "description": "First product description",
                "price": 19.99
            }
            """.formatted(sku);

        mockMvc.perform(post("/api/v1/products")
                        .header("X-Company-Id", companyId.toString())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody))
                .andExpect(status().isCreated());

        String duplicateRequest = """
            {
                "sku": "%s",
                "name": "Duplicate product",
                "description": "Duplicate SKU",
                "price": 29.99
            }
            """.formatted(sku);

        mockMvc.perform(post("/api/v1/products")
                        .header("X-Company-Id", companyId.toString())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(duplicateRequest))
                .andExpect(status().isConflict())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.code").value("PRODUCT_SKU_DUPLICATE"));
    }

    @Test
    void shouldIsolateProductsBetweenCompanies() throws Exception {
        UUID companyA = UUID.randomUUID();
        UUID companyB = UUID.randomUUID();
        String sharedSku = "SKU-" + UUID.randomUUID();

        String requestBody = """
            {
                "sku": "%s",
                "name": "Company product",
                "description": "Isolation test",
                "price": 19.99
            }
            """.formatted(sharedSku);

        mockMvc.perform(post("/api/v1/products")
                        .header("X-Company-Id", companyA.toString())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/api/v1/products")
                        .header("X-Company-Id", companyB.toString())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody))
                .andExpect(status().isCreated());

        mockMvc.perform(get("/api/v1/products")
                        .header("X-Company-Id", companyA.toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].sku").value(sharedSku));

        mockMvc.perform(get("/api/v1/products")
                        .header("X-Company-Id", companyB.toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].sku").value(sharedSku));
    }

    @Test
    void shouldNotAllowCompanyToRetrieveAnotherCompanyProduct() throws Exception {
        UUID companyA = UUID.randomUUID();
        UUID companyB = UUID.randomUUID();
        String sku = "SKU-" + UUID.randomUUID();

        String requestBody = """
            {
                "sku": "%s",
                "name": "Private company product",
                "description": "Isolation test",
                "price": 19.99
            }
            """.formatted(sku);

        String response = mockMvc.perform(post("/api/v1/products")
                        .header("X-Company-Id", companyA.toString())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();

        UUID productId = UUID.fromString(
                com.jayway.jsonpath.JsonPath.read(response, "$.id")
        );

        mockMvc.perform(get("/api/v1/products/" + productId)
                        .header("X-Company-Id", companyB.toString()))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("PRODUCT_NOT_FOUND"));
    }

    @Test
    void shouldNotAllowCompanyToUpdateAnotherCompanyProduct() throws Exception {
        UUID companyA = UUID.randomUUID();
        UUID companyB = UUID.randomUUID();
        String sku = "SKU-" + UUID.randomUUID();

        String createRequest = """
            {
                "sku": "%s",
                "name": "Original product",
                "description": "Original description",
                "price": 19.99
            }
            """.formatted(sku);

        String response = mockMvc.perform(post("/api/v1/products")
                        .header("X-Company-Id", companyA.toString())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createRequest))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();

        UUID productId = UUID.fromString(
                com.jayway.jsonpath.JsonPath.read(response, "$.id")
        );

        String updateRequest = """
            {
                "name": "Modified by another company",
                "description": "Unauthorized modification",
                "price": 99.99
            }
            """;

        mockMvc.perform(put("/api/v1/products/" + productId)
                        .header("X-Company-Id", companyB.toString())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(updateRequest))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("PRODUCT_NOT_FOUND"));

        mockMvc.perform(get("/api/v1/products/" + productId)
                        .header("X-Company-Id", companyA.toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Original product"))
                .andExpect(jsonPath("$.description").value("Original description"))
                .andExpect(jsonPath("$.price").value(19.99))
                .andExpect(jsonPath("$.active").value(true));
    }
    @Test
    void shouldNotAllowCompanyToDeactivateAnotherCompanyProduct() throws Exception {
        UUID companyA = UUID.randomUUID();
        UUID companyB = UUID.randomUUID();
        String sku = "SKU-" + UUID.randomUUID();

        String createRequest = """
            {
                "sku": "%s",
                "name": "Product to protect",
                "description": "Isolation test",
                "price": 19.99
            }
            """.formatted(sku);

        String response = mockMvc.perform(post("/api/v1/products")
                        .header("X-Company-Id", companyA.toString())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createRequest))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();

        UUID productId = UUID.fromString(
                com.jayway.jsonpath.JsonPath.read(response, "$.id")
        );

        mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders
                        .patch("/api/v1/products/" + productId + "/deactivation")
                        .header("X-Company-Id", companyB.toString()))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("PRODUCT_NOT_FOUND"));

        mockMvc.perform(get("/api/v1/products/" + productId)
                        .header("X-Company-Id", companyA.toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.active").value(true));
    }

    @Test
    void shouldReturnBadRequestWhenUpdatingProductWithInvalidData() throws Exception {
        UUID companyId = UUID.randomUUID();

        String productId = mockMvc.perform(post("/api/v1/products")
                        .header("X-Company-Id", companyId.toString())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                            {
                                "sku": "SKU-VALIDATION",
                                "name": "Valid product",
                                "description": "Test",
                                "price": 10.00
                            }
                            """))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();

        String id = com.jayway.jsonpath.JsonPath.read(productId, "$.id");

        mockMvc.perform(put("/api/v1/products/" + id)
                        .header("X-Company-Id", companyId.toString())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                            {
                                "name": "",
                                "description": "Invalid update",
                                "price": -1
                            }
                            """))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"))
                .andExpect(jsonPath("$.message").exists());
    }

    @Test
    void shouldCreateProductWithCategory() throws Exception {
        UUID companyId = UUID.randomUUID();
        UUID categoryId = createCategory(companyId, "Electronics");
        String sku = "SKU-" + UUID.randomUUID();

        mockMvc.perform(post("/api/v1/products")
                        .header("X-Company-Id", companyId.toString())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                            {
                                "sku": "%s",
                                "name": "Laptop",
                                "description": "Business laptop",
                                "price": 999.99,
                                "categoryId": "%s"
                            }
                            """.formatted(sku, categoryId)))
                .andExpect(status().isCreated())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.sku").value(sku))
                .andExpect(jsonPath("$.categoryId").value(categoryId.toString()));
    }

    @Test
    void shouldUpdateProductCategory() throws Exception {
        UUID companyId = UUID.randomUUID();
        UUID categoryId = createCategory(companyId, "Electronics");
        String sku = "SKU-" + UUID.randomUUID();

        String response = mockMvc.perform(post("/api/v1/products")
                        .header("X-Company-Id", companyId.toString())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                            {
                                "sku": "%s",
                                "name": "Laptop",
                                "description": "Business laptop",
                                "price": 999.99
                            }
                            """.formatted(sku)))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();

        UUID productId = UUID.fromString(
                com.jayway.jsonpath.JsonPath.read(response, "$.id")
        );

        mockMvc.perform(put("/api/v1/products/" + productId)
                        .header("X-Company-Id", companyId.toString())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                            {
                                "name": "Gaming Laptop",
                                "description": "Updated description",
                                "price": 1299.99,
                                "categoryId": "%s"
                            }
                            """.formatted(categoryId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.categoryId").value(categoryId.toString()));

        mockMvc.perform(get("/api/v1/products/" + productId)
                        .header("X-Company-Id", companyId.toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.categoryId").value(categoryId.toString()));
    }

    @Test
    void shouldReturnBadRequestWhenCreatingProductWithNonExistentCategory() throws Exception {
        UUID companyId = UUID.randomUUID();
        String sku = "SKU-" + UUID.randomUUID();

        mockMvc.perform(post("/api/v1/products")
                        .header("X-Company-Id", companyId.toString())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                            {
                                "sku": "%s",
                                "name": "Laptop",
                                "description": "Business laptop",
                                "price": 999.99,
                                "categoryId": "%s"
                            }
                            """.formatted(sku, UUID.randomUUID())))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.code").value("INVALID_PRODUCT_CATEGORY"))
                .andExpect(jsonPath("$.message").exists());
    }

    @Test
    void shouldReturnBadRequestWhenCreatingProductWithAnotherCompanyCategory() throws Exception {
        UUID companyA = UUID.randomUUID();
        UUID companyB = UUID.randomUUID();
        UUID categoryId = createCategory(companyA, "Electronics");
        String sku = "SKU-" + UUID.randomUUID();

        mockMvc.perform(post("/api/v1/products")
                        .header("X-Company-Id", companyB.toString())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                            {
                                "sku": "%s",
                                "name": "Laptop",
                                "description": "Business laptop",
                                "price": 999.99,
                                "categoryId": "%s"
                            }
                            """.formatted(sku, categoryId)))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.code").value("INVALID_PRODUCT_CATEGORY"))
                .andExpect(jsonPath("$.message").exists());
    }

    @Test
    void shouldReturnBadRequestWhenCreatingProductWithInactiveCategory() throws Exception {
        UUID companyId = UUID.randomUUID();
        UUID categoryId = createCategory(companyId, "Electronics");

        mockMvc.perform(patch("/api/v1/categories/" + categoryId + "/deactivation")
                        .header("X-Company-Id", companyId.toString()))
                .andExpect(status().isNoContent());

        String sku = "SKU-" + UUID.randomUUID();

        mockMvc.perform(post("/api/v1/products")
                        .header("X-Company-Id", companyId.toString())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                            {
                                "sku": "%s",
                                "name": "Laptop",
                                "description": "Business laptop",
                                "price": 999.99,
                                "categoryId": "%s"
                            }
                            """.formatted(sku, categoryId)))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.code").value("INVALID_PRODUCT_CATEGORY"))
                .andExpect(jsonPath("$.message").exists());
    }

    @Test
    void shouldReturnBadRequestWhenCompanyHeaderIsMissing() throws Exception {
        mockMvc.perform(get("/api/v1/products"))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.code").value("BAD_REQUEST"))
                .andExpect(jsonPath("$.message").isNotEmpty());
    }

    @Test
    void shouldReturnBadRequestWhenCompanyHeaderIsInvalid() throws Exception {
        mockMvc.perform(get("/api/v1/products")
                        .header("X-Company-Id", "not-a-uuid"))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.code").value("BAD_REQUEST"))
                .andExpect(jsonPath("$.message").isNotEmpty());
    }

    @Test
    void shouldReturnBadRequestWhenProductIdIsInvalid() throws Exception {
        UUID companyId = UUID.randomUUID();

        mockMvc.perform(get("/api/v1/products/not-a-uuid")
                        .header("X-Company-Id", companyId.toString()))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.code").value("BAD_REQUEST"))
                .andExpect(jsonPath("$.message").isNotEmpty());
    }

    @Test
    void shouldReturnBadRequestWhenRequestBodyIsMalformed() throws Exception {
        UUID companyId = UUID.randomUUID();

        mockMvc.perform(post("/api/v1/products")
                        .header("X-Company-Id", companyId.toString())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{invalid-json"))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.code").value("BAD_REQUEST"))
                .andExpect(jsonPath("$.message").isNotEmpty());
    }

    @Test
    void shouldReturnBadRequestWhenCreatingProductWithMoreThanTwoPriceDecimals() throws Exception {
        UUID companyId = UUID.randomUUID();

        mockMvc.perform(post("/api/v1/products")
                        .header("X-Company-Id", companyId.toString())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                            {
                                "sku": "%s",
                                "name": "Price scale product",
                                "price": 10.999
                            }
                            """.formatted("SKU-" + UUID.randomUUID())))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"))
                .andExpect(jsonPath("$.message").value(org.hamcrest.Matchers.containsString("price")));
    }

    @Test
    void shouldReturnBadRequestWhenUpdatingProductWithMoreThanTwoPriceDecimals() throws Exception {
        UUID companyId = UUID.randomUUID();
        String response = mockMvc.perform(post("/api/v1/products")
                        .header("X-Company-Id", companyId.toString())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                            {
                                "sku": "%s",
                                "name": "Price scale product",
                                "price": 10.00
                            }
                            """.formatted("SKU-" + UUID.randomUUID())))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();

        String productId = com.jayway.jsonpath.JsonPath.read(response, "$.id");

        mockMvc.perform(put("/api/v1/products/" + productId)
                        .header("X-Company-Id", companyId.toString())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                            {
                                "name": "Price scale product",
                                "price": 10.999
                            }
                            """))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"))
                .andExpect(jsonPath("$.message").value(org.hamcrest.Matchers.containsString("price")));
    }

    @Test
    void shouldReturnBadRequestWhenRequestContainsUnknownProperty() throws Exception {
        UUID companyId = UUID.randomUUID();

        mockMvc.perform(post("/api/v1/products")
                        .header("X-Company-Id", companyId.toString())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                            {
                                "sku": "%s",
                                "name": "Unknown property product",
                                "price": 10.00,
                                "unexpectedProperty": true
                            }
                            """.formatted("SKU-" + UUID.randomUUID())))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.code").value("BAD_REQUEST"))
                .andExpect(jsonPath("$.message").isNotEmpty());
    }

    private UUID createCategory(UUID companyId, String name) throws Exception {
        String response = mockMvc.perform(post("/api/v1/categories")
                        .header("X-Company-Id", companyId.toString())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                            {
                                "name": "%s",
                                "description": "Category for product tests"
                            }
                            """.formatted(name)))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();

        return UUID.fromString(
                com.jayway.jsonpath.JsonPath.read(response, "$.id")
        );
    }
}
