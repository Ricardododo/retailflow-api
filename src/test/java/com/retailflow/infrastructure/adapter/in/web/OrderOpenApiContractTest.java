package com.retailflow.infrastructure.adapter.in.web;

import io.swagger.v3.core.util.Yaml;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.Operation;
import io.swagger.v3.oas.models.PathItem;
import io.swagger.v3.oas.models.media.MediaType;
import io.swagger.v3.oas.models.media.Schema;
import io.swagger.v3.oas.models.parameters.Parameter;
import io.swagger.v3.oas.models.responses.ApiResponse;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.InputStream;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Properties;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class OrderOpenApiContractTest {

    private static OpenAPI openAPI;

    @BeforeAll
    static void loadContract() throws IOException {
        try (InputStream inputStream = OrderOpenApiContractTest.class
                .getResourceAsStream("/static/openapi/orders-api.yaml")) {
            assertNotNull(inputStream, "orders-api.yaml must be present on the classpath");
            openAPI = Yaml.mapper().readValue(inputStream, OpenAPI.class);
        }
    }

    @Test
    void shouldDefineValidOpenApiDocumentMetadata() {
        assertEquals("3.0.3", openAPI.getOpenapi());
        assertEquals("RetailFlow Orders API", openAPI.getInfo().getTitle());
        assertEquals("1.0.0", openAPI.getInfo().getVersion());
        assertEquals("http://localhost:8081/api/v1", openAPI.getServers().getFirst().getUrl());
    }

    @Test
    void shouldDocumentRegisterAndQueryOrderEndpoints() {
        Set<String> expectedPaths = Set.of(
                "/orders",
                "/orders/{orderId}"
        );

        assertEquals(expectedPaths, openAPI.getPaths().keySet());

        PathItem ordersPath = openAPI.getPaths().get("/orders");
        assertNotNull(ordersPath.getPost());
        assertNotNull(ordersPath.getGet());
        assertEquals("registerOrder", ordersPath.getPost().getOperationId());
        assertEquals("listOrders", ordersPath.getGet().getOperationId());

        assertNotNull(openAPI.getPaths().get("/orders/{orderId}").getGet());
        assertEquals(
                "getOrderById",
                openAPI.getPaths().get("/orders/{orderId}").getGet().getOperationId()
        );
    }

    @Test
    void shouldRequireCompanyHeaderAndUuidIdentifiersInEveryEndpoint() {
        Parameter companyId = openAPI.getComponents().getParameters().get("CompanyId");
        assertNotNull(companyId);
        assertEquals("X-Company-Id", companyId.getName());
        assertEquals("header", companyId.getIn());
        assertTrue(companyId.getRequired());
        assertEquals("string", companyId.getSchema().getType());
        assertEquals("uuid", companyId.getSchema().getFormat());
        assertNotNull(companyId.getExample());
        assertTrue(companyId.getDescription().contains("company"));

        Parameter orderId = openAPI.getComponents().getParameters().get("OrderId");
        assertNotNull(orderId);
        assertEquals("orderId", orderId.getName());
        assertEquals("path", orderId.getIn());
        assertTrue(orderId.getRequired());
        assertEquals("string", orderId.getSchema().getType());
        assertEquals("uuid", orderId.getSchema().getFormat());
        assertNotNull(orderId.getExample());

        for (PathItem pathItem : openAPI.getPaths().values()) {
            for (Operation operation : pathItem.readOperations()) {
                List<String> parameterRefs = parametersFor(pathItem, operation).stream()
                        .map(Parameter::get$ref)
                        .toList();
                assertTrue(parameterRefs.contains("#/components/parameters/CompanyId"));
            }
        }

        List<String> orderPathParameterRefs = openAPI.getPaths()
                .get("/orders/{orderId}")
                .getParameters()
                .stream()
                .map(Parameter::get$ref)
                .toList();
        assertTrue(orderPathParameterRefs.contains("#/components/parameters/OrderId"));
    }

    @Test
    void shouldDocumentHttpResponsesAndRepresentativeExamples() {
        PathItem ordersPath = openAPI.getPaths().get("/orders");
        PathItem orderByIdPath = openAPI.getPaths().get("/orders/{orderId}");

        assertResponses(ordersPath.getPost().getResponses(), Set.of("201", "400", "404", "409", "500"));
        assertResponses(ordersPath.getGet().getResponses(), Set.of("200", "400", "500"));
        assertResponses(orderByIdPath.getGet().getResponses(), Set.of("200", "400", "404", "500"));

        MediaType requestMediaType = ordersPath.getPost()
                .getRequestBody()
                .getContent()
                .get("application/json");
        assertNotNull(requestMediaType);
        assertEquals(
                "#/components/schemas/CreateOrderRequest",
                requestMediaType.getSchema().get$ref()
        );
        assertNotNull(requestMediaType.getExample());

        assertResponseExample(ordersPath.getPost(), "201");
        assertResponseExample(ordersPath.getGet(), "200");
        assertResponseExample(orderByIdPath.getGet(), "200");

        for (String responseName : List.of(
                "BadRequest",
                "NotFound",
                "Conflict",
                "InternalServerError"
        )) {
            ApiResponse response = openAPI.getComponents().getResponses().get(responseName);
            assertNotNull(response);
            MediaType mediaType = response.getContent().get("application/json");
            assertEquals("#/components/schemas/ErrorResponse", mediaType.getSchema().get$ref());
            assertNotNull(mediaType.getExample(), responseName + " must include an example");
        }

        assertEquals(
                "INSUFFICIENT_STOCK",
                openAPI.getComponents().getResponses().get("Conflict")
                        .getContent().get("application/json").getExample()
                        instanceof java.util.Map<?, ?> example
                        ? example.get("code")
                        : null
        );
    }

    @Test
    void shouldDefineRequestAndResponseSchemasWithValidation() {
        Schema<?> createOrderRequest = schema("CreateOrderRequest");
        assertEquals("object", createOrderRequest.getType());
        assertEquals(Boolean.FALSE, createOrderRequest.getAdditionalProperties());
        assertEquals(Set.of("customerId", "lines"), Set.copyOf(createOrderRequest.getRequired()));

        Schema<?> customerId = (Schema<?>) createOrderRequest.getProperties().get("customerId");
        assertEquals("string", customerId.getType());
        assertEquals("uuid", customerId.getFormat());

        Schema<?> lines = (Schema<?>) createOrderRequest.getProperties().get("lines");
        assertEquals("array", lines.getType());
        assertEquals(1, lines.getMinItems());
        assertEquals("#/components/schemas/OrderLineRequest", lines.getItems().get$ref());

        Schema<?> orderLineRequest = schema("OrderLineRequest");
        assertEquals("object", orderLineRequest.getType());
        assertEquals(Boolean.FALSE, orderLineRequest.getAdditionalProperties());
        assertEquals(Set.of("productId", "quantity"), Set.copyOf(orderLineRequest.getRequired()));
        assertUuidProperty(orderLineRequest, "productId");
        Schema<?> requestedQuantity = (Schema<?>) orderLineRequest.getProperties().get("quantity");
        assertEquals("integer", requestedQuantity.getType());
        assertEquals("int32", requestedQuantity.getFormat());
        assertEquals(BigDecimal.ONE, requestedQuantity.getMinimum());

        Schema<?> orderResponse = schema("OrderResponse");
        assertEquals("object", orderResponse.getType());
        assertTrue(orderResponse.getRequired().containsAll(
                Set.of("id", "companyId", "customerId", "lines", "totalAmount")
        ));
        assertUuidProperty(orderResponse, "id");
        assertUuidProperty(orderResponse, "companyId");
        assertUuidProperty(orderResponse, "customerId");
        Schema<?> responseLines = (Schema<?>) orderResponse.getProperties().get("lines");
        assertEquals("array", responseLines.getType());
        assertEquals("#/components/schemas/OrderLineResponse", responseLines.getItems().get$ref());
        Schema<?> totalAmount = (Schema<?>) orderResponse.getProperties().get("totalAmount");
        assertEquals("number", totalAmount.getType());
        assertEquals(BigDecimal.ZERO, totalAmount.getMinimum());
        assertEquals(new BigDecimal("0.01"), totalAmount.getMultipleOf());

        Schema<?> orderLineResponse = schema("OrderLineResponse");
        assertEquals("object", orderLineResponse.getType());
        assertEquals(Set.of("productId", "quantity", "unitPrice", "lineAmount"),
                Set.copyOf(orderLineResponse.getRequired()));
        assertUuidProperty(orderLineResponse, "productId");
        Schema<?> responseQuantity = (Schema<?>) orderLineResponse.getProperties().get("quantity");
        assertEquals("integer", responseQuantity.getType());
        assertEquals("int32", responseQuantity.getFormat());
        assertEquals(BigDecimal.ONE, responseQuantity.getMinimum());
        Schema<?> unitPrice = (Schema<?>) orderLineResponse.getProperties().get("unitPrice");
        assertEquals("number", unitPrice.getType());
        assertEquals(BigDecimal.ZERO, unitPrice.getMinimum());
        assertEquals(new BigDecimal("0.01"), unitPrice.getMultipleOf());
        Schema<?> lineAmount = (Schema<?>) orderLineResponse.getProperties().get("lineAmount");
        assertEquals("number", lineAmount.getType());
        assertEquals(BigDecimal.ZERO, lineAmount.getMinimum());
        assertEquals(new BigDecimal("0.01"), lineAmount.getMultipleOf());

        Schema<?> errorResponse = schema("ErrorResponse");
        assertTrue(errorResponse.getRequired().containsAll(Set.of("status", "code", "message")));
    }

    @Test
    void shouldBeRegisteredInSwaggerUiConfiguration() throws IOException {
        Properties properties = new Properties();
        try (InputStream inputStream = OrderOpenApiContractTest.class
                .getResourceAsStream("/application.properties")) {
            assertNotNull(inputStream, "application.properties must be present on the classpath");
            properties.load(new java.io.InputStreamReader(inputStream, StandardCharsets.UTF_8));
        }

        assertEquals(
                "Orders",
                properties.getProperty("springdoc.swagger-ui.urls[4].name")
        );
        assertEquals(
                "/openapi/orders-api.yaml",
                properties.getProperty("springdoc.swagger-ui.urls[4].url")
        );
        assertFalse(properties.getProperty(
                "springdoc.swagger-ui.disable-swagger-default-url",
                "false"
        ).isBlank());
    }

    private List<Parameter> parametersFor(PathItem pathItem, Operation operation) {
        List<Parameter> parameters = new ArrayList<>();
        if (pathItem.getParameters() != null) {
            parameters.addAll(pathItem.getParameters());
        }
        if (operation.getParameters() != null) {
            parameters.addAll(operation.getParameters());
        }
        return parameters;
    }

    private void assertResponseExample(Operation operation, String statusCode) {
        assertNotNull(operation.getResponses().get(statusCode)
                .getContent().get("application/json").getExample());
    }

    private void assertResponses(
            io.swagger.v3.oas.models.responses.ApiResponses responses,
            Set<String> expectedCodes
    ) {
        assertEquals(expectedCodes, responses.keySet());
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
