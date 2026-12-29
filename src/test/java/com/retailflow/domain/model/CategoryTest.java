package com.retailflow.domain.model;

import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

public class CategoryTest {

    @Test
    void shouldCreateCategory() {
        Category category = new Category(
                UUID.randomUUID(),
                UUID.randomUUID(),
                "Electronics",
                "Electronic products",
                true
        );

        assertEquals("Electronics", category.getName());
        assertEquals("Electronic products", category.getDescription());
        assertTrue(category.isActive());
    }

    @Test
    void shouldThrowExceptionWhenIdIsNull() {
        assertThrows(IllegalArgumentException.class, () ->
                new Category(null, UUID.randomUUID(), "Electronics", null, true)
        );
    }

    @Test
    void shouldThrowExceptionWhenCompanyIdIsNull() {
        assertThrows(IllegalArgumentException.class, () ->
                new Category(UUID.randomUUID(), null, "Electronics", null, true)
        );
    }

    @Test
    void shouldThrowExceptionWhenNameIsNull() {
        assertThrows(IllegalArgumentException.class, () ->
                new Category(UUID.randomUUID(), UUID.randomUUID(), null, null, true)
        );
    }

    @Test
    void shouldThrowExceptionWhenNameIsBlank() {
        assertThrows(IllegalArgumentException.class, () ->
                new Category(UUID.randomUUID(), UUID.randomUUID(), " ", null, true)
        );
    }

    @Test
    void shouldUpdateCategory() {
        Category category = new Category(
                UUID.randomUUID(), UUID.randomUUID(),
                "Electronics", "Old description", true
        );

        category.update("Technology", "New description");

        assertEquals("Technology", category.getName());
        assertEquals("New description", category.getDescription());
    }

    @Test
    void shouldThrowExceptionWhenUpdatingWithInvalidName() {
        Category category = new Category(
                UUID.randomUUID(), UUID.randomUUID(),
                "Electronics", null, true
        );

        assertThrows(IllegalArgumentException.class, () ->
                category.update(" ", "New description")
        );
    }

    @Test
    void shouldDeactivateCategory() {
        Category category = new Category(
                UUID.randomUUID(), UUID.randomUUID(),
                "Electronics", null, true
        );

        category.deactivate();

        assertFalse(category.isActive());
    }
}
