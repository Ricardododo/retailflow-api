package com.retailflow.infrastructure.adapter.out.persistence;

import com.retailflow.domain.model.StockMovement;

public class StockMovementMapper {

    private StockMovementMapper() {
    }

    public static StockMovementEntity toEntity(StockMovement movement) {
        return new StockMovementEntity(
                movement.getId(),
                movement.getCompanyId(),
                movement.getProductId(),
                movement.getType(),
                movement.getQuantityChange(),
                movement.getResultingStock(),
                movement.getOccurredAt(),
                movement.getReason()
        );
    }

    public static StockMovement toDomain(StockMovementEntity entity) {
        return new StockMovement(
                entity.getId(),
                entity.getCompanyId(),
                entity.getProductId(),
                entity.getType(),
                entity.getQuantityChange(),
                entity.getResultingStock(),
                entity.getOccurredAt(),
                entity.getReason()
        );
    }
}
