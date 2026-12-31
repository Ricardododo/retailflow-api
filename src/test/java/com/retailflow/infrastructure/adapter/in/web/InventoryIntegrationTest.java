package com.retailflow.infrastructure.adapter.in.web;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class InventoryIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private final List<UUID> createdCompanyIds = new ArrayList<>();

    @AfterEach
    void cleanUpCreatedData() {
        for (UUID companyId : createdCompanyIds) {
            jdbcTemplate.update(
                    "DELETE FROM stock_movements WHERE company_id = ?",
                    companyId
            );
            jdbcTemplate.update(
                    "DELETE FROM inventories WHERE company_id = ?",
                    companyId
            );
            jdbcTemplate.update(
                    "DELETE FROM products WHERE company_id = ?",
                    companyId
            );

            assertEquals(0, countRows("stock_movements", companyId));
            assertEquals(0, countRows("inventories", companyId));
            assertEquals(0, countRows("products", companyId));
        }
        createdCompanyIds.clear();
    }

    @Test
    void shouldPersistCompleteInventoryLifecycleInPostgresAndKeepHistoryConsistent()
            throws Exception {
        UUID companyId = newCompany();
        UUID productId = createProduct(companyId);

        String inboundResponse = postMovement(
                companyId,
                productId,
                "inbound",
                """
                        {
                            "quantity": 10,
                            "reason": "Initial stock"
                        }
                        """
        );
        UUID inboundId = extractId(inboundResponse);
        assertMovementResponse(
                inboundResponse,
                companyId,
                productId,
                "INBOUND",
                10,
                10,
                "Initial stock"
        );
        assertApiInventoryQuantity(companyId, productId, 10);

        String outboundResponse = postMovement(
                companyId,
                productId,
                "outbound",
                """
                        {
                            "quantity": 4,
                            "reason": "Customer order"
                        }
                        """
        );
        UUID outboundId = extractId(outboundResponse);
        assertMovementResponse(
                outboundResponse,
                companyId,
                productId,
                "OUTBOUND",
                -4,
                6,
                "Customer order"
        );
        assertApiInventoryQuantity(companyId, productId, 6);

        String positiveAdjustmentResponse = postMovement(
                companyId,
                productId,
                "adjustment",
                """
                        {
                            "quantityChange": 3,
                            "reason": "Count surplus"
                        }
                        """
        );
        UUID positiveAdjustmentId = extractId(positiveAdjustmentResponse);
        assertMovementResponse(
                positiveAdjustmentResponse,
                companyId,
                productId,
                "ADJUSTMENT",
                3,
                9,
                "Count surplus"
        );
        assertApiInventoryQuantity(companyId, productId, 9);

        String negativeAdjustmentResponse = postMovement(
                companyId,
                productId,
                "adjustment",
                """
                        {
                            "quantityChange": -2,
                            "reason": "Damaged goods"
                        }
                        """
        );
        UUID negativeAdjustmentId = extractId(negativeAdjustmentResponse);
        assertMovementResponse(
                negativeAdjustmentResponse,
                companyId,
                productId,
                "ADJUSTMENT",
                -2,
                7,
                "Damaged goods"
        );
        assertApiInventoryQuantity(companyId, productId, 7);

        String movementsResponse = mockMvc.perform(get(
                                "/api/v1/inventory/products/" + productId + "/movements")
                        .header("X-Company-Id", companyId.toString()))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.length()").value(4))
                .andReturn()
                .getResponse()
                .getContentAsString();

        List<Map<String, Object>> apiMovements = JsonPath.read(movementsResponse, "$");
        assertEquals(4, apiMovements.size());

        Map<UUID, Map<String, Object>> apiMovementsById = new HashMap<>();
        for (Map<String, Object> movement : apiMovements) {
            apiMovementsById.put(UUID.fromString(movement.get("id").toString()), movement);
        }

        Set<UUID> expectedMovementIds = Set.of(
                inboundId,
                outboundId,
                positiveAdjustmentId,
                negativeAdjustmentId
        );
        assertEquals(expectedMovementIds, apiMovementsById.keySet());

        assertApiMovement(
                apiMovementsById.get(inboundId),
                companyId,
                productId,
                "INBOUND",
                10,
                10,
                "Initial stock"
        );
        assertApiMovement(
                apiMovementsById.get(outboundId),
                companyId,
                productId,
                "OUTBOUND",
                -4,
                6,
                "Customer order"
        );
        assertApiMovement(
                apiMovementsById.get(positiveAdjustmentId),
                companyId,
                productId,
                "ADJUSTMENT",
                3,
                9,
                "Count surplus"
        );
        assertApiMovement(
                apiMovementsById.get(negativeAdjustmentId),
                companyId,
                productId,
                "ADJUSTMENT",
                -2,
                7,
                "Damaged goods"
        );

        int historySum = apiMovements.stream()
                .mapToInt(movement -> ((Number) movement.get("quantityChange")).intValue())
                .sum();
        assertEquals(7, historySum);

        assertEquals(7, storedInventoryQuantity(companyId, productId));
        assertEquals(4, storedMovementCount(companyId, productId));
        assertEquals(7, jdbcTemplate.queryForObject(
                """
                        SELECT COALESCE(SUM(quantity_change), 0)
                        FROM stock_movements
                        WHERE company_id = ? AND product_id = ?
                        """,
                Integer.class,
                companyId,
                productId
        ));
        assertEquals(1, jdbcTemplate.queryForObject(
                """
                        SELECT COUNT(*)
                        FROM inventories inventory
                        JOIN products product
                          ON product.company_id = inventory.company_id
                         AND product.id = inventory.product_id
                        WHERE inventory.company_id = ?
                          AND inventory.product_id = ?
                        """,
                Integer.class,
                companyId,
                productId
        ));

        List<Map<String, Object>> storedMovements = jdbcTemplate.queryForList(
                """
                        SELECT id, company_id, product_id, type, quantity_change,
                               resulting_stock, occurred_at, reason
                        FROM stock_movements
                        WHERE company_id = ? AND product_id = ?
                        """,
                companyId,
                productId
        );
        assertEquals(4, storedMovements.size());

        Map<UUID, Map<String, Object>> storedMovementsById = new HashMap<>();
        for (Map<String, Object> movement : storedMovements) {
            storedMovementsById.put(UUID.fromString(movement.get("id").toString()), movement);
        }
        assertEquals(expectedMovementIds, storedMovementsById.keySet());

        assertStoredMovement(
                storedMovementsById.get(inboundId),
                companyId,
                productId,
                "INBOUND",
                10,
                10,
                "Initial stock"
        );
        assertStoredMovement(
                storedMovementsById.get(outboundId),
                companyId,
                productId,
                "OUTBOUND",
                -4,
                6,
                "Customer order"
        );
        assertStoredMovement(
                storedMovementsById.get(positiveAdjustmentId),
                companyId,
                productId,
                "ADJUSTMENT",
                3,
                9,
                "Count surplus"
        );
        assertStoredMovement(
                storedMovementsById.get(negativeAdjustmentId),
                companyId,
                productId,
                "ADJUSTMENT",
                -2,
                7,
                "Damaged goods"
        );
    }

    @Test
    void shouldApplyAdjustmentWhenNoInventoryExistsYet() throws Exception {
        UUID companyId = newCompany();
        UUID productId = createProduct(companyId);

        String response = postMovement(
                companyId,
                productId,
                "adjustment",
                """
                        {
                            "quantityChange": 5,
                            "reason": "Initial count"
                        }
                        """
        );

        assertMovementResponse(
                response,
                companyId,
                productId,
                "ADJUSTMENT",
                5,
                5,
                "Initial count"
        );
        assertApiInventoryQuantity(companyId, productId, 5);
        assertEquals(5, storedInventoryQuantity(companyId, productId));
        assertEquals(1, storedMovementCount(companyId, productId));
    }

    @Test
    void shouldRejectStockOperationsWithoutPersistingPartialChanges() throws Exception {
        UUID companyId = newCompany();
        UUID productId = createProduct(companyId);
        UUID productWithoutInventoryId = createProduct(companyId);

        postMovement(
                companyId,
                productId,
                "inbound",
                """
                        {
                            "quantity": 10,
                            "reason": "Initial stock"
                        }
                        """
        );

        mockMvc.perform(post(
                                "/api/v1/inventory/products/" + productId
                                        + "/movements/outbound")
                        .header("X-Company-Id", companyId.toString())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "quantity": 11,
                                    "reason": "Exceeds stock"
                                }
                                """))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.code").value("INSUFFICIENT_STOCK"));

        mockMvc.perform(post(
                                "/api/v1/inventory/products/" + productId
                                        + "/movements/adjustment")
                        .header("X-Company-Id", companyId.toString())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "quantityChange": -11,
                                    "reason": "Would be negative"
                                }
                                """))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.code").value("INSUFFICIENT_STOCK"));

        mockMvc.perform(post(
                                "/api/v1/inventory/products/" + productWithoutInventoryId
                                        + "/movements/outbound")
                        .header("X-Company-Id", companyId.toString())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "quantity": 1,
                                    "reason": "No inventory yet"
                                }
                                """))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.code").value("INVENTORY_NOT_FOUND"));

        mockMvc.perform(post(
                                "/api/v1/inventory/products/" + productWithoutInventoryId
                                        + "/movements/adjustment")
                        .header("X-Company-Id", companyId.toString())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "quantityChange": -1,
                                    "reason": "Would be negative"
                                }
                                """))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.code").value("INSUFFICIENT_STOCK"));

        assertEquals(10, storedInventoryQuantity(companyId, productId));
        assertEquals(1, storedMovementCount(companyId, productId));
        assertEquals(0, storedInventoryCount(companyId, productWithoutInventoryId));
        assertEquals(0, storedMovementCount(companyId, productWithoutInventoryId));
    }

    @Test
    void shouldIsolateInventoryAndMovementHistoryBetweenCompanies() throws Exception {
        UUID companyA = newCompany();
        UUID companyB = newCompany();
        UUID productA = createProduct(companyA);
        UUID productB = createProduct(companyB);

        postMovement(
                companyA,
                productA,
                "inbound",
                """
                        {
                            "quantity": 10,
                            "reason": "Company A stock"
                        }
                        """
        );
        postMovement(
                companyB,
                productB,
                "inbound",
                """
                        {
                            "quantity": 4,
                            "reason": "Company B stock"
                        }
                        """
        );

        expectProductNotFoundInInventory(
                get("/api/v1/inventory/products/" + productA),
                companyB
        );
        expectProductNotFoundInInventory(
                get("/api/v1/inventory/products/" + productA + "/movements"),
                companyB
        );
        expectProductNotFoundInInventory(
                post("/api/v1/inventory/products/" + productA + "/movements/inbound")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"quantity\": 5}"),
                companyB
        );
        expectProductNotFoundInInventory(
                post("/api/v1/inventory/products/" + productA + "/movements/outbound")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"quantity\": 5}"),
                companyB
        );
        expectProductNotFoundInInventory(
                post("/api/v1/inventory/products/" + productA + "/movements/adjustment")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"quantityChange\": 5}"),
                companyB
        );
        expectProductNotFoundInInventory(
                get("/api/v1/inventory/products/" + productB),
                companyA
        );
        expectProductNotFoundInInventory(
                get("/api/v1/inventory/products/" + productB + "/movements"),
                companyA
        );

        mockMvc.perform(get("/api/v1/inventory/products/" + productA)
                        .header("X-Company-Id", companyA.toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.quantity").value(10));
        mockMvc.perform(get("/api/v1/inventory/products/" + productA + "/movements")
                        .header("X-Company-Id", companyA.toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].reason").value("Company A stock"));

        mockMvc.perform(get("/api/v1/inventory/products/" + productB)
                        .header("X-Company-Id", companyB.toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.quantity").value(4));
        mockMvc.perform(get("/api/v1/inventory/products/" + productB + "/movements")
                        .header("X-Company-Id", companyB.toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].reason").value("Company B stock"));

        assertEquals(10, storedInventoryQuantity(companyA, productA));
        assertEquals(1, storedMovementCount(companyA, productA));
        assertEquals(4, storedInventoryQuantity(companyB, productB));
        assertEquals(1, storedMovementCount(companyB, productB));
        assertEquals(0, countInventoryRows(companyB, productA));
        assertEquals(0, countMovementRows(companyB, productA));
        assertEquals(0, countInventoryRows(companyA, productB));
        assertEquals(0, countMovementRows(companyA, productB));
    }

    @Test
    void shouldEnforcePostgresIntegrityConstraintsForInventoryAndMovements() throws Exception {
        UUID companyId = newCompany();
        UUID otherCompanyId = newCompany();
        UUID productId = createProduct(companyId);
        UUID inventoryId = UUID.randomUUID();

        assertThrows(DataIntegrityViolationException.class, () ->
                insertInventory(UUID.randomUUID(), companyId, productId, -1)
        );
        assertThrows(DataIntegrityViolationException.class, () ->
                insertInventory(UUID.randomUUID(), otherCompanyId, productId, 5)
        );

        insertInventory(inventoryId, companyId, productId, 10);
        assertThrows(DataIntegrityViolationException.class, () ->
                insertInventory(UUID.randomUUID(), companyId, productId, 5)
        );

        assertThrows(DataIntegrityViolationException.class, () ->
                insertMovement(
                        UUID.randomUUID(),
                        companyId,
                        productId,
                        "TRANSFER",
                        1,
                        10,
                        null
                )
        );
        assertThrows(DataIntegrityViolationException.class, () ->
                insertMovement(
                        UUID.randomUUID(),
                        companyId,
                        productId,
                        "ADJUSTMENT",
                        0,
                        10,
                        null
                )
        );
        assertThrows(DataIntegrityViolationException.class, () ->
                insertMovement(
                        UUID.randomUUID(),
                        companyId,
                        productId,
                        "INBOUND",
                        -1,
                        10,
                        null
                )
        );
        assertThrows(DataIntegrityViolationException.class, () ->
                insertMovement(
                        UUID.randomUUID(),
                        companyId,
                        productId,
                        "OUTBOUND",
                        1,
                        10,
                        null
                )
        );
        assertThrows(DataIntegrityViolationException.class, () ->
                insertMovement(
                        UUID.randomUUID(),
                        companyId,
                        productId,
                        "OUTBOUND",
                        -1,
                        -1,
                        null
                )
        );
        assertThrows(DataIntegrityViolationException.class, () ->
                insertMovement(
                        UUID.randomUUID(),
                        otherCompanyId,
                        productId,
                        "INBOUND",
                        1,
                        10,
                        null
                )
        );
        assertThrows(DataIntegrityViolationException.class, () ->
                insertMovement(
                        UUID.randomUUID(),
                        companyId,
                        productId,
                        "INBOUND",
                        1,
                        10,
                        "x".repeat(501)
                )
        );

        assertEquals(1, storedInventoryCount(companyId, productId));
        assertEquals(0, countRows("inventories", otherCompanyId));
        assertEquals(0, storedMovementCount(companyId, productId));
    }

    private UUID newCompany() {
        UUID companyId = UUID.randomUUID();
        createdCompanyIds.add(companyId);
        return companyId;
    }

    private UUID createProduct(UUID companyId) throws Exception {
        String response = mockMvc.perform(post("/api/v1/products")
                        .header("X-Company-Id", companyId.toString())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "sku": "SKU-%s",
                                    "name": "Inventory integration product",
                                    "description": "Product for inventory integration tests",
                                    "price": 19.99
                                }
                                """.formatted(UUID.randomUUID())))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();

        return extractId(response);
    }

    private String postMovement(
            UUID companyId,
            UUID productId,
            String movementType,
            String requestBody
    ) throws Exception {
        return mockMvc.perform(post(
                                "/api/v1/inventory/products/" + productId
                                        + "/movements/" + movementType)
                        .header("X-Company-Id", companyId.toString())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody))
                .andExpect(status().isCreated())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andReturn()
                .getResponse()
                .getContentAsString();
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

    private void expectProductNotFoundInInventory(
            org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder request,
            UUID companyId
    ) throws Exception {
        mockMvc.perform(request.header("X-Company-Id", companyId.toString()))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.code").value("PRODUCT_NOT_FOUND"))
                .andExpect(jsonPath("$.message").isNotEmpty());
    }

    private void assertMovementResponse(
            String responseBody,
            UUID companyId,
            UUID productId,
            String expectedType,
            int expectedQuantityChange,
            int expectedResultingStock,
            String expectedReason
    ) {
        assertEquals(companyId.toString(), JsonPath.read(responseBody, "$.companyId"));
        assertEquals(productId.toString(), JsonPath.read(responseBody, "$.productId"));
        assertEquals(expectedType, JsonPath.read(responseBody, "$.type"));

        Number quantityChange = JsonPath.read(responseBody, "$.quantityChange");
        assertEquals(expectedQuantityChange, quantityChange.intValue());

        Number resultingStock = JsonPath.read(responseBody, "$.resultingStock");
        assertEquals(expectedResultingStock, resultingStock.intValue());

        assertNotNull(JsonPath.read(responseBody, "$.occurredAt"));
        assertEquals(expectedReason, JsonPath.read(responseBody, "$.reason"));
    }

    private void assertApiMovement(
            Map<String, Object> movement,
            UUID companyId,
            UUID productId,
            String expectedType,
            int expectedQuantityChange,
            int expectedResultingStock,
            String expectedReason
    ) {
        assertNotNull(movement);
        assertEquals(companyId.toString(), movement.get("companyId"));
        assertEquals(productId.toString(), movement.get("productId"));
        assertEquals(expectedType, movement.get("type"));
        assertEquals(
                expectedQuantityChange,
                ((Number) movement.get("quantityChange")).intValue()
        );
        assertEquals(
                expectedResultingStock,
                ((Number) movement.get("resultingStock")).intValue()
        );
        assertNotNull(movement.get("occurredAt"));
        assertEquals(expectedReason, movement.get("reason"));
    }

    private void assertStoredMovement(
            Map<String, Object> movement,
            UUID companyId,
            UUID productId,
            String expectedType,
            int expectedQuantityChange,
            int expectedResultingStock,
            String expectedReason
    ) {
        assertNotNull(movement);
        assertEquals(companyId, movement.get("company_id"));
        assertEquals(productId, movement.get("product_id"));
        assertEquals(expectedType, movement.get("type"));
        assertEquals(
                expectedQuantityChange,
                ((Number) movement.get("quantity_change")).intValue()
        );
        assertEquals(
                expectedResultingStock,
                ((Number) movement.get("resulting_stock")).intValue()
        );
        assertNotNull(movement.get("occurred_at"));
        assertEquals(expectedReason, movement.get("reason"));
    }

    private UUID extractId(String responseBody) {
        return UUID.fromString(JsonPath.read(responseBody, "$.id"));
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

    private int storedInventoryCount(UUID companyId, UUID productId) {
        return countInventoryRows(companyId, productId);
    }

    private int countInventoryRows(UUID companyId, UUID productId) {
        return jdbcTemplate.queryForObject(
                """
                        SELECT COUNT(*)
                        FROM inventories
                        WHERE company_id = ? AND product_id = ?
                        """,
                Integer.class,
                companyId,
                productId
        );
    }

    private int storedMovementCount(UUID companyId, UUID productId) {
        return countMovementRows(companyId, productId);
    }

    private int countMovementRows(UUID companyId, UUID productId) {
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

    private void insertInventory(
            UUID inventoryId,
            UUID companyId,
            UUID productId,
            int quantity
    ) {
        jdbcTemplate.update(
                """
                        INSERT INTO inventories (id, company_id, product_id, quantity)
                        VALUES (?, ?, ?, ?)
                        """,
                inventoryId,
                companyId,
                productId,
                quantity
        );
    }

    private void insertMovement(
            UUID movementId,
            UUID companyId,
            UUID productId,
            String type,
            int quantityChange,
            int resultingStock,
            String reason
    ) {
        jdbcTemplate.update(
                """
                        INSERT INTO stock_movements (
                            id,
                            company_id,
                            product_id,
                            type,
                            quantity_change,
                            resulting_stock,
                            occurred_at,
                            reason
                        )
                        VALUES (?, ?, ?, ?, ?, ?, CURRENT_TIMESTAMP, ?)
                        """,
                movementId,
                companyId,
                productId,
                type,
                quantityChange,
                resultingStock,
                reason
        );
    }
}
