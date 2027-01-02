package com.retailflow.infrastructure.adapter.in.web.dto;

import com.retailflow.domain.model.Inventory;
import com.retailflow.domain.model.StockMovement;

import java.time.ZoneId;
import java.util.List;

public class InventoryWebMapper {

    private InventoryWebMapper() {
    }

    public static InventoryResponse toInventoryResponse(Inventory inventory) {
        return new InventoryResponse(
                inventory.getId(),
                inventory.getCompanyId(),
                inventory.getProductId(),
                inventory.getQuantity()
        );
    }

    public static StockMovementResponse toStockMovementResponse(StockMovement movement) {
        return new StockMovementResponse(
                movement.getId(),
                movement.getCompanyId(),
                movement.getProductId(),
                movement.getType().name(),
                movement.getQuantityChange(),
                movement.getResultingStock(),
                movement.getOccurredAt()
                        .atZone(ZoneId.systemDefault())
                        .toInstant(),
                movement.getReason()
        );
    }

    public static StockMovementListResponse toStockMovementListResponse(
            List<StockMovement> movements
    ) {
        List<StockMovementResponse> responses = movements.stream()
                .map(InventoryWebMapper::toStockMovementResponse)
                .toList();

        return new StockMovementListResponse(responses);
    }
}
