package com.retailflow.domain.model;

import java.math.BigDecimal;
import java.util.UUID;

public class OrderLine {

    private final UUID productId;
    private final int quantity;
    private final BigDecimal unitPrice;

    public OrderLine(
            UUID productId,
            int quantity,
            BigDecimal unitPrice
    ) {
        if (productId == null) {
            throw new IllegalArgumentException("Product ID cannot be null");
        }
        if (quantity <= 0) {
            throw new IllegalArgumentException("Order line quantity must be positive");
        }
        if (unitPrice == null) {
            throw new IllegalArgumentException("Order line unit price cannot be null");
        }
        if (unitPrice.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException("Order line unit price cannot be negative");
        }

        this.productId = productId;
        this.quantity = quantity;
        this.unitPrice = unitPrice;
    }

    public UUID getProductId() {
        return productId;
    }

    public int getQuantity() {
        return quantity;
    }

    public BigDecimal getUnitPrice() {
        return unitPrice;
    }

    public BigDecimal getLineAmount() {
        return unitPrice.multiply(BigDecimal.valueOf(quantity));
    }
}
