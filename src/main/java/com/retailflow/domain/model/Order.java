package com.retailflow.domain.model;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

public class Order {

    private final UUID id;
    private final UUID companyId;
    private final UUID customerId;
    private final List<OrderLine> lines;

    public Order(
            UUID id,
            UUID companyId,
            UUID customerId,
            List<OrderLine> lines
    ) {
        if (id == null) {
            throw new IllegalArgumentException("Order ID cannot be null");
        }
        if (companyId == null) {
            throw new IllegalArgumentException("Company ID cannot be null");
        }
        if (customerId == null) {
            throw new IllegalArgumentException("Customer ID cannot be null");
        }
        if (lines == null || lines.isEmpty()) {
            throw new IllegalArgumentException("Order must contain at least one line");
        }
        for (OrderLine line : lines) {
            if (line == null) {
                throw new IllegalArgumentException("Order line cannot be null");
            }
        }

        this.id = id;
        this.companyId = companyId;
        this.customerId = customerId;
        this.lines = List.copyOf(lines);
    }

    public UUID getId() {
        return id;
    }

    public UUID getCompanyId() {
        return companyId;
    }

    public UUID getCustomerId() {
        return customerId;
    }

    public List<OrderLine> getLines() {
        return lines;
    }

    public BigDecimal getTotalAmount() {
        return lines.stream()
                .map(OrderLine::getLineAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }
}
