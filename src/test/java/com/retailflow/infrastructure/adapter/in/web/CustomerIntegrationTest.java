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

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class CustomerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private final List<UUID> createdCompanyIds = new ArrayList<>();

    @AfterEach
    void cleanUpCreatedData() {
        for (UUID companyId : createdCompanyIds) {
            jdbcTemplate.update(
                    "DELETE FROM customers WHERE company_id = ?",
                    companyId
            );
            assertEquals(0, countCustomers(companyId));
        }
        createdCompanyIds.clear();
    }

    @Test
    void shouldRegisterPersistAndRetrieveCustomerFromPostgres() throws Exception {
        UUID companyId = newCompany();

        String response = mockMvc.perform(post("/api/v1/customers")
                        .header("X-Company-Id", companyId.toString())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "name": "Jane Doe",
                                    "email": "jane.doe@example.com",
                                    "phone": "+34 600 123 456"
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.id").exists())
                .andExpect(jsonPath("$.companyId").value(companyId.toString()))
                .andExpect(jsonPath("$.name").value("Jane Doe"))
                .andExpect(jsonPath("$.email").value("jane.doe@example.com"))
                .andExpect(jsonPath("$.phone").value("+34 600 123 456"))
                .andReturn()
                .getResponse()
                .getContentAsString();

        UUID customerId = extractId(response);
        Map<String, Object> storedCustomer = jdbcTemplate.queryForMap(
                """
                        SELECT company_id, name, email, phone
                        FROM customers
                        WHERE id = ?
                        """,
                customerId
        );
        assertEquals(companyId, storedCustomer.get("company_id"));
        assertEquals("Jane Doe", storedCustomer.get("name"));
        assertEquals("jane.doe@example.com", storedCustomer.get("email"));
        assertEquals("+34 600 123 456", storedCustomer.get("phone"));
        assertEquals(1, countCustomers(companyId));

        mockMvc.perform(get("/api/v1/customers/" + customerId)
                        .header("X-Company-Id", companyId.toString()))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.id").value(customerId.toString()))
                .andExpect(jsonPath("$.companyId").value(companyId.toString()))
                .andExpect(jsonPath("$.name").value("Jane Doe"))
                .andExpect(jsonPath("$.email").value("jane.doe@example.com"))
                .andExpect(jsonPath("$.phone").value("+34 600 123 456"));

        mockMvc.perform(get("/api/v1/customers")
                        .header("X-Company-Id", companyId.toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value(customerId.toString()));
    }

    @Test
    void shouldPersistCustomerWithoutOptionalPhoneAsNull() throws Exception {
        UUID companyId = newCompany();

        mockMvc.perform(post("/api/v1/customers")
                        .header("X-Company-Id", companyId.toString())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "name": "Jane Doe",
                                    "email": "jane.doe@example.com"
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.phone").isEmpty());

        UUID customerId = jdbcTemplate.queryForObject(
                "SELECT id FROM customers WHERE company_id = ?",
                UUID.class,
                companyId
        );
        assertNull(jdbcTemplate.queryForObject(
                "SELECT phone FROM customers WHERE id = ?",
                String.class,
                customerId
        ));

        mockMvc.perform(get("/api/v1/customers/" + customerId)
                        .header("X-Company-Id", companyId.toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.phone").isEmpty());
    }

    @Test
    void shouldListOnlyCustomersBelongingToRequestedCompany() throws Exception {
        UUID companyA = newCompany();
        UUID companyB = newCompany();
        UUID customerA1 = createCustomer(companyA, "Jane Doe", "jane.doe@example.com");
        UUID customerA2 = createCustomer(companyA, "John Smith", "john.smith@example.com");
        UUID customerB = createCustomer(companyB, "Other Customer", "other@example.com");

        String responseA = mockMvc.perform(get("/api/v1/customers")
                        .header("X-Company-Id", companyA.toString()))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.length()").value(2))
                .andReturn()
                .getResponse()
                .getContentAsString();

        List<String> idsA = JsonPath.read(responseA, "$[*].id");
        assertEquals(
                Set.of(customerA1.toString(), customerA2.toString()),
                Set.copyOf(idsA)
        );
        List<String> companyIdsA = JsonPath.read(responseA, "$[*].companyId");
        assertEquals(Set.of(companyA.toString()), Set.copyOf(companyIdsA));

        mockMvc.perform(get("/api/v1/customers")
                        .header("X-Company-Id", companyB.toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value(customerB.toString()))
                .andExpect(jsonPath("$[0].companyId").value(companyB.toString()));

        assertEquals(2, countCustomers(companyA));
        assertEquals(1, countCustomers(companyB));
    }

    @Test
    void shouldReturnNotFoundWhenCustomerDoesNotExist() throws Exception {
        UUID companyId = newCompany();
        UUID customerId = UUID.randomUUID();

        mockMvc.perform(get("/api/v1/customers/" + customerId)
                        .header("X-Company-Id", companyId.toString()))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.code").value("CUSTOMER_NOT_FOUND"))
                .andExpect(jsonPath("$.message").value("Customer not found"));
    }

    @Test
    void shouldRejectInvalidCustomerDataWithoutPersisting() throws Exception {
        UUID companyId = newCompany();
        List<String> invalidRequests = List.of(
                """
                        {
                            "name": "   ",
                            "email": "jane.doe@example.com"
                        }
                        """,
                """
                        {
                            "email": "jane.doe@example.com"
                        }
                        """,
                """
                        {
                            "name": "Jane Doe",
                            "email": "   "
                        }
                        """,
                """
                        {
                            "name": "Jane Doe",
                            "email": "invalid-email"
                        }
                        """,
                """
                        {
                            "name": "Jane Doe",
                            "email": "jane.doe@example.com",
                            "phone": "   "
                        }
                        """,
                """
                        {
                            "name": "Jane Doe"
                        }
                        """,
                """
                        {
                            "name": "%s",
                            "email": "jane.doe@example.com"
                        }
                        """.formatted("x".repeat(256)),
                """
                        {
                            "name": "Jane Doe",
                            "email": "jane.doe@example.com",
                            "phone": "%s"
                        }
                        """.formatted("x".repeat(256)),
                """
                        {
                            "name": "Jane Doe",
                            "email": "%s@example.com"
                        }
                        """.formatted("x".repeat(250))
        );

        for (String invalidRequest : invalidRequests) {
            mockMvc.perform(post("/api/v1/customers")
                            .header("X-Company-Id", companyId.toString())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(invalidRequest))
                    .andExpect(status().isBadRequest())
                    .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                    .andExpect(jsonPath("$.status").value(400))
                    .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"))
                    .andExpect(jsonPath("$.message").isNotEmpty());
        }

        assertEquals(0, countCustomers(companyId));
    }

    @Test
    void shouldRejectMissingCompanyHeaderOnEveryEndpoint() throws Exception {
        UUID customerId = UUID.randomUUID();

        mockMvc.perform(post("/api/v1/customers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "name": "Jane Doe",
                                    "email": "jane.doe@example.com"
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.code").value("BAD_REQUEST"))
                .andExpect(jsonPath("$.message").isNotEmpty());

        mockMvc.perform(get("/api/v1/customers"))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.code").value("BAD_REQUEST"))
                .andExpect(jsonPath("$.message").isNotEmpty());

        mockMvc.perform(get("/api/v1/customers/" + customerId))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.code").value("BAD_REQUEST"))
                .andExpect(jsonPath("$.message").isNotEmpty());
    }

    @Test
    void shouldRejectInvalidUuidsInHeaderAndPath() throws Exception {
        UUID companyId = newCompany();

        mockMvc.perform(post("/api/v1/customers")
                        .header("X-Company-Id", "not-a-uuid")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "name": "Jane Doe",
                                    "email": "jane.doe@example.com"
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.code").value("BAD_REQUEST"))
                .andExpect(jsonPath("$.message").isNotEmpty());

        mockMvc.perform(get("/api/v1/customers")
                        .header("X-Company-Id", "not-a-uuid"))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.code").value("BAD_REQUEST"))
                .andExpect(jsonPath("$.message").isNotEmpty());

        mockMvc.perform(get("/api/v1/customers/not-a-uuid")
                        .header("X-Company-Id", companyId.toString()))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.code").value("BAD_REQUEST"))
                .andExpect(jsonPath("$.message").isNotEmpty());

        assertEquals(0, countCustomers(companyId));
    }

    @Test
    void shouldIsolateCustomersBetweenCompanies() throws Exception {
        UUID companyA = newCompany();
        UUID companyB = newCompany();
        UUID customerA = createCustomer(companyA, "Jane Doe", "jane.doe@example.com");

        mockMvc.perform(get("/api/v1/customers/" + customerA)
                        .header("X-Company-Id", companyB.toString()))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.code").value("CUSTOMER_NOT_FOUND"))
                .andExpect(jsonPath("$.message").isNotEmpty());

        mockMvc.perform(get("/api/v1/customers")
                        .header("X-Company-Id", companyB.toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));

        UUID customerB = createCustomer(companyB, "Other Customer", "other@example.com");

        mockMvc.perform(get("/api/v1/customers/" + customerB)
                        .header("X-Company-Id", companyA.toString()))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.code").value("CUSTOMER_NOT_FOUND"));

        mockMvc.perform(get("/api/v1/customers")
                        .header("X-Company-Id", companyA.toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value(customerA.toString()))
                .andExpect(jsonPath("$[0].companyId").value(companyA.toString()));

        mockMvc.perform(get("/api/v1/customers")
                        .header("X-Company-Id", companyB.toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value(customerB.toString()))
                .andExpect(jsonPath("$[0].companyId").value(companyB.toString()));

        assertEquals(
                companyA,
                jdbcTemplate.queryForObject(
                        "SELECT company_id FROM customers WHERE id = ?",
                        UUID.class,
                        customerA
                )
        );
        assertEquals(
                companyB,
                jdbcTemplate.queryForObject(
                        "SELECT company_id FROM customers WHERE id = ?",
                        UUID.class,
                        customerB
                )
        );
    }

    @Test
    void shouldRejectMalformedJsonWithoutPersisting() throws Exception {
        UUID companyId = newCompany();

        mockMvc.perform(post("/api/v1/customers")
                        .header("X-Company-Id", companyId.toString())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{invalid-json"))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.code").value("BAD_REQUEST"))
                .andExpect(jsonPath("$.message").value("Malformed request body"));

        assertEquals(0, countCustomers(companyId));
    }

    @Test
    void shouldReturnJsonContentTypeForAllCustomerSuccessAndErrorResponses() throws Exception {
        UUID companyId = newCompany();
        UUID customerId = createCustomer(companyId, "Jane Doe", "jane.doe@example.com");

        mockMvc.perform(get("/api/v1/customers")
                        .header("X-Company-Id", companyId.toString()))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON));

        mockMvc.perform(get("/api/v1/customers/" + customerId)
                        .header("X-Company-Id", companyId.toString()))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON));

        mockMvc.perform(get("/api/v1/customers/" + UUID.randomUUID())
                        .header("X-Company-Id", companyId.toString()))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON));

        mockMvc.perform(post("/api/v1/customers")
                        .header("X-Company-Id", companyId.toString())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"\",\"email\":\"invalid-email\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON));
    }

    private UUID newCompany() {
        UUID companyId = UUID.randomUUID();
        createdCompanyIds.add(companyId);
        return companyId;
    }

    private UUID createCustomer(UUID companyId, String name, String email) throws Exception {
        String response = mockMvc.perform(post("/api/v1/customers")
                        .header("X-Company-Id", companyId.toString())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "name": "%s",
                                    "email": "%s",
                                    "phone": "+34 600 123 456"
                                }
                                """.formatted(name, email)))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();

        return extractId(response);
    }

    private UUID extractId(String responseBody) {
        return UUID.fromString(JsonPath.read(responseBody, "$.id"));
    }

    private int countCustomers(UUID companyId) {
        return jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM customers WHERE company_id = ?",
                Integer.class,
                companyId
        );
    }
}
