package com.retailflow.domain.model;

import java.time.LocalDateTime;
import java.util.UUID;

public final class StockMovement {

    private final UUID id;
    private final UUID companyId;
    private final UUID productId;
    private final StockMovementType type;
    private final int quantityChange;
    private final int resultingStock;
    private final LocalDateTime occurredAt;
    private final String reason;

    public StockMovement(
            UUID id,
            UUID companyId,
            UUID productId,
            StockMovementType type,
            int quantityChange,
            int resultingStock,
            LocalDateTime occurredAt,
            String reason
    ) {
        if (id == null) {
            throw new IllegalArgumentException("Stock movement ID cannot be null");
        }
        if (companyId == null) {
            throw new IllegalArgumentException("Company ID cannot be null");
        }
        if (productId == null) {
            throw new IllegalArgumentException("Product ID cannot be null");
        }
        if (type == null) {
            throw new IllegalArgumentException("Stock movement type cannot be null");
        }
        if (quantityChange == 0) {
            throw new IllegalArgumentException("Stock movement quantity change cannot be zero");
        }
        if (type == StockMovementType.INBOUND && quantityChange < 0) {
            throw new IllegalArgumentException("Inbound quantity change must be positive");
        }
        if (type == StockMovementType.OUTBOUND && quantityChange > 0) {
            throw new IllegalArgumentException("Outbound quantity change must be negative");
        }
        if (resultingStock < 0) {
            throw new IllegalArgumentException("Resulting stock cannot be negative");
        }
        if (occurredAt == null) {
            throw new IllegalArgumentException("Stock movement date cannot be null");
        }

        this.id = id;
        this.companyId = companyId;
        this.productId = productId;
        this.type = type;
        this.quantityChange = quantityChange;
        this.resultingStock = resultingStock;
        this.occurredAt = occurredAt;
        this.reason = reason;
    }

    public UUID getId() {
        return id;
    }

    public UUID getCompanyId() {
        return companyId;
    }

    public UUID getProductId() {
        return productId;
    }

    public StockMovementType getType() {
        return type;
    }

    public int getQuantityChange() {
        return quantityChange;
    }

    public int getResultingStock() {
        return resultingStock;
    }

    public LocalDateTime getOccurredAt() {
        return occurredAt;
    }

    public String getReason() {
        return reason;
    }
}
