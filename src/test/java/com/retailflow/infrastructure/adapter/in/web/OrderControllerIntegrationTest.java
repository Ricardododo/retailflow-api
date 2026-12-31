package com.retailflow.infrastructure.adapter.in.web;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
public class OrderControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void shouldRegisterOrderWithLinesCalculatedAmountsAndStockDeduction() throws Exception {
        UUID companyId = UUID.randomUUID();
        UUID customerId = createCustomer(companyId);
        UUID firstProductId = createProduct(companyId, "19.99");
        UUID secondProductId = createProduct(companyId, "5.50");
        registerInbound(companyId, firstProductId, 10);
        registerInbound(companyId, secondProductId, 10);

        String response = registerOrder(
                companyId,
                customerId,
                List.of(
                        line(firstProductId, 3),
                        line(secondProductId, 2)
                )
        );

        UUID orderId = UUID.fromString(JsonPath.read(response, "$.id"));
        assertNotNull(orderId);
        assertEquals(companyId.toString(), JsonPath.read(response, "$.companyId"));
        assertEquals(customerId.toString(), JsonPath.read(response, "$.customerId"));
        assertEquals(List.of(firstProductId.toString(), secondProductId.toString()),
                JsonPath.read(response, "$.lines[*].productId"));
        assertEquals(List.of(3, 2), JsonPath.read(response, "$.lines[*].quantity"));
        assertDecimal(response, "$.lines[0].unitPrice", "19.99");
        assertDecimal(response, "$.lines[0].lineAmount", "59.97");
        assertDecimal(response, "$.lines[1].unitPrice", "5.50");
        assertDecimal(response, "$.lines[1].lineAmount", "11.00");
        assertDecimal(response, "$.totalAmount", "70.97");

