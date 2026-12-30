package com.retailflow.infrastructure.adapter.out.persistence;

import com.retailflow.domain.model.StockMovementType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "stock_movements")
public class StockMovementEntity {

    @Id
    private UUID id;

    @Column(name = "company_id", nullable = false)
    private UUID companyId;

    @Column(name = "product_id", nullable = false)
    private UUID productId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private StockMovementType type;

    @Column(name = "quantity_change", nullable = false)
    private int quantityChange;

    @Column(name = "resulting_stock", nullable = false)
    private int resultingStock;

    @Column(name = "occurred_at", nullable = false)
    private LocalDateTime occurredAt;

    @Column(length = 500)
    private String reason;

    protected StockMovementEntity() {
    }

    public StockMovementEntity(
            UUID id,
            UUID companyId,
            UUID productId,
            StockMovementType type,
            int quantityChange,
            int resultingStock,
            LocalDateTime occurredAt,
            String reason
    ) {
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
