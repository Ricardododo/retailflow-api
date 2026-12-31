package com.retailflow.domain.model;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

public class OrderTest {

    @Test
    void shouldCreateOrderWhenDataIsValid() {
        UUID id = UUID.randomUUID();
        UUID companyId = UUID.randomUUID();
        UUID customerId = UUID.randomUUID();
        OrderLine firstLine = new OrderLine(
                UUID.randomUUID(),
                3,
                new BigDecimal("19.99")
        );
        OrderLine secondLine = new OrderLine(
                UUID.randomUUID(),
                2,
                new BigDecimal("5.50")
        );

        Order order = new Order(id, companyId, customerId, List.of(firstLine, secondLine));

        assertEquals(id, order.getId());
        assertEquals(companyId, order.getCompanyId());
        assertEquals(customerId, order.getCustomerId());
        assertEquals(List.of(firstLine, secondLine), order.getLines());
        assertEquals(new BigDecimal("70.97"), order.getTotalAmount());
    }

    @Test
    void shouldCalculateTotalAmountWhenOrderHasSingleLine() {
        OrderLine line = new OrderLine(
                UUID.randomUUID(),
                4,
                new BigDecimal("12.50")
        );

        Order order = new Order(
                UUID.randomUUID(),
                UUID.randomUUID(),
                UUID.randomUUID(),
                List.of(line)
        );

        assertEquals(new BigDecimal("50.00"), order.getTotalAmount());
    }

    @Test
    void shouldKeepOrderLinesImmutable() {
        OrderLine line = new OrderLine(
                UUID.randomUUID(),
                1,
                new BigDecimal("10.00")
        );
        List<OrderLine> mutableLines = new ArrayList<>();
        mutableLines.add(line);

        Order order = new Order(
                UUID.randomUUID(),
                UUID.randomUUID(),
                UUID.randomUUID(),
                mutableLines
        );
        mutableLines.clear();

        assertEquals(List.of(line), order.getLines());
        assertThrows(UnsupportedOperationException.class, () ->
                order.getLines().add(new OrderLine(UUID.randomUUID(), 1, new BigDecimal("1.00")))
        );
    }

    @Test
    void shouldRejectOrderWhenIdIsNull() {
        assertThrows(IllegalArgumentException.class, () ->
                new Order(
                        null,
                        UUID.randomUUID(),
                        UUID.randomUUID(),
                        List.of(new OrderLine(UUID.randomUUID(), 1, new BigDecimal("10.00")))
                )
        );
    }

    @Test
    void shouldRejectOrderWhenCompanyIdIsNull() {
        assertThrows(IllegalArgumentException.class, () ->
                new Order(
                        UUID.randomUUID(),
                        null,
                        UUID.randomUUID(),
                        List.of(new OrderLine(UUID.randomUUID(), 1, new BigDecimal("10.00")))
                )
        );
    }

    @Test
    void shouldRejectOrderWhenCustomerIdIsNull() {
        assertThrows(IllegalArgumentException.class, () ->
                new Order(
                        UUID.randomUUID(),
                        UUID.randomUUID(),
                        null,
                        List.of(new OrderLine(UUID.randomUUID(), 1, new BigDecimal("10.00")))
                )
        );
    }

    @Test
    void shouldRejectOrderWhenLinesAreNull() {
        assertThrows(IllegalArgumentException.class, () ->
                new Order(
                        UUID.randomUUID(),
                        UUID.randomUUID(),
                        UUID.randomUUID(),
                        null
                )
        );
    }

    @Test
    void shouldRejectOrderWhenLinesAreEmpty() {
        assertThrows(IllegalArgumentException.class, () ->
                new Order(
                        UUID.randomUUID(),
                        UUID.randomUUID(),
                        UUID.randomUUID(),
                        List.of()
                )
        );
    }

    @Test
    void shouldRejectOrderWhenLinesContainNullElement() {
        List<OrderLine> lines = new ArrayList<>();
        lines.add(new OrderLine(UUID.randomUUID(), 1, new BigDecimal("10.00")));
        lines.add(null);

        assertThrows(IllegalArgumentException.class, () ->
                new Order(
                        UUID.randomUUID(),
                        UUID.randomUUID(),
                        UUID.randomUUID(),
                        lines
                )
        );
    }
}
