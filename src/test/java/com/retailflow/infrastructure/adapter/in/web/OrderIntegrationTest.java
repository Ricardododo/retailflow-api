package com.retailflow.infrastructure.adapter.in.web;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class OrderIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private final List<UUID> createdCompanyIds = new ArrayList<>();

    @AfterEach
    void cleanUpCreatedData() {
        for (UUID companyId : createdCompanyIds) {
            jdbcTemplate.update("DELETE FROM order_lines WHERE company_id = ?", companyId);
            jdbcTemplate.update("DELETE FROM orders WHERE company_id = ?", companyId);
            jdbcTemplate.update("DELETE FROM stock_movements WHERE company_id = ?", companyId);
            jdbcTemplate.update("DELETE FROM inventories WHERE company_id = ?", companyId);
            jdbcTemplate.update("DELETE FROM products WHERE company_id = ?", companyId);
            jdbcTemplate.update("DELETE FROM customers WHERE company_id = ?", companyId);

            assertEquals(0, countRows("order_lines", companyId));
            assertEquals(0, countRows("orders", companyId));
            assertEquals(0, countRows("stock_movements", companyId));
            assertEquals(0, countRows("inventories", companyId));
            assertEquals(0, countRows("products", companyId));
            assertEquals(0, countRows("customers", companyId));
        }
        createdCompanyIds.clear();
    }

    @Test
    void shouldHaveAppliedFlywayOrderMigrations() {
        List<Map<String, Object>> appliedMigrations = jdbcTemplate.queryForList(
                """
                        SELECT version, success
                        FROM flyway_schema_history
                        WHERE version IS NOT NULL
                        ORDER BY installed_rank
                        """
        );

        assertTrue(appliedMigrations.stream().allMatch(row ->
                Boolean.TRUE.equals(row.get("success"))
        ));
        Set<String> appliedVersions = appliedMigrations.stream()
                .map(row -> String.valueOf(row.get("version")))
                .collect(java.util.stream.Collectors.toSet());
        assertTrue(appliedVersions.containsAll(Set.of("1", "2", "3", "4", "5", "6")));

        assertEquals(1, jdbcTemplate.queryForObject(
                """
                        SELECT COUNT(*)
                        FROM flyway_schema_history
                        WHERE version = '6' AND success = true
                        """,
                Integer.class
        ));
        assertEquals(2, jdbcTemplate.queryForObject(
                """
                        SELECT COUNT(*)
                        FROM information_schema.tables
                        WHERE table_schema = 'public'
                          AND table_name IN ('orders', 'order_lines')
                        """,
                Integer.class
        ));
    }

    @Test
    void shouldRegisterPersistAndRetrieveOrderWithLinesAmountsAndStockDeductionFromPostgres()
            throws Exception {
        UUID companyId = newCompany();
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

        UUID orderId = extractId(response);
        assertEquals(companyId.toString(), JsonPath.read(response, "$.companyId"));
        assertEquals(customerId.toString(), JsonPath.read(response, "$.customerId"));
        assertEquals(
                List.of(firstProductId.toString(), secondProductId.toString()),
                JsonPath.read(response, "$.lines[*].productId")
        );
        assertEquals(List.of(3, 2), JsonPath.read(response, "$.lines[*].quantity"));
        assertDecimal(response, "$.lines[0].unitPrice", "19.99");
        assertDecimal(response, "$.lines[0].lineAmount", "59.97");
        assertDecimal(response, "$.lines[1].unitPrice", "5.50");
        assertDecimal(response, "$.lines[1].lineAmount", "11.00");
        assertDecimal(response, "$.totalAmount", "70.97");

        Map<String, Object> storedOrder = jdbcTemplate.queryForMap(
                """
                        SELECT company_id, customer_id, total_amount
                        FROM orders
                        WHERE id = ?
                        """,
                orderId
        );
        assertEquals(companyId, storedOrder.get("company_id"));
        assertEquals(customerId, storedOrder.get("customer_id"));
        assertBigDecimalEquals("70.97", (BigDecimal) storedOrder.get("total_amount"));
        assertEquals(1, countRows("orders", companyId));

        List<Map<String, Object>> storedLines = jdbcTemplate.queryForList(
                """
                        SELECT order_id, company_id, product_id, line_index, quantity,
                               unit_price, line_amount
                        FROM order_lines
                        WHERE order_id = ?
                        ORDER BY line_index
                        """,
                orderId
        );
        assertEquals(2, storedLines.size());
        assertStoredOrderLine(
                storedLines.get(0),
                orderId,
                companyId,
                firstProductId,
                0,
                3,
                "19.99",
                "59.97"
        );
        assertStoredOrderLine(
                storedLines.get(1),
                orderId,
                companyId,
                secondProductId,
                1,
                2,
                "5.50",
                "11.00"
        );
        assertEquals(2, countRows("order_lines", companyId));

        String retrievedResponse = mockMvc.perform(get("/api/v1/orders/" + orderId)
                        .header("X-Company-Id", companyId.toString()))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.id").value(orderId.toString()))
                .andExpect(jsonPath("$.companyId").value(companyId.toString()))
                .andExpect(jsonPath("$.customerId").value(customerId.toString()))
                .andExpect(jsonPath("$.lines.length()").value(2))
                .andExpect(jsonPath("$.lines[0].productId").value(firstProductId.toString()))
                .andExpect(jsonPath("$.lines[0].quantity").value(3))
                .andExpect(jsonPath("$.lines[1].productId").value(secondProductId.toString()))
                .andExpect(jsonPath("$.lines[1].quantity").value(2))
                .andReturn()
                .getResponse()
                .getContentAsString();

        assertDecimal(retrievedResponse, "$.lines[0].unitPrice", "19.99");
        assertDecimal(retrievedResponse, "$.lines[0].lineAmount", "59.97");
        assertDecimal(retrievedResponse, "$.lines[1].unitPrice", "5.50");
        assertDecimal(retrievedResponse, "$.lines[1].lineAmount", "11.00");
        assertDecimal(retrievedResponse, "$.totalAmount", "70.97");

        assertEquals(7, storedInventoryQuantity(companyId, firstProductId));
        assertEquals(8, storedInventoryQuantity(companyId, secondProductId));
        assertApiInventoryQuantity(companyId, firstProductId, 7);
        assertApiInventoryQuantity(companyId, secondProductId, 8);

        Map<String, Object> firstOutbound = jdbcTemplate.queryForMap(
                """
                        SELECT company_id, product_id, type, quantity_change,
                               resulting_stock, reason
                        FROM stock_movements
                        WHERE company_id = ? AND product_id = ? AND type = 'OUTBOUND'
                        """,
                companyId,
                firstProductId
        );
        assertEquals(companyId, firstOutbound.get("company_id"));
        assertEquals(firstProductId, firstOutbound.get("product_id"));
        assertEquals(-3, ((Number) firstOutbound.get("quantity_change")).intValue());
        assertEquals(7, ((Number) firstOutbound.get("resulting_stock")).intValue());
        assertEquals("Order " + orderId, firstOutbound.get("reason"));

        Map<String, Object> secondOutbound = jdbcTemplate.queryForMap(
                """
                        SELECT company_id, product_id, type, quantity_change,
                               resulting_stock, reason
                        FROM stock_movements
                        WHERE company_id = ? AND product_id = ? AND type = 'OUTBOUND'
                        """,
                companyId,
                secondProductId
        );
        assertEquals(companyId, secondOutbound.get("company_id"));
        assertEquals(secondProductId, secondOutbound.get("product_id"));
        assertEquals(-2, ((Number) secondOutbound.get("quantity_change")).intValue());
        assertEquals(8, ((Number) secondOutbound.get("resulting_stock")).intValue());
        assertEquals("Order " + orderId, secondOutbound.get("reason"));

        assertEquals(2, storedMovementCount(companyId, firstProductId));
        assertEquals(2, storedMovementCount(companyId, secondProductId));
    }

    @Test
    void shouldListOrdersForCompanyWithTheirLinesAndAmountsFromPostgres() throws Exception {
        UUID companyA = newCompany();
        UUID companyB = newCompany();
        UUID customerA = createCustomer(companyA);
        UUID customerB = createCustomer(companyB);
        UUID firstProductA = createProduct(companyA, "4.25");
        UUID secondProductA = createProduct(companyA, "8.50");
        UUID productB = createProduct(companyB, "99.00");
        registerInbound(companyA, firstProductA, 10);
        registerInbound(companyA, secondProductA, 10);
        registerInbound(companyB, productB, 10);

        UUID firstOrderA = createOrder(
                companyA,
                customerA,
                List.of(
                        line(firstProductA, 1),
                        line(secondProductA, 2)
                )
        );
        UUID secondOrderA = createOrder(
                companyA,
                customerA,
                List.of(line(firstProductA, 3))
        );
        UUID orderB = createOrder(
                companyB,
                customerB,
                List.of(line(productB, 1))
        );

        String responseA = mockMvc.perform(get("/api/v1/orders")
                        .header("X-Company-Id", companyA.toString()))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.length()").value(2))
                .andReturn()
                .getResponse()
                .getContentAsString();

        List<Map<String, Object>> ordersA = JsonPath.read(responseA, "$");
        assertEquals(2, ordersA.size());
        assertEquals(
                Set.of(firstOrderA.toString(), secondOrderA.toString()),
                ordersA.stream()
                        .map(order -> order.get("id").toString())
                        .collect(java.util.stream.Collectors.toSet())
        );
        assertTrue(ordersA.stream().allMatch(order ->
                companyA.toString().equals(order.get("companyId"))
        ));

        Map<String, Object> firstApiOrderA = ordersA.stream()
                .filter(order -> firstOrderA.toString().equals(order.get("id")))
                .findFirst()
                .orElseThrow();
        assertEquals(customerA.toString(), firstApiOrderA.get("customerId"));
        assertBigDecimalEquals("21.25", decimalFromJson(firstApiOrderA.get("totalAmount")));
        List<Map<String, Object>> firstOrderLines = (List<Map<String, Object>>) firstApiOrderA.get("lines");
        assertEquals(2, firstOrderLines.size());
        assertApiOrderLine(
                firstOrderLines.get(0),
                firstProductA,
                1,
                "4.25",
                "4.25"
        );
        assertApiOrderLine(
                firstOrderLines.get(1),
                secondProductA,
                2,
                "8.50",
                "17.00"
        );

        Map<String, Object> secondApiOrderA = ordersA.stream()
                .filter(order -> secondOrderA.toString().equals(order.get("id")))
                .findFirst()
                .orElseThrow();
        assertEquals(customerA.toString(), secondApiOrderA.get("customerId"));
        assertBigDecimalEquals("12.75", decimalFromJson(secondApiOrderA.get("totalAmount")));
        List<Map<String, Object>> secondOrderLines =
                (List<Map<String, Object>>) secondApiOrderA.get("lines");
        assertEquals(1, secondOrderLines.size());
        assertApiOrderLine(
                secondOrderLines.get(0),
                firstProductA,
                3,
                "4.25",
                "12.75"
        );

        mockMvc.perform(get("/api/v1/orders")
                        .header("X-Company-Id", companyB.toString()))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value(orderB.toString()))
                .andExpect(jsonPath("$[0].companyId").value(companyB.toString()))
                .andExpect(jsonPath("$[0].customerId").value(customerB.toString()))
                .andExpect(jsonPath("$[0].lines.length()").value(1))
                .andExpect(jsonPath("$[0].totalAmount").value(99.0));

        UUID emptyCompany = newCompany();
        mockMvc.perform(get("/api/v1/orders")
                        .header("X-Company-Id", emptyCompany.toString()))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.length()").value(0));

        assertEquals(2, countRows("orders", companyA));
        assertEquals(3, countRows("order_lines", companyA));
        assertEquals(1, countRows("orders", companyB));
        assertEquals(1, countRows("order_lines", companyB));
    }

    @Test
    void shouldNotRegisterOrderOrLeavePartialDeductionsWhenAnyLineHasInsufficientStock()
            throws Exception {
        UUID companyId = newCompany();
        UUID customerId = createCustomer(companyId);
        UUID firstProductId = createProduct(companyId, "10.00");
        UUID secondProductId = createProduct(companyId, "15.00");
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
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.code").value("INSUFFICIENT_STOCK"));

        assertEquals(0, countRows("orders", companyId));
        assertEquals(0, countRows("order_lines", companyId));
        assertEquals(10, storedInventoryQuantity(companyId, firstProductId));
        assertEquals(2, storedInventoryQuantity(companyId, secondProductId));
        assertEquals(1, storedMovementCount(companyId, firstProductId));
        assertEquals(1, storedMovementCount(companyId, secondProductId));
        assertApiInventoryQuantity(companyId, firstProductId, 10);
        assertApiInventoryQuantity(companyId, secondProductId, 2);

        mockMvc.perform(get("/api/v1/orders")
                        .header("X-Company-Id", companyId.toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void shouldRollBackStockDeductionsWhenOrderPersistenceFailsAfterDeduction()
            throws Exception {
        UUID companyId = newCompany();
        UUID customerId = createCustomer(companyId);
        UUID productId = createProduct(companyId, "99999999999999999.99");
        registerInbound(companyId, productId, 2);

        mockMvc.perform(post("/api/v1/orders")
                        .header("X-Company-Id", companyId.toString())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(orderBody(customerId, List.of(line(productId, 2)))))
                .andExpect(status().isInternalServerError())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.status").value(500))
                .andExpect(jsonPath("$.code").value("INTERNAL_SERVER_ERROR"))
                .andExpect(jsonPath("$.message").isNotEmpty());

        assertEquals(0, countRows("orders", companyId));
        assertEquals(0, countRows("order_lines", companyId));
        assertEquals(2, storedInventoryQuantity(companyId, productId));
        assertEquals(1, storedMovementCount(companyId, productId));
        assertEquals(0, jdbcTemplate.queryForObject(
                """
                        SELECT COUNT(*)
                        FROM stock_movements
                        WHERE company_id = ? AND product_id = ? AND type = 'OUTBOUND'
                        """,
                Integer.class,
                companyId,
                productId
        ));
        assertApiInventoryQuantity(companyId, productId, 2);

        mockMvc.perform(get("/api/v1/orders")
                        .header("X-Company-Id", companyId.toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void shouldIsolateOrdersAndRelatedResourcesBetweenCompanies() throws Exception {
        UUID companyA = newCompany();
        UUID companyB = newCompany();
        UUID customerA = createCustomer(companyA);
        UUID customerB = createCustomer(companyB);
        UUID productA = createProduct(companyA, "10.00");
        UUID productB = createProduct(companyB, "20.00");
        registerInbound(companyA, productA, 10);
        registerInbound(companyB, productB, 10);

        UUID orderA = createOrder(companyA, customerA, List.of(line(productA, 2)));
        UUID orderB = createOrder(companyB, customerB, List.of(line(productB, 1)));

        mockMvc.perform(get("/api/v1/orders/" + orderA)
                        .header("X-Company-Id", companyB.toString()))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.code").value("ORDER_NOT_FOUND"))
                .andExpect(jsonPath("$.message").value("Order not found"));

        mockMvc.perform(get("/api/v1/orders")
                        .header("X-Company-Id", companyA.toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value(orderA.toString()))
                .andExpect(jsonPath("$[0].companyId").value(companyA.toString()));

        mockMvc.perform(get("/api/v1/orders")
                        .header("X-Company-Id", companyB.toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value(orderB.toString()))
                .andExpect(jsonPath("$[0].companyId").value(companyB.toString()));

        mockMvc.perform(post("/api/v1/orders")
                        .header("X-Company-Id", companyA.toString())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(orderBody(customerB, List.of(line(productA, 1)))))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.code").value("CUSTOMER_NOT_FOUND"));

        mockMvc.perform(post("/api/v1/orders")
                        .header("X-Company-Id", companyA.toString())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(orderBody(customerA, List.of(line(productB, 1)))))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.code").value("PRODUCT_NOT_FOUND"));

        assertEquals(1, countRows("orders", companyA));
        assertEquals(1, countRows("order_lines", companyA));
        assertEquals(1, countRows("orders", companyB));
        assertEquals(1, countRows("order_lines", companyB));
        assertEquals(8, storedInventoryQuantity(companyA, productA));
        assertEquals(9, storedInventoryQuantity(companyB, productB));
        assertEquals(2, storedMovementCount(companyA, productA));
        assertEquals(2, storedMovementCount(companyB, productB));

        assertEquals(companyA, jdbcTemplate.queryForObject(
                "SELECT company_id FROM orders WHERE id = ?",
                UUID.class,
                orderA
        ));
        assertEquals(companyB, jdbcTemplate.queryForObject(
                "SELECT company_id FROM orders WHERE id = ?",
                UUID.class,
                orderB
        ));
    }

    @Test
    void shouldReturnHttpErrorsAndKeepDataIntegrityForInvalidRequestsAndBusinessErrors()
            throws Exception {
        UUID companyId = newCompany();
        UUID customerId = createCustomer(companyId);
        UUID productId = createProduct(companyId, "10.00");
        UUID productWithoutInventory = createProduct(companyId, "12.00");
        registerInbound(companyId, productId, 5);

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

        mockMvc.perform(post("/api/v1/orders")
                        .header("X-Company-Id", companyId.toString())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{invalid-json"))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.code").value("BAD_REQUEST"))
                .andExpect(jsonPath("$.message").isNotEmpty());

        mockMvc.perform(post("/api/v1/orders")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(orderBody(customerId, List.of(line(productId, 1)))))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.code").value("BAD_REQUEST"));

        mockMvc.perform(get("/api/v1/orders"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.code").value("BAD_REQUEST"));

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

        mockMvc.perform(post("/api/v1/orders")
                        .header("X-Company-Id", companyId.toString())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(orderBody(UUID.randomUUID(), List.of(line(productId, 1)))))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.code").value("CUSTOMER_NOT_FOUND"))
                .andExpect(jsonPath("$.message").isNotEmpty());

        mockMvc.perform(post("/api/v1/orders")
                        .header("X-Company-Id", companyId.toString())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(orderBody(customerId, List.of(line(UUID.randomUUID(), 1)))))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.code").value("PRODUCT_NOT_FOUND"))
                .andExpect(jsonPath("$.message").isNotEmpty());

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
                .andExpect(jsonPath("$.code").value("INVENTORY_NOT_FOUND"))
                .andExpect(jsonPath("$.message").isNotEmpty());

        mockMvc.perform(get("/api/v1/orders/" + UUID.randomUUID())
                        .header("X-Company-Id", companyId.toString()))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.code").value("ORDER_NOT_FOUND"))
                .andExpect(jsonPath("$.message").value("Order not found"));

        assertEquals(0, countRows("orders", companyId));
        assertEquals(0, countRows("order_lines", companyId));
        assertEquals(5, storedInventoryQuantity(companyId, productId));
        assertEquals(1, storedMovementCount(companyId, productId));
        assertEquals(0, jdbcTemplate.queryForObject(
                """
                        SELECT COUNT(*)
                        FROM inventories
                        WHERE company_id = ? AND product_id = ?
                        """,
                Integer.class,
                companyId,
                productWithoutInventory
        ));
        assertEquals(0, storedMovementCount(companyId, productWithoutInventory));
    }

    private UUID newCompany() {
        UUID companyId = UUID.randomUUID();
        createdCompanyIds.add(companyId);
        return companyId;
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

        return extractId(response);
    }

    private UUID createProduct(UUID companyId, String price) throws Exception {
        String response = mockMvc.perform(post("/api/v1/products")
                        .header("X-Company-Id", companyId.toString())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "sku": "SKU-%s",
                                    "name": "Order integration product",
                                    "description": "Product for order integration tests",
                                    "price": %s
                                }
                                """.formatted(UUID.randomUUID(), price)))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();

        return extractId(response);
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

    private UUID createOrder(UUID companyId, UUID customerId, List<String> lines)
            throws Exception {
        return extractId(registerOrder(companyId, customerId, lines));
    }

    private String registerOrder(UUID companyId, UUID customerId, List<String> lines)
            throws Exception {
        return mockMvc.perform(post("/api/v1/orders")
                        .header("X-Company-Id", companyId.toString())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(orderBody(customerId, lines)))
                .andExpect(status().isCreated())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.id").exists())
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

    private void assertStoredOrderLine(
            Map<String, Object> storedLine,
            UUID orderId,
            UUID companyId,
            UUID productId,
            int lineIndex,
            int quantity,
            String unitPrice,
            String lineAmount
    ) {
        assertNotNull(storedLine);
        assertEquals(orderId, storedLine.get("order_id"));
        assertEquals(companyId, storedLine.get("company_id"));
        assertEquals(productId, storedLine.get("product_id"));
        assertEquals(lineIndex, ((Number) storedLine.get("line_index")).intValue());
        assertEquals(quantity, ((Number) storedLine.get("quantity")).intValue());
        assertBigDecimalEquals(unitPrice, (BigDecimal) storedLine.get("unit_price"));
        assertBigDecimalEquals(lineAmount, (BigDecimal) storedLine.get("line_amount"));
    }

    private void assertApiOrderLine(
            Map<String, Object> line,
            UUID productId,
            int quantity,
            String unitPrice,
            String lineAmount
    ) {
        assertNotNull(line);
        assertEquals(productId.toString(), line.get("productId"));
        assertEquals(quantity, ((Number) line.get("quantity")).intValue());
        assertBigDecimalEquals(unitPrice, decimalFromJson(line.get("unitPrice")));
        assertBigDecimalEquals(lineAmount, decimalFromJson(line.get("lineAmount")));
    }

    private void assertApiInventoryQuantity(
            UUID companyId,
            UUID productId,
            int expectedQuantity
    ) throws Exception {
        mockMvc.perform(get("/api/v1/inventory/products/" + productId)
                        .header("X-Company-Id", companyId.toString()))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.companyId").value(companyId.toString()))
                .andExpect(jsonPath("$.productId").value(productId.toString()))
                .andExpect(jsonPath("$.quantity").value(expectedQuantity));
    }

    private UUID extractId(String responseBody) {
        return UUID.fromString(JsonPath.read(responseBody, "$.id"));
    }

    private void assertDecimal(String response, String path, String expected) {
        Object value = JsonPath.read(response, path);
        assertNotNull(value);
        assertBigDecimalEquals(expected, new BigDecimal(value.toString()));
    }

    private BigDecimal decimalFromJson(Object value) {
        assertNotNull(value);
        return new BigDecimal(value.toString());
    }

    private void assertBigDecimalEquals(String expected, BigDecimal actual) {
        assertNotNull(actual);
        assertEquals(
                0,
                actual.compareTo(new BigDecimal(expected)),
                "Expected " + expected + " but was " + actual
        );
    }

    private int storedInventoryQuantity(UUID companyId, UUID productId) {
        return jdbcTemplate.queryForObject(
                """
                        SELECT quantity
                        FROM inventories
                        WHERE company_id = ? AND product_id = ?
                        """,
                Integer.class,
                companyId,
                productId
        );
    }

    private int storedMovementCount(UUID companyId, UUID productId) {
        return jdbcTemplate.queryForObject(
                """
                        SELECT COUNT(*)
                        FROM stock_movements
                        WHERE company_id = ? AND product_id = ?
                        """,
                Integer.class,
                companyId,
                productId
        );
    }

    private int countRows(String tableName, UUID companyId) {
        return jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM " + tableName + " WHERE company_id = ?",
                Integer.class,
                companyId
        );
    }
}
