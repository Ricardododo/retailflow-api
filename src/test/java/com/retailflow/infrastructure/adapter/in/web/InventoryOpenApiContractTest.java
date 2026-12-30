package com.retailflow.infrastructure.adapter.in.web;

import io.swagger.v3.core.util.Yaml;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.PathItem;
import io.swagger.v3.oas.models.media.MediaType;
import io.swagger.v3.oas.models.media.Schema;
import io.swagger.v3.oas.models.parameters.Parameter;
import io.swagger.v3.oas.models.parameters.RequestBody;
import io.swagger.v3.oas.models.responses.ApiResponse;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.InputStream;
import java.math.BigDecimal;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class InventoryOpenApiContractTest {

    private static OpenAPI openAPI;

    @BeforeAll
    static void loadContract() throws IOException {
        try (InputStream inputStream = InventoryOpenApiContractTest.class
                .getResourceAsStream("/static/openapi/inventory-api.yaml")) {
            assertNotNull(inputStream, "inventory-api.yaml must be present on the classpath");
            openAPI = Yaml.mapper().readValue(inputStream, OpenAPI.class);
        }
    }

    @Test
    void shouldDefineValidOpenApiDocumentMetadata() {
        assertEquals("3.0.3", openAPI.getOpenapi());
        assertEquals("RetailFlow Inventory API", openAPI.getInfo().getTitle());
        assertEquals("1.0.0", openAPI.getInfo().getVersion());
        assertEquals("http://localhost:8081/api/v1", openAPI.getServers().getFirst().getUrl());
    }

    @Test
    void shouldDocumentTheFiveInventoryEndpoints() {
        Set<String> expectedPaths = Set.of(
                "/inventory/products/{productId}",
                "/inventory/products/{productId}/movements",
                "/inventory/products/{productId}/movements/inbound",
                "/inventory/products/{productId}/movements/outbound",
                "/inventory/products/{productId}/movements/adjustment"
        );

        assertEquals(expectedPaths, openAPI.getPaths().keySet());
        assertEquals("getInventory", openAPI.getPaths().get("/inventory/products/{productId}")
                .getGet().getOperationId());
        assertEquals("listStockMovements", openAPI.getPaths()
                .get("/inventory/products/{productId}/movements").getGet().getOperationId());
        assertEquals("registerInboundStock", openAPI.getPaths()
                .get("/inventory/products/{productId}/movements/inbound").getPost().getOperationId());
        assertEquals("registerOutboundStock", openAPI.getPaths()
                .get("/inventory/products/{productId}/movements/outbound").getPost().getOperationId());
        assertEquals("registerStockAdjustment", openAPI.getPaths()
                .get("/inventory/products/{productId}/movements/adjustment").getPost().getOperationId());
    }

    @Test
    void shouldRequireCompanyHeaderInEveryEndpoint() {
        Parameter companyId = openAPI.getComponents().getParameters().get("CompanyId");

        assertNotNull(companyId);
        assertEquals("X-Company-Id", companyId.getName());
        assertEquals("header", companyId.getIn());
        assertTrue(companyId.getRequired());
        assertEquals("string", companyId.getSchema().getType());
        assertEquals("uuid", companyId.getSchema().getFormat());
        assertNotNull(companyId.getExample());

        Parameter productId = openAPI.getComponents().getParameters().get("ProductId");
        assertNotNull(productId);
        assertEquals("productId", productId.getName());
        assertEquals("path", productId.getIn());
        assertTrue(productId.getRequired());
        assertEquals("string", productId.getSchema().getType());
        assertEquals("uuid", productId.getSchema().getFormat());

        for (PathItem pathItem : openAPI.getPaths().values()) {
            List<String> parameterRefs = pathItem.getParameters().stream()
                    .map(Parameter::get$ref)
                    .collect(Collectors.toList());
            assertTrue(parameterRefs.contains("#/components/parameters/CompanyId"));
            assertTrue(parameterRefs.contains("#/components/parameters/ProductId"));
        }
    }

    @Test
    void shouldDocumentHttpResponsesAndRepresentativeExamples() {
        PathItem inventoryPath = openAPI.getPaths().get("/inventory/products/{productId}");
        PathItem movementsPath = openAPI.getPaths().get("/inventory/products/{productId}/movements");
        PathItem inboundPath = openAPI.getPaths()
                .get("/inventory/products/{productId}/movements/inbound");
        PathItem outboundPath = openAPI.getPaths()
                .get("/inventory/products/{productId}/movements/outbound");
        PathItem adjustmentPath = openAPI.getPaths()
                .get("/inventory/products/{productId}/movements/adjustment");

        assertResponses(inventoryPath.getGet().getResponses(), Set.of("200", "400", "404", "500"));
        assertResponses(movementsPath.getGet().getResponses(), Set.of("200", "400", "404", "500"));
        assertResponses(inboundPath.getPost().getResponses(), Set.of("201", "400", "404", "500"));
        assertResponses(outboundPath.getPost().getResponses(), Set.of("201", "400", "404", "409", "500"));
        assertResponses(adjustmentPath.getPost().getResponses(), Set.of("201", "400", "404", "409", "500"));

        assertNotNull(inventoryPath.getGet().getResponses().get("200")
                .getContent().get("application/json").getExample());
        assertNotNull(movementsPath.getGet().getResponses().get("200")
                .getContent().get("application/json").getExample());
        assertNotNull(inboundPath.getPost().getResponses().get("201")
                .getContent().get("application/json").getExample());
        assertNotNull(outboundPath.getPost().getResponses().get("201")
                .getContent().get("application/json").getExample());
        assertNotNull(adjustmentPath.getPost().getResponses().get("201")
                .getContent().get("application/json").getExample());

        assertRequestExample(inboundPath.getPost().getRequestBody());
        assertRequestExample(outboundPath.getPost().getRequestBody());
        assertRequestExample(adjustmentPath.getPost().getRequestBody());

        for (String responseName : List.of("BadRequest", "NotFound", "Conflict", "InternalServerError")) {
            ApiResponse response = openAPI.getComponents().getResponses().get(responseName);
            assertNotNull(response);
            MediaType mediaType = response.getContent().get("application/json");
            assertEquals("#/components/schemas/ErrorResponse", mediaType.getSchema().get$ref());
            assertNotNull(mediaType.getExample(), responseName + " must include an example");
        }
    }

    @Test
    void shouldDefineRequestAndResponseSchemasWithValidation() {
        Schema<?> inventoryResponse = schema("InventoryResponse");
        assertEquals("object", inventoryResponse.getType());
        assertTrue(inventoryResponse.getRequired().containsAll(
                Set.of("id", "companyId", "productId", "quantity")
        ));
        assertUuidProperty(inventoryResponse, "id");
        assertUuidProperty(inventoryResponse, "companyId");
        assertUuidProperty(inventoryResponse, "productId");
        assertEquals(BigDecimal.ZERO, inventoryResponse.getProperties().get("quantity").getMinimum());

        assertPositiveQuantityRequest("StockInboundRequest");
        assertPositiveQuantityRequest("StockOutboundRequest");
        assertAdjustmentRequest();

        Schema<?> movementResponse = schema("StockMovementResponse");
        assertTrue(movementResponse.getRequired().containsAll(Set.of(
                "id",
                "companyId",
                "productId",
                "type",
                "quantityChange",
                "resultingStock",
                "occurredAt"
        )));
        assertUuidProperty(movementResponse, "id");
        assertUuidProperty(movementResponse, "companyId");
        assertUuidProperty(movementResponse, "productId");
        Schema<?> type = movementResponse.getProperties().get("type");
        assertEquals("string", type.getType());
        assertTrue(type.getEnum().containsAll(Set.of("INBOUND", "OUTBOUND", "ADJUSTMENT")));
        Schema<?> quantityChange = movementResponse.getProperties().get("quantityChange");
        assertEquals("integer", quantityChange.getType());
        assertEquals("int32", quantityChange.getFormat());
        Schema<?> resultingStock = movementResponse.getProperties().get("resultingStock");
        assertEquals("integer", resultingStock.getType());
        assertEquals("int32", resultingStock.getFormat());
        assertEquals(BigDecimal.ZERO, resultingStock.getMinimum());
        Schema<?> occurredAt = movementResponse.getProperties().get("occurredAt");
        assertEquals("string", occurredAt.getType());
        assertEquals("date-time", occurredAt.getFormat());
        Schema<?> reason = movementResponse.getProperties().get("reason");
        assertTrue(reason.getNullable());
        assertEquals(500, reason.getMaxLength());

        Schema<?> movementList = schema("StockMovementListResponse");
        assertEquals("array", movementList.getType());
        assertEquals("#/components/schemas/StockMovementResponse", movementList.getItems().get$ref());

        Schema<?> errorResponse = schema("ErrorResponse");
        assertTrue(errorResponse.getRequired().containsAll(Set.of("status", "code", "message")));
    }

    private void assertResponses(
            io.swagger.v3.oas.models.responses.ApiResponses responses,
            Set<String> expectedCodes
    ) {
        assertEquals(expectedCodes, responses.keySet());
    }

    private void assertRequestExample(RequestBody requestBody) {
        assertNotNull(requestBody);
        assertTrue(requestBody.getRequired());
        MediaType mediaType = requestBody.getContent().get("application/json");
        assertNotNull(mediaType.getSchema().get$ref());
        assertNotNull(mediaType.getExample());
    }

    private void assertPositiveQuantityRequest(String schemaName) {
        Schema<?> request = schema(schemaName);
        assertEquals("object", request.getType());
        assertEquals(Boolean.FALSE, request.getAdditionalProperties());
        assertTrue(request.getRequired().contains("quantity"));
        Schema<?> quantity = request.getProperties().get("quantity");
        assertEquals("integer", quantity.getType());
        assertEquals("int32", quantity.getFormat());
        assertEquals(BigDecimal.ONE, quantity.getMinimum());
        Schema<?> reason = request.getProperties().get("reason");
        assertTrue(reason.getNullable());
        assertEquals(500, reason.getMaxLength());
    }

    private void assertAdjustmentRequest() {
        Schema<?> request = schema("StockAdjustmentRequest");
        assertEquals("object", request.getType());
        assertEquals(Boolean.FALSE, request.getAdditionalProperties());
        assertTrue(request.getRequired().contains("quantityChange"));
        Schema<?> quantityChange = request.getProperties().get("quantityChange");
        assertEquals("integer", quantityChange.getType());
        assertEquals("int32", quantityChange.getFormat());
        assertNotNull(quantityChange.getNot());
        assertEquals(List.of("0"), quantityChange.getNot().getEnum().stream()
                .map(String::valueOf)
                .toList());
        Schema<?> reason = request.getProperties().get("reason");
        assertTrue(reason.getNullable());
        assertEquals(500, reason.getMaxLength());
    }

    private Schema<?> schema(String name) {
        Schema<?> schema = openAPI.getComponents().getSchemas().get(name);
        assertNotNull(schema, "Missing schema: " + name);
        return schema;
    }

    private void assertUuidProperty(Schema<?> schema, String propertyName) {
        Schema<?> property = (Schema<?>) schema.getProperties().get(propertyName);
        assertNotNull(property, "Missing property: " + propertyName);
        assertEquals("string", property.getType());
        assertEquals("uuid", property.getFormat());
    }
}
