package com.retailflow.infrastructure.adapter.out.persistence;

import com.retailflow.domain.model.Inventory;

public class InventoryMapper {

    private InventoryMapper() {
    }

    public static InventoryEntity toEntity(Inventory inventory) {
        return new InventoryEntity(
                inventory.getId(),
                inventory.getCompanyId(),
                inventory.getProductId(),
                inventory.getQuantity()
        );
    }

    public static Inventory toDomain(InventoryEntity entity) {
        return new Inventory(
                entity.getId(),
                entity.getCompanyId(),
                entity.getProductId(),
                entity.getQuantity()
        );
    }
}
