package com.retailflow.domain.model;

import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.time.LocalDateTime;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class StockMovementTest {

    @Test
    void shouldCreateValidInboundMovement() {
        UUID id = UUID.randomUUID();
        UUID companyId = UUID.randomUUID();
        UUID productId = UUID.randomUUID();
        LocalDateTime occurredAt = LocalDateTime.of(2026, 12, 30, 10, 0);

        StockMovement movement = new StockMovement(
                id,
                companyId,
                productId,
                StockMovementType.INBOUND,
                10,
                15,
                occurredAt,
                "Supplier delivery"
        );

        assertEquals(id, movement.getId());
        assertEquals(companyId, movement.getCompanyId());
        assertEquals(productId, movement.getProductId());
        assertEquals(StockMovementType.INBOUND, movement.getType());
        assertEquals(10, movement.getQuantityChange());
        assertEquals(15, movement.getResultingStock());
        assertEquals(occurredAt, movement.getOccurredAt());
        assertEquals("Supplier delivery", movement.getReason());
    }

    @Test
    void shouldCreateValidOutboundMovement() {
        StockMovement movement = new StockMovement(
                UUID.randomUUID(),
                UUID.randomUUID(),
                UUID.randomUUID(),
                StockMovementType.OUTBOUND,
                -4,
                6,
                LocalDateTime.of(2026, 12, 30, 11, 0),
                "Customer order"
        );

        assertEquals(StockMovementType.OUTBOUND, movement.getType());
        assertEquals(-4, movement.getQuantityChange());
        assertEquals(6, movement.getResultingStock());
    }

    @Test
    void shouldCreateValidPositiveAdjustmentMovement() {
        StockMovement movement = new StockMovement(
                UUID.randomUUID(),
                UUID.randomUUID(),
                UUID.randomUUID(),
                StockMovementType.ADJUSTMENT,
                3,
                8,
                LocalDateTime.of(2026, 12, 30, 12, 0),
                "Inventory count correction"
        );

        assertEquals(StockMovementType.ADJUSTMENT, movement.getType());
        assertEquals(3, movement.getQuantityChange());
        assertEquals(8, movement.getResultingStock());
    }

    @Test
    void shouldCreateValidNegativeAdjustmentMovement() {
        StockMovement movement = new StockMovement(
                UUID.randomUUID(),
                UUID.randomUUID(),
                UUID.randomUUID(),
                StockMovementType.ADJUSTMENT,
                -2,
                5,
                LocalDateTime.of(2026, 12, 30, 12, 30),
                null
        );

        assertEquals(StockMovementType.ADJUSTMENT, movement.getType());
        assertEquals(-2, movement.getQuantityChange());
        assertEquals(5, movement.getResultingStock());
        assertNull(movement.getReason());
    }

    @Test
    void shouldThrowExceptionWhenIdIsNull() {
        assertThrows(IllegalArgumentException.class, () ->
                createMovement(null, UUID.randomUUID(), UUID.randomUUID(),
                        StockMovementType.INBOUND, 5, 5)
        );
    }

    @Test
    void shouldThrowExceptionWhenCompanyIdIsNull() {
        assertThrows(IllegalArgumentException.class, () ->
                createMovement(UUID.randomUUID(), null, UUID.randomUUID(),
                        StockMovementType.INBOUND, 5, 5)
        );
    }

    @Test
    void shouldThrowExceptionWhenProductIdIsNull() {
        assertThrows(IllegalArgumentException.class, () ->
                createMovement(UUID.randomUUID(), UUID.randomUUID(), null,
                        StockMovementType.INBOUND, 5, 5)
        );
    }

    @Test
    void shouldThrowExceptionWhenTypeIsNull() {
        assertThrows(IllegalArgumentException.class, () ->
                createMovement(UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(),
                        null, 5, 5)
        );
    }

    @Test
    void shouldThrowExceptionWhenOccurredAtIsNull() {
        assertThrows(IllegalArgumentException.class, () ->
                new StockMovement(
                        UUID.randomUUID(),
                        UUID.randomUUID(),
                        UUID.randomUUID(),
                        StockMovementType.INBOUND,
                        5,
                        5,
                        null,
                        null
                )
        );
    }

    @Test
    void shouldRejectZeroQuantityChange() {
        assertThrows(IllegalArgumentException.class, () ->
                createMovement(UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(),
                        StockMovementType.ADJUSTMENT, 0, 5)
        );
    }

    @Test
    void shouldRejectNegativeInboundQuantityChange() {
        assertThrows(IllegalArgumentException.class, () ->
                createMovement(UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(),
                        StockMovementType.INBOUND, -1, 5)
        );
    }

    @Test
    void shouldRejectPositiveOutboundQuantityChange() {
        assertThrows(IllegalArgumentException.class, () ->
                createMovement(UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(),
                        StockMovementType.OUTBOUND, 1, 5)
        );
    }

    @Test
    void shouldRejectNegativeResultingStock() {
        assertThrows(IllegalArgumentException.class, () ->
                createMovement(UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(),
                        StockMovementType.OUTBOUND, -5, -1)
        );
    }

    @Test
    void shouldBeImmutable() {
        assertTrue(Modifier.isFinal(StockMovement.class.getModifiers()));

        for (Field field : StockMovement.class.getDeclaredFields()) {
            assertTrue(Modifier.isFinal(field.getModifiers()), field.getName() + " must be final");
        }
    }

    private StockMovement createMovement(
            UUID id,
            UUID companyId,
            UUID productId,
            StockMovementType type,
            int quantityChange,
            int resultingStock
    ) {
        return new StockMovement(
                id,
                companyId,
                productId,
                type,
                quantityChange,
                resultingStock,
                LocalDateTime.of(2026, 12, 30, 10, 0),
                "Test movement"
        );
    }
}