        mockMvc.perform(get("/api/v1/inventory/products/" + firstProductId)
                        .header("X-Company-Id", companyId.toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.quantity").value(7));

        mockMvc.perform(get("/api/v1/inventory/products/" + secondProductId)
                        .header("X-Company-Id", companyId.toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.quantity").value(8));

        mockMvc.perform(get("/api/v1/orders/" + orderId)
                        .header("X-Company-Id", companyId.toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(orderId.toString()));
    }

    @Test
    void shouldGetOrderByIdWithLinesAndAmounts() throws Exception {
        UUID companyId = UUID.randomUUID();
        UUID customerId = createCustomer(companyId);
        UUID productId = createProduct(companyId, "10.00");
        registerInbound(companyId, productId, 5);
        UUID orderId = createOrder(companyId, customerId, List.of(line(productId, 2)));

        mockMvc.perform(get("/api/v1/orders/" + orderId)
                        .header("X-Company-Id", companyId.toString()))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.id").value(orderId.toString()))
                .andExpect(jsonPath("$.companyId").value(companyId.toString()))
                .andExpect(jsonPath("$.customerId").value(customerId.toString()))
                .andExpect(jsonPath("$.lines.length()").value(1))
                .andExpect(jsonPath("$.lines[0].productId").value(productId.toString()))
                .andExpect(jsonPath("$.lines[0].quantity").value(2))
                .andExpect(jsonPath("$.lines[0].unitPrice").value(10.0))
                .andExpect(jsonPath("$.lines[0].lineAmount").value(20.0))
                .andExpect(jsonPath("$.totalAmount").value(20.0));
    }

    @Test
    void shouldListOrdersForCompany() throws Exception {
        UUID companyA = UUID.randomUUID();
        UUID companyB = UUID.randomUUID();
        UUID customerA = createCustomer(companyA);
        UUID customerB = createCustomer(companyB);
        UUID productA = createProduct(companyA, "4.25");
        UUID productB = createProduct(companyB, "8.50");
        registerInbound(companyA, productA, 10);
        registerInbound(companyB, productB, 10);

        UUID firstOrderA = createOrder(companyA, customerA, List.of(line(productA, 1)));
        UUID secondOrderA = createOrder(companyA, customerA, List.of(line(productA, 2)));
        UUID orderB = createOrder(companyB, customerB, List.of(line(productB, 1)));

        String responseA = mockMvc.perform(get("/api/v1/orders")
                        .header("X-Company-Id", companyA.toString()))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andReturn()
                .getResponse()
                .getContentAsString();

        List<String> idsA = JsonPath.read(responseA, "$[*].id");
        assertEquals(Set.of(firstOrderA.toString(), secondOrderA.toString()), Set.copyOf(idsA));
        assertEquals(Set.of(companyA.toString()), Set.copyOf(
                JsonPath.<List<String>>read(responseA, "$[*].companyId")
        ));

        String responseB = mockMvc.perform(get("/api/v1/orders")
                        .header("X-Company-Id", companyB.toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value(orderB.toString()))
                .andExpect(jsonPath("$[0].companyId").value(companyB.toString()))
                .andReturn()
                .getResponse()
                .getContentAsString();

        List<String> idsB = JsonPath.read(responseB, "$[*].id");
        assertEquals(List.of(orderB.toString()), idsB);
    }

    @Test
    void shouldReturnNotFoundWhenOrderDoesNotExist() throws Exception {
        UUID companyId = UUID.randomUUID();
        UUID orderId = UUID.randomUUID();

        mockMvc.perform(get("/api/v1/orders/" + orderId)
                        .header("X-Company-Id", companyId.toString()))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.code").value("ORDER_NOT_FOUND"))
                .andExpect(jsonPath("$.message").value("Order not found"));
    }

    @Test
    void shouldReturnBadRequestWhenOrderDataIsInvalid() throws Exception {
        UUID companyId = UUID.randomUUID();
        UUID customerId = UUID.randomUUID();
        UUID productId = UUID.randomUUID();
        List<String> invalidRequests = List.of(
                """
                        {
                            "lines": [
                                {
                                    "productId": "%s",
                                    "quantity": 1
                                }
                            ]
                        }
                        """.formatted(productId),
                """
                        {
                            "customerId": "%s"
                        }
                        """.formatted(customerId),
                """
                        {
                            "customerId": "%s",
                            "lines": []
                        }
                        """.formatted(customerId),
                """
                        {
                            "customerId": "%s",
                            "lines": [null]
                        }
                        """.formatted(customerId),
                """
                        {
                            "customerId": "%s",
                            "lines": [
                                {
                                    "quantity": 1
                                }
                            ]
                        }
                        """.formatted(customerId),
                """
                        {
                            "customerId": "%s",
                            "lines": [
                                {
                                    "productId": "%s"
                                }
                            ]
                        }
                        """.formatted(customerId, productId),
                """
                        {
                            "customerId": "%s",
                            "lines": [
                                {
                                    "productId": "%s",
                                    "quantity": 0
                                }
                            ]
                        }
                        """.formatted(customerId, productId),
                """
                        {
                            "customerId": "%s",
                            "lines": [
                                {
                                    "productId": "%s",
                                    "quantity": -1
                                }
                            ]
                        }
                        """.formatted(customerId, productId)
        );

        for (String invalidRequest : invalidRequests) {
            mockMvc.perform(post("/api/v1/orders")
                            .header("X-Company-Id", companyId.toString())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(invalidRequest))
                    .andExpect(status().isBadRequest())
                    .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                    .andExpect(jsonPath("$.status").value(400))
                    .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"))
                    .andExpect(jsonPath("$.message").isNotEmpty());
        }

        mockMvc.perform(get("/api/v1/orders")
                        .header("X-Company-Id", companyId.toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void shouldReturnBadRequestWhenRequestBodyIsMalformed() throws Exception {
        UUID companyId = UUID.randomUUID();

        mockMvc.perform(post("/api/v1/orders")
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
    void shouldReturnBadRequestWhenCompanyHeaderIsMissingOnEveryEndpoint() throws Exception {
        UUID orderId = UUID.randomUUID();
        UUID customerId = UUID.randomUUID();
        UUID productId = UUID.randomUUID();

        mockMvc.perform(post("/api/v1/orders")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "customerId": "%s",
                                    "lines": [
                                        {
                                            "productId": "%s",
                                            "quantity": 1
                                        }
                                    ]
                                }
                                """.formatted(customerId, productId)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.code").value("BAD_REQUEST"));

        mockMvc.perform(get("/api/v1/orders"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.code").value("BAD_REQUEST"));

        mockMvc.perform(get("/api/v1/orders/" + orderId))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.code").value("BAD_REQUEST"));
    }

    @Test
    void shouldReturnBadRequestWhenCompanyHeaderOrOrderIdIsInvalid() throws Exception {
        UUID companyId = UUID.randomUUID();

        mockMvc.perform(get("/api/v1/orders")
                        .header("X-Company-Id", "not-a-uuid"))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.code").value("BAD_REQUEST"));

        mockMvc.perform(get("/api/v1/orders/not-a-uuid")
                        .header("X-Company-Id", companyId.toString()))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.code").value("BAD_REQUEST"));
    }

    @Test
    void shouldReturnNotFoundWhenCustomerDoesNotExist() throws Exception {
        UUID companyId = UUID.randomUUID();
        UUID productId = createProduct(companyId, "10.00");
        registerInbound(companyId, productId, 5);

        mockMvc.perform(post("/api/v1/orders")
                        .header("X-Company-Id", companyId.toString())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(orderBody(UUID.randomUUID(), List.of(line(productId, 1)))))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.code").value("CUSTOMER_NOT_FOUND"))
                .andExpect(jsonPath("$.message").isNotEmpty());

        mockMvc.perform(get("/api/v1/orders")
                        .header("X-Company-Id", companyId.toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void shouldReturnNotFoundWhenProductOrInventoryDoesNotExist() throws Exception {
        UUID companyId = UUID.randomUUID();
        UUID customerId = createCustomer(companyId);
        UUID productWithoutInventory = createProduct(companyId, "10.00");

        mockMvc.perform(post("/api/v1/orders")
                        .header("X-Company-Id", companyId.toString())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(orderBody(customerId, List.of(line(UUID.randomUUID(), 1)))))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.code").value("PRODUCT_NOT_FOUND"));

        mockMvc.perform(post("/api/v1/orders")
                        .header("X-Company-Id", companyId.toString())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(orderBody(
                                customerId,
                                List.of(line(productWithoutInventory, 1))
                        )))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.code").value("INVENTORY_NOT_FOUND"));

        mockMvc.perform(get("/api/v1/orders")
                        .header("X-Company-Id", companyId.toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void shouldReturnConflictWhenInsufficientStockWithoutPartialDeductions() throws Exception {
        UUID companyId = UUID.randomUUID();
        UUID customerId = createCustomer(companyId);
        UUID firstProductId = createProduct(companyId, "10.00");
        UUID secondProductId = createProduct(companyId, "5.00");
        registerInbound(companyId, firstProductId, 10);
        registerInbound(companyId, secondProductId, 2);

        mockMvc.perform(post("/api/v1/orders")
                        .header("X-Company-Id", companyId.toString())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(orderBody(
                                customerId,
                                List.of(
                                        line(firstProductId, 5),
                                        line(secondProductId, 3)
                                )
                        )))
                .andExpect(status().isConflict())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.code").value("INSUFFICIENT_STOCK"))
                .andExpect(jsonPath("$.message").isNotEmpty());

        mockMvc.perform(post("/api/v1/orders")
                        .header("X-Company-Id", companyId.toString())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(orderBody(
                                customerId,
                                List.of(
                                        line(firstProductId, 6),
                                        line(firstProductId, 5)
                                )
                        )))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.code").value("INSUFFICIENT_STOCK"));

        mockMvc.perform(get("/api/v1/orders")
                        .header("X-Company-Id", companyId.toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));

        mockMvc.perform(get("/api/v1/inventory/products/" + firstProductId)
                        .header("X-Company-Id", companyId.toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.quantity").value(10));

        mockMvc.perform(get("/api/v1/inventory/products/" + secondProductId)
                        .header("X-Company-Id", companyId.toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.quantity").value(2));

        mockMvc.perform(get("/api/v1/inventory/products/" + firstProductId + "/movements")
                        .header("X-Company-Id", companyId.toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));

        mockMvc.perform(get("/api/v1/inventory/products/" + secondProductId + "/movements")
                        .header("X-Company-Id", companyId.toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));
    }

    @Test
    void shouldIsolateOrdersAndRelatedResourcesBetweenCompanies() throws Exception {
        UUID companyA = UUID.randomUUID();
        UUID companyB = UUID.randomUUID();
        UUID customerA = createCustomer(companyA);
        UUID customerB = createCustomer(companyB);
        UUID productA = createProduct(companyA, "10.00");
        UUID productB = createProduct(companyB, "10.00");
        registerInbound(companyA, productA, 10);
        registerInbound(companyB, productB, 10);

        UUID orderA = createOrder(companyA, customerA, List.of(line(productA, 1)));
        UUID orderB = createOrder(companyB, customerB, List.of(line(productB, 1)));

        mockMvc.perform(get("/api/v1/orders/" + orderA)
                        .header("X-Company-Id", companyB.toString()))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.code").value("ORDER_NOT_FOUND"));

        mockMvc.perform(get("/api/v1/orders")
                        .header("X-Company-Id", companyA.toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value(orderA.toString()));

        mockMvc.perform(get("/api/v1/orders")
                        .header("X-Company-Id", companyB.toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value(orderB.toString()));

        mockMvc.perform(post("/api/v1/orders")
                        .header("X-Company-Id", companyA.toString())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(orderBody(customerB, List.of(line(productA, 1)))))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.code").value("CUSTOMER_NOT_FOUND"));

        mockMvc.perform(post("/api/v1/orders")
                        .header("X-Company-Id", companyA.toString())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(orderBody(customerA, List.of(line(productB, 1)))))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.code").value("PRODUCT_NOT_FOUND"));

        mockMvc.perform(get("/api/v1/orders")
                        .header("X-Company-Id", companyA.toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value(orderA.toString()));
    }

    private UUID createCustomer(UUID companyId) throws Exception {
        String response = mockMvc.perform(post("/api/v1/customers")
                        .header("X-Company-Id", companyId.toString())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "name": "Jane Doe",
                                    "email": "customer-%s@example.com",
                                    "phone": "+34 600 123 456"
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
                                    "name": "Order test product",
                                    "description": "Product for order tests",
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

    private UUID createOrder(
            UUID companyId,
            UUID customerId,
            List<String> lines
    ) throws Exception {
        String response = registerOrder(companyId, customerId, lines);
        return UUID.fromString(JsonPath.read(response, "$.id"));
    }

    private String registerOrder(
            UUID companyId,
            UUID customerId,
            List<String> lines
    ) throws Exception {
        return mockMvc.perform(post("/api/v1/orders")
                        .header("X-Company-Id", companyId.toString())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(orderBody(customerId, lines)))
                .andExpect(status().isCreated())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.id").exists())
                .andExpect(jsonPath("$.companyId").value(companyId.toString()))
                .andExpect(jsonPath("$.customerId").value(customerId.toString()))
                .andReturn()
                .getResponse()
                .getContentAsString();
    }

    private String orderBody(UUID customerId, List<String> lines) {
        return """
                {
                    "customerId": "%s",
                    "lines": [
                        %s
                    ]
                }
                """.formatted(customerId, String.join(",", lines));
    }

    private String line(UUID productId, int quantity) {
        return """
                {
                    "productId": "%s",
                    "quantity": %d
                }
                """.formatted(productId, quantity);
    }

    private void assertDecimal(String response, String path, String expected) {
        Object value = JsonPath.read(response, path);
        assertNotNull(value);
        assertEquals(
                0,
                new BigDecimal(value.toString()).compareTo(new BigDecimal(expected)),
                path + " expected " + expected + " but was " + value
        );
    }
}
