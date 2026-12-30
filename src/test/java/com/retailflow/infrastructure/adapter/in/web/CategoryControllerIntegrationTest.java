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
public class CategoryControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void shouldCreateCategory() throws Exception {
        UUID companyId = UUID.randomUUID();

        mockMvc.perform(post("/api/v1/categories")
                        .header("X-Company-Id", companyId.toString())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "name": "Electronics",
                                    "description": "Electronic products"
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.id").exists())
                .andExpect(jsonPath("$.companyId").value(companyId.toString()))
                .andExpect(jsonPath("$.name").value("Electronics"))
                .andExpect(jsonPath("$.description").value("Electronic products"))
                .andExpect(jsonPath("$.active").value(true));
    }

    @Test
    void shouldListCategoriesForCompany() throws Exception {
        UUID companyId = UUID.randomUUID();

        mockMvc.perform(post("/api/v1/categories")
                        .header("X-Company-Id", companyId.toString())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "name": "Electronics",
                                    "description": "Electronic products"
                                }
                                """))
                .andExpect(status().isCreated());

        mockMvc.perform(get("/api/v1/categories")
                        .header("X-Company-Id", companyId.toString()))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].companyId").value(companyId.toString()))
                .andExpect(jsonPath("$[0].name").value("Electronics"))
                .andExpect(jsonPath("$[0].active").value(true));
    }

    @Test
    void shouldGetCategoryById() throws Exception {
        UUID companyId = UUID.randomUUID();
        String response = createCategory(companyId, "Electronics");

        UUID categoryId = UUID.fromString(
                com.jayway.jsonpath.JsonPath.read(response, "$.id")
        );

        mockMvc.perform(get("/api/v1/categories/" + categoryId)
                        .header("X-Company-Id", companyId.toString()))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.id").value(categoryId.toString()))
                .andExpect(jsonPath("$.companyId").value(companyId.toString()))
                .andExpect(jsonPath("$.name").value("Electronics"))
                .andExpect(jsonPath("$.description").value("Electronic products"))
                .andExpect(jsonPath("$.active").value(true));
    }

    @Test
    void shouldReturnNotFoundWhenCategoryDoesNotExist() throws Exception {
        UUID companyId = UUID.randomUUID();
        UUID categoryId = UUID.randomUUID();

        mockMvc.perform(get("/api/v1/categories/" + categoryId)
                        .header("X-Company-Id", companyId.toString()))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.code").value("CATEGORY_NOT_FOUND"))
                .andExpect(jsonPath("$.message").exists());
    }

    @Test
    void shouldUpdateCategory() throws Exception {
        UUID companyId = UUID.randomUUID();
        String response = createCategory(companyId, "Electronics");

        UUID categoryId = UUID.fromString(
                com.jayway.jsonpath.JsonPath.read(response, "$.id")
        );

        mockMvc.perform(put("/api/v1/categories/" + categoryId)
                        .header("X-Company-Id", companyId.toString())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "name": "Technology",
                                    "description": "Updated description"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.id").value(categoryId.toString()))
                .andExpect(jsonPath("$.name").value("Technology"))
                .andExpect(jsonPath("$.description").value("Updated description"))
                .andExpect(jsonPath("$.active").value(true));
    }

    @Test
    void shouldDeactivateCategory() throws Exception {
        UUID companyId = UUID.randomUUID();
        String response = createCategory(companyId, "Electronics");

        UUID categoryId = UUID.fromString(
                com.jayway.jsonpath.JsonPath.read(response, "$.id")
        );

        mockMvc.perform(patch("/api/v1/categories/" + categoryId + "/deactivation")
                        .header("X-Company-Id", companyId.toString()))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/v1/categories/" + categoryId)
                        .header("X-Company-Id", companyId.toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.active").value(false));
    }

    @Test
    void shouldReturnBadRequestWhenCreatingCategoryWithInvalidData() throws Exception {
        UUID companyId = UUID.randomUUID();

        mockMvc.perform(post("/api/v1/categories")
                        .header("X-Company-Id", companyId.toString())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "name": "",
                                    "description": "Invalid category"
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"))
                .andExpect(jsonPath("$.message").exists());
    }

    @Test
    void shouldReturnBadRequestWhenUpdatingCategoryWithInvalidData() throws Exception {
        UUID companyId = UUID.randomUUID();
        String response = createCategory(companyId, "Electronics");

        UUID categoryId = UUID.fromString(
                com.jayway.jsonpath.JsonPath.read(response, "$.id")
        );

        mockMvc.perform(put("/api/v1/categories/" + categoryId)
                        .header("X-Company-Id", companyId.toString())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "name": "",
                                    "description": "Invalid update"
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"))
                .andExpect(jsonPath("$.message").exists());
    }

    @Test
    void shouldReturnConflictWhenCreatingCategoryWithDuplicateName() throws Exception {
        UUID companyId = UUID.randomUUID();
        createCategory(companyId, "Electronics");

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
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.code").value("CATEGORY_NAME_DUPLICATE"))
                .andExpect(jsonPath("$.message").exists());
    }

    @Test
    void shouldReturnConflictWhenUpdatingCategoryWithDuplicateName() throws Exception {
        UUID companyId = UUID.randomUUID();
        createCategory(companyId, "Electronics");
        String response = createCategory(companyId, "Furniture");

        UUID categoryId = UUID.fromString(
                com.jayway.jsonpath.JsonPath.read(response, "$.id")
        );

        mockMvc.perform(put("/api/v1/categories/" + categoryId)
                        .header("X-Company-Id", companyId.toString())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "name": "Electronics",
                                    "description": "Duplicate name"
                                }
                                """))
                .andExpect(status().isConflict())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.code").value("CATEGORY_NAME_DUPLICATE"))
                .andExpect(jsonPath("$.message").exists());
    }

    @Test
    void shouldAllowSameCategoryNameForDifferentCompanies() throws Exception {
        UUID companyA = UUID.randomUUID();
        UUID companyB = UUID.randomUUID();

        createCategory(companyA, "Electronics");
        createCategory(companyB, "Electronics");

        mockMvc.perform(get("/api/v1/categories")
                        .header("X-Company-Id", companyA.toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].name").value("Electronics"));

        mockMvc.perform(get("/api/v1/categories")
                        .header("X-Company-Id", companyB.toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].name").value("Electronics"));
    }

    @Test
    void shouldNotAllowCompanyToRetrieveAnotherCompanyCategory() throws Exception {
        UUID companyA = UUID.randomUUID();
        UUID companyB = UUID.randomUUID();
        String response = createCategory(companyA, "Electronics");

        UUID categoryId = UUID.fromString(
                com.jayway.jsonpath.JsonPath.read(response, "$.id")
        );

        mockMvc.perform(get("/api/v1/categories/" + categoryId)
                        .header("X-Company-Id", companyB.toString()))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("CATEGORY_NOT_FOUND"));
    }

    @Test
    void shouldNotAllowCompanyToUpdateAnotherCompanyCategory() throws Exception {
        UUID companyA = UUID.randomUUID();
        UUID companyB = UUID.randomUUID();
        String response = createCategory(companyA, "Electronics");

        UUID categoryId = UUID.fromString(
                com.jayway.jsonpath.JsonPath.read(response, "$.id")
        );

        mockMvc.perform(put("/api/v1/categories/" + categoryId)
                        .header("X-Company-Id", companyB.toString())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "name": "Modified by another company",
                                    "description": "Unauthorized modification"
                                }
                                """))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("CATEGORY_NOT_FOUND"));

        mockMvc.perform(get("/api/v1/categories/" + categoryId)
                        .header("X-Company-Id", companyA.toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Electronics"));
    }

    @Test
    void shouldNotAllowCompanyToDeactivateAnotherCompanyCategory() throws Exception {
        UUID companyA = UUID.randomUUID();
        UUID companyB = UUID.randomUUID();
        String response = createCategory(companyA, "Electronics");

        UUID categoryId = UUID.fromString(
                com.jayway.jsonpath.JsonPath.read(response, "$.id")
        );

        mockMvc.perform(patch("/api/v1/categories/" + categoryId + "/deactivation")
                        .header("X-Company-Id", companyB.toString()))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("CATEGORY_NOT_FOUND"));

        mockMvc.perform(get("/api/v1/categories/" + categoryId)
                        .header("X-Company-Id", companyA.toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.active").value(true));
    }

    @Test
    void shouldReturnBadRequestWhenCompanyHeaderIsMissing() throws Exception {
        mockMvc.perform(get("/api/v1/categories"))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.code").value("BAD_REQUEST"))
                .andExpect(jsonPath("$.message").isNotEmpty());
    }

    @Test
    void shouldReturnBadRequestWhenCompanyHeaderIsInvalid() throws Exception {
        mockMvc.perform(get("/api/v1/categories")
                        .header("X-Company-Id", "not-a-uuid"))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.code").value("BAD_REQUEST"))
                .andExpect(jsonPath("$.message").isNotEmpty());
    }

    @Test
    void shouldReturnBadRequestWhenCategoryIdIsInvalid() throws Exception {
        UUID companyId = UUID.randomUUID();

        mockMvc.perform(get("/api/v1/categories/not-a-uuid")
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

        mockMvc.perform(post("/api/v1/categories")
                        .header("X-Company-Id", companyId.toString())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{invalid-json"))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.code").value("BAD_REQUEST"))
                .andExpect(jsonPath("$.message").isNotEmpty());
    }

    private String createCategory(UUID companyId, String name) throws Exception {
        return mockMvc.perform(post("/api/v1/categories")
                        .header("X-Company-Id", companyId.toString())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "name": "%s",
                                    "description": "Electronic products"
                                }
                                """.formatted(name)))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();
    }
}
