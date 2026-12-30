package com.retailflow.infrastructure.adapter.out.persistence;

import com.retailflow.application.port.out.ProductRepositoryPort;
import com.retailflow.domain.model.Inventory;
import com.retailflow.domain.model.Product;
import com.retailflow.domain.model.StockMovement;
import com.retailflow.domain.model.StockMovementType;
import com.retailflow.domain.port.out.InventoryRepositoryPort;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
@Transactional
public class InventoryPersistenceAdapterTest {

    @Autowired
    private InventoryRepositoryPort inventoryRepositoryPort;

    @Autowired
    private ProductRepositoryPort productRepositoryPort;

    @Autowired
    private InventoryJpaRepository inventoryJpaRepository;

    @Autowired
    private StockMovementJpaRepository stockMovementJpaRepository;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    void shouldHaveAppliedInventoryFlywayMigration() {
        Integer appliedMigrations = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM flyway_schema_history WHERE version = '4' AND success = true",
                Integer.class
        );

        assertEquals(1, appliedMigrations);
    }

    @Test
    void shouldSaveAndRetrieveInventory() {
        UUID companyId = UUID.randomUUID();
        UUID productId = UUID.randomUUID();
        UUID inventoryId = UUID.randomUUID();
        createProduct(companyId, productId);

        Inventory inventory = new Inventory(
                inventoryId,
                companyId,
                productId,
                15
        );

        inventoryRepositoryPort.saveInventory(inventory);

        Inventory retrieved = inventoryRepositoryPort
                .findByCompanyIdAndProductId(companyId, productId)
                .orElseThrow();

        assertEquals(inventoryId, retrieved.getId());
        assertEquals(companyId, retrieved.getCompanyId());
        assertEquals(productId, retrieved.getProductId());
        assertEquals(15, retrieved.getQuantity());
    }

    @Test
    void shouldUpdateInventoryQuantity() {
        UUID companyId = UUID.randomUUID();
        UUID productId = UUID.randomUUID();
        createProduct(companyId, productId);

        Inventory inventory = new Inventory(
                UUID.randomUUID(),
                companyId,
                productId,
                10
        );
        inventoryRepositoryPort.saveInventory(inventory);

        inventory.increase(5);
        inventoryRepositoryPort.saveInventory(inventory);

        Inventory retrieved = inventoryRepositoryPort
                .findByCompanyIdAndProductId(companyId, productId)
                .orElseThrow();

        assertEquals(15, retrieved.getQuantity());
    }

    @Test
    void shouldNotRetrieveInventoryFromAnotherCompany() {
        UUID companyId = UUID.randomUUID();
        UUID anotherCompanyId = UUID.randomUUID();
        UUID productId = UUID.randomUUID();
        createProduct(companyId, productId);
        inventoryRepositoryPort.saveInventory(new Inventory(
                UUID.randomUUID(),
                companyId,
                productId,
                15
        ));

        assertTrue(inventoryRepositoryPort
                .findByCompanyIdAndProductId(anotherCompanyId, productId)
                .isEmpty());
    }

    @Test
    void shouldEnforceUniqueInventoryPerCompanyAndProduct() {
        UUID companyId = UUID.randomUUID();
        UUID productId = UUID.randomUUID();
        createProduct(companyId, productId);

        inventoryJpaRepository.saveAndFlush(new InventoryEntity(
                UUID.randomUUID(),
                companyId,
                productId,
                5
        ));

        assertThrows(DataIntegrityViolationException.class, () ->
                inventoryJpaRepository.saveAndFlush(new InventoryEntity(
                        UUID.randomUUID(),
                        companyId,
                        productId,
                        8
                ))
        );
    }

    @Test
    void shouldRejectNegativeInventoryQuantityInDatabase() {
        UUID companyId = UUID.randomUUID();
        UUID productId = UUID.randomUUID();
        createProduct(companyId, productId);

        assertThrows(DataIntegrityViolationException.class, () ->
                inventoryJpaRepository.saveAndFlush(new InventoryEntity(
                        UUID.randomUUID(),
                        companyId,
                        productId,
                        -1
                ))
        );
    }

    @Test
    void shouldEnforceInventoryProductBelongsToSameCompany() {
        UUID companyId = UUID.randomUUID();
        UUID anotherCompanyId = UUID.randomUUID();
        UUID productId = UUID.randomUUID();
        createProduct(companyId, productId);

        assertThrows(DataIntegrityViolationException.class, () ->
                inventoryJpaRepository.saveAndFlush(new InventoryEntity(
                        UUID.randomUUID(),
                        anotherCompanyId,
                        productId,
                        5
                ))
        );
    }

    @Test
    void shouldSaveAndRetrieveStockMovement() {
        UUID companyId = UUID.randomUUID();
        UUID productId = UUID.randomUUID();
        UUID movementId = UUID.randomUUID();
        LocalDateTime occurredAt = LocalDateTime.of(2026, 12, 30, 10, 0);
        createProduct(companyId, productId);

        StockMovement movement = new StockMovement(
                movementId,
                companyId,
                productId,
                StockMovementType.INBOUND,
                5,
                5,
                occurredAt,
                "Initial stock"
        );

        inventoryRepositoryPort.saveMovement(movement);

        List<StockMovement> movements = inventoryRepositoryPort
                .findMovementsByCompanyIdAndProductId(companyId, productId);

        assertEquals(1, movements.size());
        StockMovement retrieved = movements.getFirst();
        assertEquals(movementId, retrieved.getId());
        assertEquals(companyId, retrieved.getCompanyId());
        assertEquals(productId, retrieved.getProductId());
        assertEquals(StockMovementType.INBOUND, retrieved.getType());
        assertEquals(5, retrieved.getQuantityChange());
        assertEquals(5, retrieved.getResultingStock());
        assertEquals(occurredAt, retrieved.getOccurredAt());
        assertEquals("Initial stock", retrieved.getReason());
    }

    @Test
    void shouldAllowStockMovementWithoutReason() {
        UUID companyId = UUID.randomUUID();
        UUID productId = UUID.randomUUID();
        createProduct(companyId, productId);

        inventoryRepositoryPort.saveMovement(new StockMovement(
                UUID.randomUUID(),
                companyId,
                productId,
                StockMovementType.ADJUSTMENT,
                2,
                2,
                LocalDateTime.of(2026, 12, 30, 10, 0),
                null
        ));

        List<StockMovement> movements = inventoryRepositoryPort
                .findMovementsByCompanyIdAndProductId(companyId, productId);

        assertEquals(1, movements.size());
        assertNull(movements.getFirst().getReason());
    }

    @Test
    void shouldListStockMovementsChronologicallyAndIsolatedByCompanyAndProduct() {
        UUID companyId = UUID.randomUUID();
        UUID anotherCompanyId = UUID.randomUUID();
        UUID productId = UUID.randomUUID();
        UUID anotherProductId = UUID.randomUUID();
        createProduct(companyId, productId);
        createProduct(anotherCompanyId, anotherProductId);

        StockMovement second = movementAt(
                companyId,
                productId,
                LocalDateTime.of(2026, 12, 30, 11, 0)
        );
        StockMovement first = movementAt(
                companyId,
                productId,
                LocalDateTime.of(2026, 12, 30, 10, 0)
        );
        StockMovement third = movementAt(
                companyId,
                productId,
                LocalDateTime.of(2026, 12, 30, 12, 0)
        );
        StockMovement otherCompany = movementAt(
                anotherCompanyId,
                anotherProductId,
                LocalDateTime.of(2026, 12, 30, 9, 0)
        );

        inventoryRepositoryPort.saveMovement(second);
        inventoryRepositoryPort.saveMovement(first);
        inventoryRepositoryPort.saveMovement(third);
        inventoryRepositoryPort.saveMovement(otherCompany);

        List<StockMovement> result = inventoryRepositoryPort
                .findMovementsByCompanyIdAndProductId(companyId, productId);

        assertEquals(3, result.size());
        assertEquals(first.getId(), result.get(0).getId());
        assertEquals(second.getId(), result.get(1).getId());
        assertEquals(third.getId(), result.get(2).getId());

        assertTrue(inventoryRepositoryPort
                .findMovementsByCompanyIdAndProductId(anotherCompanyId, productId)
                .isEmpty());
        assertTrue(inventoryRepositoryPort
                .findMovementsByCompanyIdAndProductId(companyId, anotherProductId)
                .isEmpty());
    }

    @Test
    void shouldRejectZeroStockMovementQuantityChangeInDatabase() {
        UUID companyId = UUID.randomUUID();
        UUID productId = UUID.randomUUID();
        createProduct(companyId, productId);

        assertThrows(DataIntegrityViolationException.class, () ->
                stockMovementJpaRepository.saveAndFlush(new StockMovementEntity(
                        UUID.randomUUID(),
                        companyId,
                        productId,
                        StockMovementType.ADJUSTMENT,
                        0,
                        5,
                        LocalDateTime.of(2026, 12, 30, 10, 0),
                        null
                ))
        );
    }

    @Test
    void shouldRejectInboundWithNegativeQuantityChangeInDatabase() {
        UUID companyId = UUID.randomUUID();
        UUID productId = UUID.randomUUID();
        createProduct(companyId, productId);

        assertThrows(DataIntegrityViolationException.class, () ->
                stockMovementJpaRepository.saveAndFlush(new StockMovementEntity(
                        UUID.randomUUID(),
                        companyId,
                        productId,
                        StockMovementType.INBOUND,
                        -1,
                        5,
                        LocalDateTime.of(2026, 12, 30, 10, 0),
                        null
                ))
        );
    }

    @Test
    void shouldRejectOutboundWithPositiveQuantityChangeInDatabase() {
        UUID companyId = UUID.randomUUID();
        UUID productId = UUID.randomUUID();
        createProduct(companyId, productId);

        assertThrows(DataIntegrityViolationException.class, () ->
                stockMovementJpaRepository.saveAndFlush(new StockMovementEntity(
                        UUID.randomUUID(),
                        companyId,
                        productId,
                        StockMovementType.OUTBOUND,
                        1,
                        5,
                        LocalDateTime.of(2026, 12, 30, 10, 0),
                        null
                ))
        );
    }

    @Test
    void shouldRejectNegativeResultingStockInDatabase() {
        UUID companyId = UUID.randomUUID();
        UUID productId = UUID.randomUUID();
        createProduct(companyId, productId);

        assertThrows(DataIntegrityViolationException.class, () ->
                stockMovementJpaRepository.saveAndFlush(new StockMovementEntity(
                        UUID.randomUUID(),
                        companyId,
                        productId,
                        StockMovementType.OUTBOUND,
                        -1,
                        -1,
                        LocalDateTime.of(2026, 12, 30, 10, 0),
                        null
                ))
        );
    }

    @Test
    void shouldEnforceStockMovementProductBelongsToSameCompany() {
        UUID companyId = UUID.randomUUID();
        UUID anotherCompanyId = UUID.randomUUID();
        UUID productId = UUID.randomUUID();
        createProduct(companyId, productId);

        assertThrows(DataIntegrityViolationException.class, () ->
                stockMovementJpaRepository.saveAndFlush(new StockMovementEntity(
                        UUID.randomUUID(),
                        anotherCompanyId,
                        productId,
                        StockMovementType.INBOUND,
                        1,
                        1,
                        LocalDateTime.of(2026, 12, 30, 10, 0),
                        null
                ))
        );
    }

    private Product createProduct(UUID companyId, UUID productId) {
        Product product = new Product(
                productId,
                companyId,
                "SKU-" + UUID.randomUUID(),
                "Test product",
                null,
                new BigDecimal("10.00"),
                true
        );
        Product saved = productRepositoryPort.save(product);
        assertNotNull(saved);
        return saved;
    }

    private StockMovement movementAt(
            UUID companyId,
            UUID productId,
            LocalDateTime occurredAt
    ) {
        return new StockMovement(
                UUID.randomUUID(),
                companyId,
                productId,
                StockMovementType.INBOUND,
                1,
                1,
                occurredAt,
                "Movement " + occurredAt
        );
    }
}
