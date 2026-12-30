package com.retailflow.application.service;

import com.retailflow.application.exception.InsufficientStockException;
import com.retailflow.application.exception.InvalidInventoryOperationException;
import com.retailflow.application.exception.InventoryNotFoundException;
import com.retailflow.application.exception.ProductNotFoundException;
import com.retailflow.application.port.in.GetInventoryUseCase;
import com.retailflow.application.port.in.ListStockMovementsUseCase;
import com.retailflow.application.port.in.RegisterInboundStockUseCase;
import com.retailflow.application.port.in.RegisterOutboundStockUseCase;
import com.retailflow.application.port.in.RegisterStockAdjustmentUseCase;
import com.retailflow.application.port.out.ProductRepositoryPort;
import com.retailflow.domain.model.Inventory;
import com.retailflow.domain.model.StockMovement;
import com.retailflow.domain.model.StockMovementType;
import com.retailflow.domain.port.out.InventoryRepositoryPort;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

public class InventoryService implements
        GetInventoryUseCase,
        RegisterInboundStockUseCase,
        RegisterOutboundStockUseCase,
        RegisterStockAdjustmentUseCase,
        ListStockMovementsUseCase {

    private final InventoryRepositoryPort inventoryRepositoryPort;
    private final ProductRepositoryPort productRepositoryPort;

    public InventoryService(
            InventoryRepositoryPort inventoryRepositoryPort,
            ProductRepositoryPort productRepositoryPort
    ) {
        this.inventoryRepositoryPort = inventoryRepositoryPort;
        this.productRepositoryPort = productRepositoryPort;
    }

    @Override
    public Inventory getInventory(UUID companyId, UUID productId) {
        validateIdentifiers(companyId, productId);
        validateProductBelongsToCompany(companyId, productId);

        return inventoryRepositoryPort
                .findByCompanyIdAndProductId(companyId, productId)
                .orElseThrow(() -> new InventoryNotFoundException("Inventory not found"));
    }

    @Override
    @Transactional
    public StockMovement registerInbound(
            UUID companyId,
            UUID productId,
            int quantity,
            String reason
    ) {
        validateIdentifiers(companyId, productId);
        validatePositiveQuantity(quantity);
        validateProductBelongsToCompany(companyId, productId);

        Inventory inventory = inventoryRepositoryPort
                .findByCompanyIdAndProductIdForUpdate(companyId, productId)
                .orElseGet(() -> createEmptyInventory(companyId, productId));

        inventory.increase(quantity);

        Inventory savedInventory = inventoryRepositoryPort.saveInventory(inventory);

        StockMovement movement = new StockMovement(
                UUID.randomUUID(),
                companyId,
                productId,
                StockMovementType.INBOUND,
                quantity,
                savedInventory.getQuantity(),
                LocalDateTime.now(),
                reason
        );

        return inventoryRepositoryPort.saveMovement(movement);
    }

    @Override
    @Transactional
    public StockMovement registerOutbound(
            UUID companyId,
            UUID productId,
            int quantity,
            String reason
    ) {
        validateIdentifiers(companyId, productId);
        validatePositiveQuantity(quantity);
        validateProductBelongsToCompany(companyId, productId);

        Inventory inventory = inventoryRepositoryPort
                .findByCompanyIdAndProductIdForUpdate(companyId, productId)
                .orElseThrow(() -> new InventoryNotFoundException("Inventory not found"));

        if (quantity > inventory.getQuantity()) {
            throw new InsufficientStockException("Insufficient stock for outbound movement");
        }

        inventory.decrease(quantity);

        Inventory savedInventory = inventoryRepositoryPort.saveInventory(inventory);

        StockMovement movement = new StockMovement(
                UUID.randomUUID(),
                companyId,
                productId,
                StockMovementType.OUTBOUND,
                -quantity,
                savedInventory.getQuantity(),
                LocalDateTime.now(),
                reason
        );

        return inventoryRepositoryPort.saveMovement(movement);
    }

    @Override
    @Transactional
    public StockMovement registerStockAdjustment(
            UUID companyId,
            UUID productId,
            int quantityChange,
            String reason
    ) {
        validateIdentifiers(companyId, productId);
        if (quantityChange == 0) {
            throw new InvalidInventoryOperationException("Stock adjustment quantity change cannot be zero");
        }
        validateProductBelongsToCompany(companyId, productId);

        Inventory inventory = inventoryRepositoryPort
                .findByCompanyIdAndProductIdForUpdate(companyId, productId)
                .orElseGet(() -> createEmptyInventory(companyId, productId));

        long resultingQuantity = (long) inventory.getQuantity() + quantityChange;
        if (resultingQuantity < 0) {
            throw new InsufficientStockException("Insufficient stock for adjustment");
        }
        if (resultingQuantity > Integer.MAX_VALUE) {
            throw new InvalidInventoryOperationException("Resulting stock exceeds maximum supported value");
        }

        inventory.adjust(quantityChange);

        Inventory savedInventory = inventoryRepositoryPort.saveInventory(inventory);

        StockMovement movement = new StockMovement(
                UUID.randomUUID(),
                companyId,
                productId,
                StockMovementType.ADJUSTMENT,
                quantityChange,
                savedInventory.getQuantity(),
                LocalDateTime.now(),
                reason
        );

        return inventoryRepositoryPort.saveMovement(movement);
    }

    @Override
    public List<StockMovement> listStockMovements(UUID companyId, UUID productId) {
        validateIdentifiers(companyId, productId);
        validateProductBelongsToCompany(companyId, productId);

        return inventoryRepositoryPort
                .findMovementsByCompanyIdAndProductId(companyId, productId);
    }

    private Inventory createEmptyInventory(UUID companyId, UUID productId) {
        return new Inventory(
                UUID.randomUUID(),
                companyId,
                productId,
                0
        );
    }

    private void validateIdentifiers(UUID companyId, UUID productId) {
        if (companyId == null) {
            throw new InvalidInventoryOperationException("Company ID cannot be null");
        }
        if (productId == null) {
            throw new InvalidInventoryOperationException("Product ID cannot be null");
        }
    }

    private void validatePositiveQuantity(int quantity) {
        if (quantity <= 0) {
            throw new InvalidInventoryOperationException("Stock quantity must be positive");
        }
    }

    private void validateProductBelongsToCompany(UUID companyId, UUID productId) {
        productRepositoryPort.findByCompanyIdAndId(companyId, productId)
                .orElseThrow(() -> new ProductNotFoundException("Product not found"));
    }
}
