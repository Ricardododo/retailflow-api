package com.retailflow.infrastructure.adapter.out.persistence;

import com.retailflow.domain.model.Inventory;
import com.retailflow.domain.model.StockMovement;
import com.retailflow.domain.port.out.InventoryRepositoryPort;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public class InventoryPersistenceAdapter implements InventoryRepositoryPort {

    private final InventoryJpaRepository inventoryJpaRepository;
    private final StockMovementJpaRepository stockMovementJpaRepository;

    public InventoryPersistenceAdapter(
            InventoryJpaRepository inventoryJpaRepository,
            StockMovementJpaRepository stockMovementJpaRepository
    ) {
        this.inventoryJpaRepository = inventoryJpaRepository;
        this.stockMovementJpaRepository = stockMovementJpaRepository;
    }

    @Override
    public Optional<Inventory> findByCompanyIdAndProductId(UUID companyId, UUID productId) {
        return inventoryJpaRepository
                .findByCompanyIdAndProductId(companyId, productId)
                .map(InventoryMapper::toDomain);
    }

    @Override
    public Optional<Inventory> findByCompanyIdAndProductIdForUpdate(UUID companyId, UUID productId) {
        return inventoryJpaRepository
                .findByCompanyIdAndProductIdForUpdate(companyId, productId)
                .map(InventoryMapper::toDomain);
    }

    @Override
    public Inventory saveInventory(Inventory inventory) {
        InventoryEntity entity = InventoryMapper.toEntity(inventory);
        InventoryEntity savedEntity = inventoryJpaRepository.save(entity);
        return InventoryMapper.toDomain(savedEntity);
    }

    @Override
    public StockMovement saveMovement(StockMovement movement) {
        StockMovementEntity entity = StockMovementMapper.toEntity(movement);
        StockMovementEntity savedEntity = stockMovementJpaRepository.save(entity);
        return StockMovementMapper.toDomain(savedEntity);
    }

    @Override
    public List<StockMovement> findMovementsByCompanyIdAndProductId(
            UUID companyId,
            UUID productId
    ) {
        return stockMovementJpaRepository
                .findByCompanyIdAndProductIdOrderByOccurredAtAsc(companyId, productId)
                .stream()
                .map(StockMovementMapper::toDomain)
                .toList();
    }
}
