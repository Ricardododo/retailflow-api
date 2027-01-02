package com.retailflow.infrastructure.adapter.in.web;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
public class InventoryControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void shouldGetInventoryWhenStockExists() throws Exception {
        UUID companyId = UUID.randomUUID();
        UUID productId = createProduct(companyId);
        registerInbound(companyId, productId, 10, "Initial stock");

        mockMvc.perform(get("/api/v1/inventory/products/" + productId)
                        .header("X-Company-Id", companyId.toString()))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.id").exists())
                .andExpect(jsonPath("$.companyId").value(companyId.toString()))
                .andExpect(jsonPath("$.productId").value(productId.toString()))
                .andExpect(jsonPath("$.quantity").value(10));
    }

    @Test
    void shouldRegisterInboundStock() throws Exception {
        UUID companyId = UUID.randomUUID();
        UUID productId = createProduct(companyId);

        mockMvc.perform(post("/api/v1/inventory/products/" + productId + "/movements/inbound")
                        .header("X-Company-Id", companyId.toString())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "quantity": 10,
                                    "reason": "Supplier delivery"
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.id").exists())
                .andExpect(jsonPath("$.companyId").value(companyId.toString()))
                .andExpect(jsonPath("$.productId").value(productId.toString()))
                .andExpect(jsonPath("$.type").value("INBOUND"))
                .andExpect(jsonPath("$.quantityChange").value(10))
                .andExpect(jsonPath("$.resultingStock").value(10))
                .andExpect(jsonPath("$.occurredAt").value(
                        org.hamcrest.Matchers.matchesPattern("\\d{4}-\\d{2}-\\d{2}T.*Z")
                ))
                .andExpect(jsonPath("$.reason").value("Supplier delivery"));

        mockMvc.perform(get("/api/v1/inventory/products/" + productId)
                        .header("X-Company-Id", companyId.toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.quantity").value(10));
    }

    @Test
    void shouldRegisterOutboundStock() throws Exception {
        UUID companyId = UUID.randomUUID();
        UUID productId = createProduct(companyId);
        registerInbound(companyId, productId, 10, "Initial stock");

        mockMvc.perform(post("/api/v1/inventory/products/" + productId + "/movements/outbound")
                        .header("X-Company-Id", companyId.toString())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "quantity": 4,
                                    "reason": "Customer order"
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.id").exists())
                .andExpect(jsonPath("$.companyId").value(companyId.toString()))
                .andExpect(jsonPath("$.productId").value(productId.toString()))
                .andExpect(jsonPath("$.type").value("OUTBOUND"))
                .andExpect(jsonPath("$.quantityChange").value(-4))
                .andExpect(jsonPath("$.resultingStock").value(6))
                .andExpect(jsonPath("$.occurredAt").exists())
                .andExpect(jsonPath("$.reason").value("Customer order"));

        mockMvc.perform(get("/api/v1/inventory/products/" + productId)
                        .header("X-Company-Id", companyId.toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.quantity").value(6));
    }

    @Test
    void shouldRegisterPositiveStockAdjustment() throws Exception {
        UUID companyId = UUID.randomUUID();
        UUID productId = createProduct(companyId);
        registerInbound(companyId, productId, 5, "Initial stock");

        mockMvc.perform(post("/api/v1/inventory/products/" + productId + "/movements/adjustment")
                        .header("X-Company-Id", companyId.toString())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "quantityChange": 3,
                                    "reason": "Inventory count correction"
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.id").exists())
                .andExpect(jsonPath("$.companyId").value(companyId.toString()))
                .andExpect(jsonPath("$.productId").value(productId.toString()))
                .andExpect(jsonPath("$.type").value("ADJUSTMENT"))
                .andExpect(jsonPath("$.quantityChange").value(3))
                .andExpect(jsonPath("$.resultingStock").value(8))
                .andExpect(jsonPath("$.occurredAt").exists())
                .andExpect(jsonPath("$.reason").value("Inventory count correction"));

        mockMvc.perform(get("/api/v1/inventory/products/" + productId)
                        .header("X-Company-Id", companyId.toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.quantity").value(8));
    }

    @Test
    void shouldRegisterNegativeStockAdjustment() throws Exception {
        UUID companyId = UUID.randomUUID();
        UUID productId = createProduct(companyId);
        registerInbound(companyId, productId, 10, "Initial stock");

        mockMvc.perform(post("/api/v1/inventory/products/" + productId + "/movements/adjustment")
                        .header("X-Company-Id", companyId.toString())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "quantityChange": -4,
                                    "reason": "Damaged products"
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.type").value("ADJUSTMENT"))
                .andExpect(jsonPath("$.quantityChange").value(-4))
                .andExpect(jsonPath("$.resultingStock").value(6))
                .andExpect(jsonPath("$.reason").value("Damaged products"));

        mockMvc.perform(get("/api/v1/inventory/products/" + productId)
                        .header("X-Company-Id", companyId.toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.quantity").value(6));
    }

    @Test
    void shouldListStockMovementsChronologically() throws Exception {
        UUID companyId = UUID.randomUUID();
        UUID productId = createProduct(companyId);
        registerInbound(companyId, productId, 10, "Initial stock");
        registerOutbound(companyId, productId, 4, "Customer order");

        mockMvc.perform(get("/api/v1/inventory/products/" + productId + "/movements")
                        .header("X-Company-Id", companyId.toString()))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].companyId").value(companyId.toString()))
                .andExpect(jsonPath("$[0].productId").value(productId.toString()))
                .andExpect(jsonPath("$[0].type").value("INBOUND"))
                .andExpect(jsonPath("$[0].quantityChange").value(10))
                .andExpect(jsonPath("$[0].resultingStock").value(10))
                .andExpect(jsonPath("$[0].occurredAt").exists())
                .andExpect(jsonPath("$[0].reason").value("Initial stock"))
                .andExpect(jsonPath("$[1].type").value("OUTBOUND"))
                .andExpect(jsonPath("$[1].quantityChange").value(-4))
                .andExpect(jsonPath("$[1].resultingStock").value(6))
                .andExpect(jsonPath("$[1].reason").value("Customer order"));
    }

    @Test
    void shouldReturnNotFoundWhenInventoryDoesNotExist() throws Exception {
        UUID companyId = UUID.randomUUID();
        UUID productId = createProduct(companyId);

        mockMvc.perform(get("/api/v1/inventory/products/" + productId)
                        .header("X-Company-Id", companyId.toString()))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.code").value("INVENTORY_NOT_FOUND"))
                .andExpect(jsonPath("$.message").isNotEmpty());

        mockMvc.perform(post("/api/v1/inventory/products/" + productId + "/movements/outbound")
                        .header("X-Company-Id", companyId.toString())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "quantity": 1
                                }
                                """))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.code").value("INVENTORY_NOT_FOUND"));
    }

    @Test
    void shouldReturnNotFoundWhenProductDoesNotExist() throws Exception {
        UUID companyId = UUID.randomUUID();
        UUID productId = UUID.randomUUID();

        mockMvc.perform(get("/api/v1/inventory/products/" + productId)
                        .header("X-Company-Id", companyId.toString()))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.code").value("PRODUCT_NOT_FOUND"));

        mockMvc.perform(post("/api/v1/inventory/products/" + productId + "/movements/inbound")
                        .header("X-Company-Id", companyId.toString())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "quantity": 5
                                }
                                """))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.code").value("PRODUCT_NOT_FOUND"));
    }

    @Test
    void shouldReturnConflictWhenOutboundStockIsInsufficient() throws Exception {
        UUID companyId = UUID.randomUUID();
        UUID productId = createProduct(companyId);
        registerInbound(companyId, productId, 10, "Initial stock");

        mockMvc.perform(post("/api/v1/inventory/products/" + productId + "/movements/outbound")
                        .header("X-Company-Id", companyId.toString())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "quantity": 11,
                                    "reason": "Too large order"
                                }
                                """))
                .andExpect(status().isConflict())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.code").value("INSUFFICIENT_STOCK"))
                .andExpect(jsonPath("$.message").isNotEmpty());

        mockMvc.perform(get("/api/v1/inventory/products/" + productId)
                        .header("X-Company-Id", companyId.toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.quantity").value(10));

        mockMvc.perform(get("/api/v1/inventory/products/" + productId + "/movements")
                        .header("X-Company-Id", companyId.toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));
    }

    @Test
    void shouldReturnConflictWhenAdjustmentResultsInNegativeStock() throws Exception {
        UUID companyId = UUID.randomUUID();
        UUID productId = createProduct(companyId);
        registerInbound(companyId, productId, 10, "Initial stock");

        mockMvc.perform(post("/api/v1/inventory/products/" + productId + "/movements/adjustment")
                        .header("X-Company-Id", companyId.toString())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "quantityChange": -11,
                                    "reason": "Invalid adjustment"
                                }
                                """))
                .andExpect(status().isConflict())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.code").value("INSUFFICIENT_STOCK"));

        mockMvc.perform(get("/api/v1/inventory/products/" + productId)
                        .header("X-Company-Id", companyId.toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.quantity").value(10));
    }

    @Test
    void shouldReturnBadRequestWhenCompanyHeaderIsMissingOnEveryEndpoint() throws Exception {
        UUID productId = UUID.randomUUID();
        String productPath = "/api/v1/inventory/products/" + productId;

        mockMvc.perform(get(productPath))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("BAD_REQUEST"));
        mockMvc.perform(post(productPath + "/movements/inbound")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"quantity\": 1}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("BAD_REQUEST"));
        mockMvc.perform(post(productPath + "/movements/outbound")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"quantity\": 1}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("BAD_REQUEST"));
        mockMvc.perform(post(productPath + "/movements/adjustment")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"quantityChange\": 1}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("BAD_REQUEST"));
        mockMvc.perform(get(productPath + "/movements"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("BAD_REQUEST"));
    }

    @Test
    void shouldReturnBadRequestWhenCompanyHeaderIsInvalid() throws Exception {
        UUID productId = createProduct(UUID.randomUUID());

        mockMvc.perform(get("/api/v1/inventory/products/" + productId)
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

        mockMvc.perform(get("/api/v1/inventory/products/not-a-uuid")
                        .header("X-Company-Id", companyId.toString()))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.code").value("BAD_REQUEST"));

        mockMvc.perform(post("/api/v1/inventory/products/not-a-uuid/movements/inbound")
                        .header("X-Company-Id", companyId.toString())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"quantity\": 5}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.code").value("BAD_REQUEST"));
    }

    @Test
    void shouldReturnBadRequestWhenRequestBodyIsMalformed() throws Exception {
        UUID companyId = UUID.randomUUID();
        UUID productId = createProduct(companyId);

        mockMvc.perform(post("/api/v1/inventory/products/" + productId + "/movements/inbound")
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
    void shouldReturnBadRequestWhenInboundQuantityIsInvalid() throws Exception {
        UUID companyId = UUID.randomUUID();
        UUID productId = createProduct(companyId);
        String path = "/api/v1/inventory/products/" + productId + "/movements/inbound";

        mockMvc.perform(post(path)
                        .header("X-Company-Id", companyId.toString())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"quantity\": 0}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"))
                .andExpect(jsonPath("$.message").isNotEmpty());

        mockMvc.perform(post(path)
                        .header("X-Company-Id", companyId.toString())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"quantity\": -5}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));

        mockMvc.perform(post(path)
                        .header("X-Company-Id", companyId.toString())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));

        mockMvc.perform(post(path)
                        .header("X-Company-Id", companyId.toString())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"quantity\": 5, \"reason\": \"" + "x".repeat(501) + "\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
    }

    @Test
    void shouldReturnBadRequestWhenOutboundQuantityIsInvalid() throws Exception {
        UUID companyId = UUID.randomUUID();
        UUID productId = createProduct(companyId);
        String path = "/api/v1/inventory/products/" + productId + "/movements/outbound";

        mockMvc.perform(post(path)
                        .header("X-Company-Id", companyId.toString())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"quantity\": 0}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));

        mockMvc.perform(post(path)
                        .header("X-Company-Id", companyId.toString())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"quantity\": -1}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));

        mockMvc.perform(post(path)
                        .header("X-Company-Id", companyId.toString())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
    }

    @Test
    void shouldReturnBadRequestWhenAdjustmentIsInvalid() throws Exception {
        UUID companyId = UUID.randomUUID();
        UUID productId = createProduct(companyId);
        String path = "/api/v1/inventory/products/" + productId + "/movements/adjustment";

        mockMvc.perform(post(path)
                        .header("X-Company-Id", companyId.toString())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"quantityChange\": 0}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"))
                .andExpect(jsonPath("$.message").isNotEmpty());

        mockMvc.perform(post(path)
                        .header("X-Company-Id", companyId.toString())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
    }

    @Test
    void shouldIsolateInventoryBetweenCompanies() throws Exception {
        UUID companyA = UUID.randomUUID();
        UUID companyB = UUID.randomUUID();
        UUID productId = createProduct(companyA);
        registerInbound(companyA, productId, 10, "Initial stock");

        mockMvc.perform(get("/api/v1/inventory/products/" + productId)
                        .header("X-Company-Id", companyB.toString()))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("PRODUCT_NOT_FOUND"));

        mockMvc.perform(post("/api/v1/inventory/products/" + productId + "/movements/inbound")
                        .header("X-Company-Id", companyB.toString())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"quantity\": 5}"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("PRODUCT_NOT_FOUND"));

        mockMvc.perform(post("/api/v1/inventory/products/" + productId + "/movements/outbound")
                        .header("X-Company-Id", companyB.toString())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"quantity\": 5}"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("PRODUCT_NOT_FOUND"));

        mockMvc.perform(post("/api/v1/inventory/products/" + productId + "/movements/adjustment")
                        .header("X-Company-Id", companyB.toString())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"quantityChange\": 5}"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("PRODUCT_NOT_FOUND"));

        mockMvc.perform(get("/api/v1/inventory/products/" + productId + "/movements")
                        .header("X-Company-Id", companyB.toString()))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("PRODUCT_NOT_FOUND"));

        mockMvc.perform(get("/api/v1/inventory/products/" + productId)
                        .header("X-Company-Id", companyA.toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.quantity").value(10));

        mockMvc.perform(get("/api/v1/inventory/products/" + productId + "/movements")
                        .header("X-Company-Id", companyA.toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));
    }

    private UUID createProduct(UUID companyId) throws Exception {
        String response = mockMvc.perform(post("/api/v1/products")
                        .header("X-Company-Id", companyId.toString())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "sku": "SKU-%s",
                                    "name": "Inventory test product",
                                    "description": "Product for inventory tests",
                                    "price": 19.99
                                }
                                """.formatted(UUID.randomUUID())))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();

        return UUID.fromString(JsonPath.read(response, "$.id"));
    }

    private void registerInbound(
            UUID companyId,
            UUID productId,
            int quantity,
            String reason
    ) throws Exception {
        mockMvc.perform(post("/api/v1/inventory/products/" + productId + "/movements/inbound")
                        .header("X-Company-Id", companyId.toString())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "quantity": %d,
                                    "reason": "%s"
                                }
                                """.formatted(quantity, reason)))
                .andExpect(status().isCreated());
    }

    private void registerOutbound(
            UUID companyId,
            UUID productId,
            int quantity,
            String reason
    ) throws Exception {
        mockMvc.perform(post("/api/v1/inventory/products/" + productId + "/movements/outbound")
                        .header("X-Company-Id", companyId.toString())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "quantity": %d,
                                    "reason": "%s"
                                }
                                """.formatted(quantity, reason)))
                .andExpect(status().isCreated());
    }
}
