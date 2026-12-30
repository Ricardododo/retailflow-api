package com.retailflow.domain.model;

import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class InventoryTest {

    @Test
    void shouldCreateInventoryWhenDataIsValid() {
        UUID id = UUID.randomUUID();
        UUID companyId = UUID.randomUUID();
        UUID productId = UUID.randomUUID();

        Inventory inventory = new Inventory(id, companyId, productId, 25);

        assertEquals(id, inventory.getId());
        assertEquals(companyId, inventory.getCompanyId());
        assertEquals(productId, inventory.getProductId());
        assertEquals(25, inventory.getQuantity());
    }

    @Test
    void shouldCreateInventoryWithZeroQuantity() {
        Inventory inventory = new Inventory(
                UUID.randomUUID(),
                UUID.randomUUID(),
                UUID.randomUUID(),
                0
        );

        assertEquals(0, inventory.getQuantity());
    }

    @Test
    void shouldThrowExceptionWhenIdIsNull() {
        assertThrows(IllegalArgumentException.class, () ->
                new Inventory(null, UUID.randomUUID(), UUID.randomUUID(), 10)
        );
    }

    @Test
    void shouldThrowExceptionWhenCompanyIdIsNull() {
        assertThrows(IllegalArgumentException.class, () ->
                new Inventory(UUID.randomUUID(), null, UUID.randomUUID(), 10)
        );
    }

    @Test
    void shouldThrowExceptionWhenProductIdIsNull() {
        assertThrows(IllegalArgumentException.class, () ->
                new Inventory(UUID.randomUUID(), UUID.randomUUID(), null, 10)
        );
    }

    @Test
    void shouldThrowExceptionWhenQuantityIsNegative() {
        assertThrows(IllegalArgumentException.class, () ->
                new Inventory(UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(), -1)
        );
    }

    @Test
    void shouldIncreaseQuantity() {
        Inventory inventory = new Inventory(
                UUID.randomUUID(),
                UUID.randomUUID(),
                UUID.randomUUID(),
                10
        );

        inventory.increase(5);

        assertEquals(15, inventory.getQuantity());
    }

    @Test
    void shouldThrowExceptionWhenIncreaseQuantityIsZero() {
        Inventory inventory = new Inventory(
                UUID.randomUUID(),
                UUID.randomUUID(),
                UUID.randomUUID(),
                10
        );

        assertThrows(IllegalArgumentException.class, () -> inventory.increase(0));
        assertEquals(10, inventory.getQuantity());
    }

    @Test
    void shouldThrowExceptionWhenIncreaseQuantityIsNegative() {
        Inventory inventory = new Inventory(
                UUID.randomUUID(),
                UUID.randomUUID(),
                UUID.randomUUID(),
                10
        );

        assertThrows(IllegalArgumentException.class, () -> inventory.increase(-5));
        assertEquals(10, inventory.getQuantity());
    }

    @Test
    void shouldDecreaseQuantity() {
        Inventory inventory = new Inventory(
                UUID.randomUUID(),
                UUID.randomUUID(),
                UUID.randomUUID(),
                10
        );

        inventory.decrease(4);

        assertEquals(6, inventory.getQuantity());
    }

    @Test
    void shouldAllowDecreasingAllAvailableStock() {
        Inventory inventory = new Inventory(
                UUID.randomUUID(),
                UUID.randomUUID(),
                UUID.randomUUID(),
                10
        );

        inventory.decrease(10);

        assertEquals(0, inventory.getQuantity());
    }

    @Test
    void shouldThrowExceptionWhenDecreaseQuantityIsZero() {
        Inventory inventory = new Inventory(
                UUID.randomUUID(),
                UUID.randomUUID(),
                UUID.randomUUID(),
                10
        );

        assertThrows(IllegalArgumentException.class, () -> inventory.decrease(0));
        assertEquals(10, inventory.getQuantity());
    }

    @Test
    void shouldThrowExceptionWhenDecreaseQuantityIsNegative() {
        Inventory inventory = new Inventory(
                UUID.randomUUID(),
                UUID.randomUUID(),
                UUID.randomUUID(),
                10
        );

        assertThrows(IllegalArgumentException.class, () -> inventory.decrease(-1));
        assertEquals(10, inventory.getQuantity());
    }

    @Test
    void shouldRejectDecreaseGreaterThanAvailableStock() {
        Inventory inventory = new Inventory(
                UUID.randomUUID(),
                UUID.randomUUID(),
                UUID.randomUUID(),
                10
        );

        assertThrows(IllegalArgumentException.class, () -> inventory.decrease(11));
        assertEquals(10, inventory.getQuantity());
    }

    @Test
    void shouldAdjustQuantityWithPositiveChange() {
        Inventory inventory = new Inventory(
                UUID.randomUUID(),
                UUID.randomUUID(),
                UUID.randomUUID(),
                10
        );

        inventory.adjust(3);

        assertEquals(13, inventory.getQuantity());
    }

    @Test
    void shouldAdjustQuantityWithNegativeChange() {
        Inventory inventory = new Inventory(
                UUID.randomUUID(),
                UUID.randomUUID(),
                UUID.randomUUID(),
                10
        );

        inventory.adjust(-4);

        assertEquals(6, inventory.getQuantity());
    }

    @Test
    void shouldAllowAdjustmentToZeroStock() {
        Inventory inventory = new Inventory(
                UUID.randomUUID(),
                UUID.randomUUID(),
                UUID.randomUUID(),
                10
        );

        inventory.adjust(-10);

        assertEquals(0, inventory.getQuantity());
    }

    @Test
    void shouldRejectAdjustmentWithZeroChange() {
        Inventory inventory = new Inventory(
                UUID.randomUUID(),
                UUID.randomUUID(),
                UUID.randomUUID(),
                10
        );

        assertThrows(IllegalArgumentException.class, () -> inventory.adjust(0));
        assertEquals(10, inventory.getQuantity());
    }

    @Test
    void shouldRejectAdjustmentResultingInNegativeStock() {
        Inventory inventory = new Inventory(
                UUID.randomUUID(),
                UUID.randomUUID(),
                UUID.randomUUID(),
                10
        );

        assertThrows(IllegalArgumentException.class, () -> inventory.adjust(-11));
        assertEquals(10, inventory.getQuantity());
    }

    @Test
    void shouldKeepInventoryIdentityImmutable() throws NoSuchFieldException {
        for (String fieldName : new String[]{"id", "companyId", "productId"}) {
            Field field = Inventory.class.getDeclaredField(fieldName);
            assertTrue(Modifier.isFinal(field.getModifiers()), fieldName + " must be final");
        }
    }
}
