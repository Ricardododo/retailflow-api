package com.retailflow.infrastructure.adapter.out.persistence;

import com.retailflow.application.port.out.ProductRepositoryPort;
import com.retailflow.application.service.InventoryService;
import com.retailflow.domain.model.Inventory;
import com.retailflow.domain.model.Product;
import com.retailflow.domain.model.StockMovement;
import com.retailflow.domain.model.StockMovementType;
import com.retailflow.domain.port.out.InventoryRepositoryPort;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;

import java.math.BigDecimal;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

@SpringBootTest
public class InventoryPersistenceIntegrationTest {

    @Autowired
    private InventoryService inventoryService;

    @Autowired
    private InventoryRepositoryPort inventoryRepositoryPort;

    @Autowired
    private ProductRepositoryPort productRepositoryPort;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    void shouldPersistInventoryAndMovementAtomicallyThroughUseCase() {
        UUID companyId = UUID.randomUUID();
        UUID productId = UUID.randomUUID();
        createProduct(companyId, productId);

        try {
            StockMovement movement = inventoryService.registerInbound(
                    companyId,
                    productId,
                    5,
                    "Initial stock"
            );

            assertNotNull(movement.getId());
            assertEquals(StockMovementType.INBOUND, movement.getType());
            assertEquals(5, movement.getQuantityChange());
            assertEquals(5, movement.getResultingStock());

            Inventory persistedInventory = inventoryService.getInventory(companyId, productId);
            assertEquals(5, persistedInventory.getQuantity());
            assertEquals(
                    5,
                    jdbcTemplate.queryForObject(
                            "SELECT quantity FROM inventories "
                                    + "WHERE company_id = ? AND product_id = ?",
                            Integer.class,
                            companyId,
                            productId
                    )
            );

            List<StockMovement> movements = inventoryService.listStockMovements(companyId, productId);
            assertEquals(1, movements.size());
            assertEquals(movement.getId(), movements.getFirst().getId());
            assertEquals(
                    1,
                    jdbcTemplate.queryForObject(
                            "SELECT COUNT(*) FROM stock_movements "
                                    + "WHERE company_id = ? AND product_id = ?",
                            Integer.class,
                            companyId,
                            productId
                    )
            );
        } finally {
            cleanup(companyId, productId);
        }
    }

    @Test
    void shouldRollbackInventoryUpdateWhenMovementCannotBePersisted() {
        UUID companyId = UUID.randomUUID();
        UUID productId = UUID.randomUUID();
        createProduct(companyId, productId);
        inventoryRepositoryPort.saveInventory(new Inventory(
                UUID.randomUUID(),
                companyId,
                productId,
                10
        ));

        try {
            String invalidReason = "x".repeat(501);

            assertThrows(RuntimeException.class, () ->
                    inventoryService.registerInbound(
                            companyId,
                            productId,
                            5,
                            invalidReason
                    )
            );

            Inventory persistedInventory = inventoryService.getInventory(companyId, productId);
            assertEquals(10, persistedInventory.getQuantity());
            assertEquals(
                    10,
                    jdbcTemplate.queryForObject(
                            "SELECT quantity FROM inventories "
                                    + "WHERE company_id = ? AND product_id = ?",
                            Integer.class,
                            companyId,
                            productId
                    )
            );
            assertTrue(inventoryService.listStockMovements(companyId, productId).isEmpty());
            assertEquals(
                    0,
                    jdbcTemplate.queryForObject(
                            "SELECT COUNT(*) FROM stock_movements "
                                    + "WHERE company_id = ? AND product_id = ?",
                            Integer.class,
                            companyId,
                            productId
                    )
            );
        } finally {
            cleanup(companyId, productId);
        }
    }

    @Test
    void shouldPreserveStockConsistencyUnderConcurrentInboundUpdates() {
        UUID companyId = UUID.randomUUID();
        UUID productId = UUID.randomUUID();
        createProduct(companyId, productId);
        inventoryRepositoryPort.saveInventory(new Inventory(
                UUID.randomUUID(),
                companyId,
                productId,
                10
        ));

        ExecutorService executor = Executors.newFixedThreadPool(2);
        try {
            CountDownLatch start = new CountDownLatch(1);
            Callable<StockMovement> registerInbound = () -> {
                start.await();
                return inventoryService.registerInbound(
                        companyId,
                        productId,
                        5,
                        "Concurrent inbound"
                );
            };

            Future<StockMovement> first = executor.submit(registerInbound);
            Future<StockMovement> second = executor.submit(registerInbound);
            start.countDown();

            StockMovement firstMovement = first.get(15, TimeUnit.SECONDS);
            StockMovement secondMovement = second.get(15, TimeUnit.SECONDS);

            assertNotNull(firstMovement.getId());
            assertNotNull(secondMovement.getId());

            Inventory persistedInventory = inventoryService.getInventory(companyId, productId);
            assertEquals(20, persistedInventory.getQuantity());

            List<StockMovement> movements = inventoryService.listStockMovements(companyId, productId);
            assertEquals(2, movements.size());
            Set<Integer> resultingStocks = movements.stream()
                    .map(StockMovement::getResultingStock)
                    .collect(Collectors.toSet());
            assertEquals(Set.of(15, 20), resultingStocks);
        } catch (Exception exception) {
            fail("Concurrent inventory updates failed", exception);
        } finally {
            executor.shutdownNow();
            cleanup(companyId, productId);
        }
    }

    private void createProduct(UUID companyId, UUID productId) {
        Product product = new Product(
                productId,
                companyId,
                "SKU-" + UUID.randomUUID(),
                "Test product",
                null,
                new BigDecimal("10.00"),
                true
        );
        productRepositoryPort.save(product);
    }

    private void cleanup(UUID companyId, UUID productId) {
        jdbcTemplate.update(
                "DELETE FROM stock_movements WHERE company_id = ? AND product_id = ?",
                companyId,
                productId
        );
        jdbcTemplate.update(
                "DELETE FROM inventories WHERE company_id = ? AND product_id = ?",
                companyId,
                productId
        );
        jdbcTemplate.update(
                "DELETE FROM products WHERE company_id = ? AND id = ?",
                companyId,
                productId
        );
    }
}
