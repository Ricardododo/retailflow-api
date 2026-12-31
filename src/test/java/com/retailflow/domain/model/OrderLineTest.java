package com.retailflow.domain.model;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

public class OrderLineTest {

    @Test
    void shouldCreateOrderLineWhenDataIsValid() {
        UUID productId = UUID.randomUUID();

        OrderLine line = new OrderLine(
                productId,
                3,
                new BigDecimal("19.99")
        );

        assertEquals(productId, line.getProductId());
        assertEquals(3, line.getQuantity());
        assertEquals(new BigDecimal("19.99"), line.getUnitPrice());
        assertEquals(new BigDecimal("59.97"), line.getLineAmount());
    }

    @Test
    void shouldCalculateLineAmountWhenUnitPriceIsZero() {
        OrderLine line = new OrderLine(
                UUID.randomUUID(),
                5,
                new BigDecimal("0.00")
        );

        assertEquals(new BigDecimal("0.00"), line.getLineAmount());
    }

    @Test
    void shouldRejectOrderLineWhenProductIdIsNull() {
        assertThrows(IllegalArgumentException.class, () ->
                new OrderLine(null, 1, new BigDecimal("10.00"))
        );
    }

    @Test
    void shouldRejectOrderLineWhenQuantityIsZero() {
        assertThrows(IllegalArgumentException.class, () ->
                new OrderLine(UUID.randomUUID(), 0, new BigDecimal("10.00"))
        );
    }

    @Test
    void shouldRejectOrderLineWhenQuantityIsNegative() {
        assertThrows(IllegalArgumentException.class, () ->
                new OrderLine(UUID.randomUUID(), -1, new BigDecimal("10.00"))
        );
    }

    @Test
    void shouldRejectOrderLineWhenUnitPriceIsNull() {
        assertThrows(IllegalArgumentException.class, () ->
                new OrderLine(UUID.randomUUID(), 1, null)
        );
    }

    @Test
    void shouldRejectOrderLineWhenUnitPriceIsNegative() {
        assertThrows(IllegalArgumentException.class, () ->
                new OrderLine(UUID.randomUUID(), 1, new BigDecimal("-0.01"))
        );
    }
}
