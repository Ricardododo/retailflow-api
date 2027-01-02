package com.retailflow.infrastructure.adapter.in.web;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.RequestBuilder;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class SecurityMultitenancyIntegrationTest {

    private static final List<String> FORBIDDEN_ERROR_DETAILS = List.of(
            "exception",
            "stacktrace",
            "stack trace",
            "trace",
            "hibernate",
            "org.springframework",
            "com.retailflow",
            "jdbc",
            "postgresql",
            "psqlexception",
            "sqlstate",
            "select ",
            "insert into",
            "update ",
            "delete from",
            "drop table",
            "table "
    );

    @Autowired
    private MockMvc mockMvc;

    @Test
    void shouldNotCreateOrderOrDeductStockWhenOrderMixesCompanies() throws Exception {
        UUID companyA = UUID.randomUUID();
        UUID companyB = UUID.randomUUID();
        UUID customerA = createCustomer(companyA);
        UUID productA = createProduct(companyA, "10.00");
        UUID productB = createProduct(companyB, "20.00");
        registerInbound(companyA, productA, 10);
        registerInbound(companyB, productB, 10);

        mockMvc.perform(post("/api/v1/orders")
                        .header("X-Company-Id", companyA.toString())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "customerId": "%s",
                                    "lines": [
                                        {
                                            "productId": "%s",
                                            "quantity": 2
                                        },
                                        {
                                            "productId": "%s",
                                            "quantity": 1
                                        }
                                    ]
                                }
                                """.formatted(customerA, productA, productB)))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.code").value("PRODUCT_NOT_FOUND"));

        mockMvc.perform(get("/api/v1/inventory/products/" + productA)
                        .header("X-Company-Id", companyA.toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.quantity").value(10));

        mockMvc.perform(get("/api/v1/inventory/products/" + productB)
                        .header("X-Company-Id", companyB.toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.quantity").value(10));

        mockMvc.perform(get("/api/v1/inventory/products/" + productA + "/movements")
                        .header("X-Company-Id", companyA.toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));

        mockMvc.perform(get("/api/v1/inventory/products/" + productB + "/movements")
                        .header("X-Company-Id", companyB.toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));

        mockMvc.perform(get("/api/v1/orders")
                        .header("X-Company-Id", companyA.toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));

        mockMvc.perform(get("/api/v1/orders")
                        .header("X-Company-Id", companyB.toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void shouldStoreSqlMetacharactersLiterallyAndKeepOperationsAvailable() throws Exception {
        UUID companyId = UUID.randomUUID();
        String sqlLikeSku = "SKU-'; DROP TABLE products;--";
        String sqlLikeName = "Robert'); DROP TABLE products;--";

        String response = mockMvc.perform(post("/api/v1/products")
                        .header("X-Company-Id", companyId.toString())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "sku": "%s",
                                    "name": "%s",
                                    "price": 15.00
                                }
                                """.formatted(sqlLikeSku, sqlLikeName)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.sku").value(sqlLikeSku))
                .andExpect(jsonPath("$.name").value(sqlLikeName))
                .andReturn()
                .getResponse()
                .getContentAsString();

        String productId = JsonPath.read(response, "$.id");

        mockMvc.perform(get("/api/v1/products/" + productId)
                        .header("X-Company-Id", companyId.toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.sku").value(sqlLikeSku))
                .andExpect(jsonPath("$.name").value(sqlLikeName));

        mockMvc.perform(get("/api/v1/products")
                        .header("X-Company-Id", companyId.toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].name").value(sqlLikeName));

        createProduct(companyId, "5.00");

        mockMvc.perform(get("/api/v1/products")
                        .header("X-Company-Id", companyId.toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2));
    }

    @Test
    void shouldReturnSafeErrorResponsesForMalformedOrInvalidRequests() throws Exception {
        UUID companyId = UUID.randomUUID();
        UUID productId = UUID.randomUUID();

        List<Scenario> scenarios = List.of(
                new Scenario("missing header", get("/api/v1/categories"), 400, "BAD_REQUEST"),
                new Scenario("blank header", get("/api/v1/categories")
                        .header("X-Company-Id", ""), 400, "BAD_REQUEST"),
                new Scenario("whitespace header", get("/api/v1/products")
                        .header("X-Company-Id", "   "), 400, "BAD_REQUEST"),
                new Scenario("invalid header UUID", get("/api/v1/customers")
                        .header("X-Company-Id", "not-a-uuid"), 400, "BAD_REQUEST"),
                new Scenario("invalid path UUID", get("/api/v1/products/not-a-uuid")
                        .header("X-Company-Id", companyId.toString()), 400, "BAD_REQUEST"),
                new Scenario("malformed JSON", post("/api/v1/products")
                        .header("X-Company-Id", companyId.toString())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"sku\": "), 400, "BAD_REQUEST"),
                new Scenario("unknown product property", post("/api/v1/products")
                        .header("X-Company-Id", companyId.toString())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "sku": "SKU-UNKNOWN",
                                    "name": "Unknown property product",
                                    "price": 10.00,
                                    "extra": true
                                }
                                """), 400, "BAD_REQUEST"),
                new Scenario("unknown order line property", post("/api/v1/orders")
                        .header("X-Company-Id", companyId.toString())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "customerId": "%s",
                                    "lines": [
                                        {
                                            "productId": "%s",
                                            "quantity": 1,
                                            "extra": true
                                        }
                                    ]
                                }
                                """.formatted(UUID.randomUUID(), productId)), 400, "BAD_REQUEST"),
                new Scenario("missing required field", post("/api/v1/customers")
                        .header("X-Company-Id", companyId.toString())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\": \"customer@example.com\"}"), 400, "VALIDATION_ERROR"),
                new Scenario("invalid customer email", post("/api/v1/customers")
                        .header("X-Company-Id", companyId.toString())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\": \"Jane Doe\", \"email\": \"invalid-email\"}"),
                        400, "VALIDATION_ERROR"),
                new Scenario("invalid inbound quantity", post("/api/v1/inventory/products/"
                        + productId + "/movements/inbound")
                        .header("X-Company-Id", companyId.toString())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"quantity\": 0}"), 400, "VALIDATION_ERROR"),
                new Scenario("zero adjustment quantity", post("/api/v1/inventory/products/"
                        + productId + "/movements/adjustment")
                        .header("X-Company-Id", companyId.toString())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"quantityChange\": 0}"), 400, "VALIDATION_ERROR"),
                new Scenario("invalid price scale", post("/api/v1/products")
                        .header("X-Company-Id", companyId.toString())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "sku": "SKU-PRICE",
                                    "name": "Invalid price product",
                                    "price": 10.999
                                }
                                """), 400, "VALIDATION_ERROR")
        );

        for (Scenario scenario : scenarios) {
            assertSafeErrorResponse(scenario);
        }
    }

    private void assertSafeErrorResponse(Scenario scenario) throws Exception {
        MvcResult result = mockMvc.perform(scenario.request())
                .andExpect(status().is(scenario.expectedStatus()))
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.status").value(scenario.expectedStatus()))
                .andExpect(jsonPath("$.code").value(scenario.expectedCode()))
                .andExpect(jsonPath("$.message").isNotEmpty())
                .andReturn();

        String body = result.getResponse().getContentAsString();
        Map<String, Object> payload = JsonPath.read(body, "$");
        assertEquals(
                Set.of("status", "code", "message"),
                payload.keySet(),
                "Unexpected ErrorResponse fields for scenario: " + scenario.name()
        );

        String normalizedBody = body.toLowerCase();
        for (String forbiddenDetail : FORBIDDEN_ERROR_DETAILS) {
            assertFalse(
                    normalizedBody.contains(forbiddenDetail),
                    "Error response for '" + scenario.name()
                            + "' exposed internal detail '" + forbiddenDetail + "': " + body
            );
        }
    }

    private UUID createCustomer(UUID companyId) throws Exception {
        String response = mockMvc.perform(post("/api/v1/customers")
                        .header("X-Company-Id", companyId.toString())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "name": "Jane Doe",
                                    "email": "customer-%s@example.com"
                                }
                                """.formatted(UUID.randomUUID())))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();

        return UUID.fromString(JsonPath.read(response, "$.id"));
    }

    private UUID createProduct(UUID companyId, String price) throws Exception {
        String response = mockMvc.perform(post("/api/v1/products")
                        .header("X-Company-Id", companyId.toString())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "sku": "SKU-%s",
                                    "name": "Security test product",
                                    "price": %s
                                }
                                """.formatted(UUID.randomUUID(), price)))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();

        return UUID.fromString(JsonPath.read(response, "$.id"));
    }

    private void registerInbound(UUID companyId, UUID productId, int quantity) throws Exception {
        mockMvc.perform(post("/api/v1/inventory/products/" + productId + "/movements/inbound")
                        .header("X-Company-Id", companyId.toString())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "quantity": %d,
                                    "reason": "Initial stock"
                                }
                                """.formatted(quantity)))
                .andExpect(status().isCreated());
    }

    private record Scenario(
            String name,
            RequestBuilder request,
            int expectedStatus,
            String expectedCode
    ) {
    }
}
