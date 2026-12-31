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
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CustomerOpenApiContractTest {

    private static OpenAPI openAPI;

    @BeforeAll
    static void loadContract() throws IOException {
        try (InputStream inputStream = CustomerOpenApiContractTest.class
                .getResourceAsStream("/static/openapi/customers-api.yaml")) {
            assertNotNull(inputStream, "customers-api.yaml must be present on the classpath");
            openAPI = Yaml.mapper().readValue(inputStream, OpenAPI.class);
        }
    }

    @Test
    void shouldDefineValidOpenApiDocumentMetadata() {
        assertEquals("3.0.3", openAPI.getOpenapi());
        assertEquals("RetailFlow Customers API", openAPI.getInfo().getTitle());
        assertEquals("1.0.0", openAPI.getInfo().getVersion());
        assertEquals("http://localhost:8081/api/v1", openAPI.getServers().getFirst().getUrl());
    }

    @Test
    void shouldDocumentTheThreeCustomerEndpoints() {
        Set<String> expectedPaths = Set.of(
                "/customers",
                "/customers/{customerId}"
        );

        assertEquals(expectedPaths, openAPI.getPaths().keySet());

        PathItem customersPath = openAPI.getPaths().get("/customers");
        assertNotNull(customersPath.getGet());
        assertNotNull(customersPath.getPost());
        assertEquals("listCustomers", customersPath.getGet().getOperationId());
        assertEquals("registerCustomer", customersPath.getPost().getOperationId());

        assertNotNull(openAPI.getPaths().get("/customers/{customerId}").getGet());
        assertEquals(
                "getCustomerById",
                openAPI.getPaths().get("/customers/{customerId}").getGet().getOperationId()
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

        Parameter customerId = openAPI.getComponents().getParameters().get("CustomerId");
        assertNotNull(customerId);
        assertEquals("customerId", customerId.getName());
        assertEquals("path", customerId.getIn());
        assertTrue(customerId.getRequired());
        assertEquals("string", customerId.getSchema().getType());
        assertEquals("uuid", customerId.getSchema().getFormat());
        assertNotNull(customerId.getExample());

        for (PathItem pathItem : openAPI.getPaths().values()) {
            for (Operation operation : pathItem.readOperations()) {
                List<String> parameterRefs = parametersFor(pathItem, operation).stream()
                        .map(Parameter::get$ref)
                        .toList();
                assertTrue(parameterRefs.contains("#/components/parameters/CompanyId"));
            }
        }

        List<String> customerPathParameterRefs = openAPI.getPaths()
                .get("/customers/{customerId}")
                .getParameters()
                .stream()
                .map(Parameter::get$ref)
                .toList();
        assertTrue(customerPathParameterRefs.contains("#/components/parameters/CustomerId"));
    }

    @Test
    void shouldDocumentHttpResponsesAndRepresentativeExamples() {
        PathItem customersPath = openAPI.getPaths().get("/customers");
        PathItem customerByIdPath = openAPI.getPaths().get("/customers/{customerId}");

        assertResponses(customersPath.getPost().getResponses(), Set.of("201", "400", "500"));
        assertResponses(customersPath.getGet().getResponses(), Set.of("200", "400", "500"));
        assertResponses(customerByIdPath.getGet().getResponses(), Set.of("200", "400", "404", "500"));

        MediaType requestMediaType = customersPath.getPost()
                .getRequestBody()
                .getContent()
                .get("application/json");
        assertNotNull(requestMediaType);
        assertEquals(
                "#/components/schemas/CreateCustomerRequest",
                requestMediaType.getSchema().get$ref()
        );
        assertNotNull(requestMediaType.getExample());

        assertResponseExample(customersPath.getPost(), "201");
        assertResponseExample(customersPath.getGet(), "200");
        assertResponseExample(customerByIdPath.getGet(), "200");

        for (String responseName : List.of("BadRequest", "NotFound", "InternalServerError")) {
            ApiResponse response = openAPI.getComponents().getResponses().get(responseName);
            assertNotNull(response);
            MediaType mediaType = response.getContent().get("application/json");
            assertEquals("#/components/schemas/ErrorResponse", mediaType.getSchema().get$ref());
            assertNotNull(mediaType.getExample(), responseName + " must include an example");
        }
    }

    @Test
    void shouldDefineRequestAndResponseSchemasWithRequiredAndOptionalFields() {
        Schema<?> createRequest = schema("CreateCustomerRequest");
        assertEquals("object", createRequest.getType());
        assertEquals(Boolean.FALSE, createRequest.getAdditionalProperties());
        assertEquals(Set.of("name", "email"), Set.copyOf(createRequest.getRequired()));
        assertFalse(createRequest.getRequired().contains("phone"));

        Schema<?> name = (Schema<?>) createRequest.getProperties().get("name");
        assertEquals("string", name.getType());
        assertEquals(1, name.getMinLength());
        assertEquals(255, name.getMaxLength());

        Schema<?> email = (Schema<?>) createRequest.getProperties().get("email");
        assertEquals("string", email.getType());
        assertEquals("email", email.getFormat());
        assertEquals(1, email.getMinLength());
        assertEquals(255, email.getMaxLength());

        Schema<?> requestPhone = (Schema<?>) createRequest.getProperties().get("phone");
        assertEquals("string", requestPhone.getType());
        assertTrue(requestPhone.getNullable());
        assertEquals(255, requestPhone.getMaxLength());

        Schema<?> customerResponse = schema("CustomerResponse");
        assertEquals("object", customerResponse.getType());
        assertTrue(customerResponse.getRequired().containsAll(
                Set.of("id", "companyId", "name", "email")
        ));
        assertFalse(customerResponse.getRequired().contains("phone"));
        assertUuidProperty(customerResponse, "id");
        assertUuidProperty(customerResponse, "companyId");
        assertEquals("string", customerResponse.getProperties().get("name").getType());
        assertEquals("email", customerResponse.getProperties().get("email").getFormat());
        Schema<?> responsePhone = (Schema<?>) customerResponse.getProperties().get("phone");
        assertTrue(responsePhone.getNullable());

        Schema<?> errorResponse = schema("ErrorResponse");
        assertTrue(errorResponse.getRequired().containsAll(Set.of("status", "code", "message")));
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
