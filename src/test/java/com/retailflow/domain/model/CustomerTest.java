package com.retailflow.domain.model;

import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

public class CustomerTest {

    @Test
    void shouldCreateCustomerWhenDataIsValid() {
        UUID id = UUID.randomUUID();
        UUID companyId = UUID.randomUUID();

        Customer customer = new Customer(
                id,
                companyId,
                "Jane Doe",
                "jane.doe@example.com",
                "+34 600 123 456"
        );

        assertEquals(id, customer.getId());
        assertEquals(companyId, customer.getCompanyId());
        assertEquals("Jane Doe", customer.getName());
        assertEquals("jane.doe@example.com", customer.getEmail());
        assertEquals("+34 600 123 456", customer.getPhone());
    }

    @Test
    void shouldCreateCustomerWhenPhoneIsNull() {
        Customer customer = new Customer(
                UUID.randomUUID(),
                UUID.randomUUID(),
                "Jane Doe",
                "jane.doe@example.com",
                null
        );

        assertNull(customer.getPhone());
    }

    @Test
    void shouldThrowExceptionWhenIdIsNull() {
        assertThrows(IllegalArgumentException.class, () ->
                new Customer(
                        null,
                        UUID.randomUUID(),
                        "Jane Doe",
                        "jane.doe@example.com",
                        null
                )
        );
    }

    @Test
    void shouldThrowExceptionWhenCompanyIdIsNull() {
        assertThrows(IllegalArgumentException.class, () ->
                new Customer(
                        UUID.randomUUID(),
                        null,
                        "Jane Doe",
                        "jane.doe@example.com",
                        null
                )
        );
    }

    @Test
    void shouldThrowExceptionWhenNameIsNull() {
        assertThrows(IllegalArgumentException.class, () ->
                new Customer(
                        UUID.randomUUID(),
                        UUID.randomUUID(),
                        null,
                        "jane.doe@example.com",
                        null
                )
        );
    }

    @Test
    void shouldThrowExceptionWhenNameIsBlank() {
        assertThrows(IllegalArgumentException.class, () ->
                new Customer(
                        UUID.randomUUID(),
                        UUID.randomUUID(),
                        "   ",
                        "jane.doe@example.com",
                        null
                )
        );
    }

    @Test
    void shouldThrowExceptionWhenEmailIsNull() {
        assertThrows(IllegalArgumentException.class, () ->
                new Customer(
                        UUID.randomUUID(),
                        UUID.randomUUID(),
                        "Jane Doe",
                        null,
                        null
                )
        );
    }

    @Test
    void shouldThrowExceptionWhenEmailIsBlank() {
        assertThrows(IllegalArgumentException.class, () ->
                new Customer(
                        UUID.randomUUID(),
                        UUID.randomUUID(),
                        "Jane Doe",
                        "   ",
                        null
                )
        );
    }

    @Test
    void shouldThrowExceptionWhenEmailFormatIsInvalid() {
        assertThrows(IllegalArgumentException.class, () ->
                new Customer(
                        UUID.randomUUID(),
                        UUID.randomUUID(),
                        "Jane Doe",
                        "invalid-email",
                        null
                )
        );
    }

    @Test
    void shouldThrowExceptionWhenPhoneIsBlank() {
        assertThrows(IllegalArgumentException.class, () ->
                new Customer(
                        UUID.randomUUID(),
                        UUID.randomUUID(),
                        "Jane Doe",
                        "jane.doe@example.com",
                        "   "
                )
        );
    }
}
