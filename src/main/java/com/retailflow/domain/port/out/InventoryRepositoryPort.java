package com.retailflow.domain.port.out;

import com.retailflow.domain.model.Inventory;
import com.retailflow.domain.model.StockMovement;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface InventoryRepositoryPort {

    Optional<Inventory> findByCompanyIdAndProductId(UUID companyId, UUID productId);

    Optional<Inventory> findByCompanyIdAndProductIdForUpdate(UUID companyId, UUID productId);

    Inventory saveInventory(Inventory inventory);

    StockMovement saveMovement(StockMovement movement);

    List<StockMovement> findMovementsByCompanyIdAndProductId(UUID companyId, UUID productId);
}
