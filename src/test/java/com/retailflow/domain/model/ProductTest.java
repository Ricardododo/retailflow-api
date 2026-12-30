package com.retailflow.domain.model;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

public class ProductTest {

    @Test
    void shouldCreateProductWhenDataIsValid() {
        UUID id = UUID.randomUUID();
        UUID companyId = UUID.randomUUID();

        Product product = new Product(
                id,
                companyId,
                "SKU-001",
                "Laptop",
                "Business laptop",
                new BigDecimal("999.99"),
                true
        );

        assertEquals(id, product.getId());
        assertEquals(companyId, product.getCompanyId());
        assertEquals("SKU-001", product.getSku());
        assertEquals("Laptop", product.getName());
        assertEquals("Business laptop", product.getDescription());
        assertEquals(new BigDecimal("999.99"), product.getPrice());
        assertTrue(product.isActive());
    }

    @Test
    void shouldThrowExceptionWhenProductIdIsNull() {
        assertThrows(IllegalArgumentException.class, () ->
                new Product(
                        null,
                        UUID.randomUUID(),
                        "SKU-001",
                        "Laptop",
                        "Business laptop",
                        new BigDecimal("999.99"),
                        true
                )
        );
    }

    @Test
    void shouldThrowExceptionWhenCompanyIdIsNull() {
        assertThrows(IllegalArgumentException.class, () ->
                new Product(
                        UUID.randomUUID(),
                        null,
                        "SKU-001",
                        "Laptop",
                        "Business laptop",
                        new BigDecimal("999.99"),
                        true
                )
        );
    }

    @Test
    void shouldThrowExceptionWhenSkuIsNull() {
        assertThrows(IllegalArgumentException.class, () ->
                new Product(
                        UUID.randomUUID(),
                        UUID.randomUUID(),
                        null,
                        "Laptop",
                        "Business laptop",
                        new BigDecimal("999.99"),
                        true
                )
        );
    }

    @Test
    void shouldThrowExceptionWhenSkuIsBlank() {
        assertThrows(IllegalArgumentException.class, () ->
                new Product(
                        UUID.randomUUID(),
                        UUID.randomUUID(),
                        "   ",
                        "Laptop",
                        "Business laptop",
                        new BigDecimal("999.99"),
                        true
                )
        );
    }

    @Test
    void shouldThrowExceptionWhenProductNameIsNull() {
        assertThrows(IllegalArgumentException.class, () ->
                new Product(
                        UUID.randomUUID(),
                        UUID.randomUUID(),
                        "SKU-001",
                        null,
                        "Business laptop",
                        new BigDecimal("999.99"),
                        true
                )
        );
    }

    @Test
    void shouldThrowExceptionWhenProductNameIsBlank() {
        assertThrows(IllegalArgumentException.class, () ->
                new Product(
                        UUID.randomUUID(),
                        UUID.randomUUID(),
                        "SKU-001",
                        "   ",
                        "Business laptop",
                        new BigDecimal("999.99"),
                        true
                )
        );
    }

    @Test
    void shouldThrowExceptionWhenPriceIsNull() {
        assertThrows(IllegalArgumentException.class, () ->
                new Product(
                        UUID.randomUUID(),
                        UUID.randomUUID(),
                        "SKU-001",
                        "Laptop",
                        "Business laptop",
                        null,
                        true
                )
        );
    }

    @Test
    void shouldThrowExceptionWhenPriceIsNegative() {
        assertThrows(IllegalArgumentException.class, () ->
                new Product(
                        UUID.randomUUID(),
                        UUID.randomUUID(),
                        "SKU-001",
                        "Laptop",
                        "Business laptop",
                        new BigDecimal("-10.00"),
                        true
                )
        );
    }

    @Test
    void shouldUpdateProductWhenDataIsValid() {
        Product product = new Product(
                UUID.randomUUID(),
                UUID.randomUUID(),
                "SKU-001",
                "Laptop",
                "Old description",
                new BigDecimal("999.99"),
                true
        );

        product.update(
                "Gaming Laptop",
                "Updated description",
                new BigDecimal("1299.99")
        );

        assertEquals("Gaming Laptop", product.getName());
        assertEquals("Updated description", product.getDescription());
        assertEquals(new BigDecimal("1299.99"), product.getPrice());
    }

    @Test
    void shouldThrowExceptionWhenUpdatingProductWithNullName() {
        Product product = new Product(
                UUID.randomUUID(),
                UUID.randomUUID(),
                "SKU-001",
                "Laptop",
                "Business laptop",
                new BigDecimal("999.99"),
                true
        );

        assertThrows(IllegalArgumentException.class, () ->
                product.update(null, "Updated description", new BigDecimal("1299.99"))
        );
    }

    @Test
    void shouldThrowExceptionWhenUpdatingProductWithNegativePrice() {
        Product product = new Product(
                UUID.randomUUID(),
                UUID.randomUUID(),
                "SKU-001",
                "Laptop",
                "Business laptop",
                new BigDecimal("999.99"),
                true
        );

        assertThrows(IllegalArgumentException.class, () ->
                product.update("Gaming Laptop", "Updated description", new BigDecimal("-10.00"))
        );
    }

    @Test
    void shouldDeactivateProduct() {
        Product product = new Product(
                UUID.randomUUID(),
                UUID.randomUUID(),
                "SKU-001",
                "Laptop",
                "Business laptop",
                new BigDecimal("999.99"),
                true
        );

        product.deactivate();

        assertFalse(product.isActive());
    }

    @Test
    void shouldCreateProductWhenDescriptionIsNull() {
        Product product = new Product(
                UUID.randomUUID(),
                UUID.randomUUID(),
                "SKU-002",
                "Mouse",
                null,
                new BigDecimal("25.99"),
                true
        );

        assertNull(product.getDescription());
    }

    @Test
    void shouldCreateProductWithCategory() {
        UUID categoryId = UUID.randomUUID();

        Product product = new Product(
                UUID.randomUUID(),
                UUID.randomUUID(),
                "SKU-003",
                "Laptop",
                "Business laptop",
                new BigDecimal("999.99"),
                categoryId,
                true
        );

        assertEquals(categoryId, product.getCategoryId());
    }

    @Test
    void shouldUpdateProductCategory() {
        UUID categoryId = UUID.randomUUID();

        Product product = new Product(
                UUID.randomUUID(),
                UUID.randomUUID(),
                "SKU-004",
                "Laptop",
                "Business laptop",
                new BigDecimal("999.99"),
                true
        );

        product.update(
                "Gaming Laptop",
                "Updated description",
                new BigDecimal("1299.99"),
                categoryId
        );

        assertEquals(categoryId, product.getCategoryId());
    }

    @Test
    void shouldRemoveProductCategoryWhenUpdatingWithNullCategory() {
        Product product = new Product(
                UUID.randomUUID(),
                UUID.randomUUID(),
                "SKU-005",
                "Laptop",
                "Business laptop",
                new BigDecimal("999.99"),
                UUID.randomUUID(),
                true
        );

        product.update(
                "Gaming Laptop",
                "Updated description",
                new BigDecimal("1299.99"),
                null
        );

        assertNull(product.getCategoryId());
    }
}
