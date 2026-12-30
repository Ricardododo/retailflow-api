package com.retailflow.application.service;

import com.retailflow.application.exception.InsufficientStockException;
import com.retailflow.application.exception.InvalidInventoryOperationException;
import com.retailflow.application.exception.InventoryNotFoundException;
import com.retailflow.application.exception.ProductNotFoundException;
import com.retailflow.application.port.out.ProductRepositoryPort;
import com.retailflow.domain.model.Inventory;
import com.retailflow.domain.model.Product;
import com.retailflow.domain.model.StockMovement;
import com.retailflow.domain.model.StockMovementType;
import com.retailflow.domain.port.out.InventoryRepositoryPort;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
public class InventoryServiceTest {

    @Mock
    private InventoryRepositoryPort inventoryRepository;

    @Mock
    private ProductRepositoryPort productRepository;

    private InventoryService inventoryService;

    private UUID companyId;
    private UUID productId;

    @BeforeEach
    void setUp() {
        inventoryService = new InventoryService(inventoryRepository, productRepository);
        companyId = UUID.randomUUID();
        productId = UUID.randomUUID();
    }

    @Test
    void shouldGetInventoryWhenInventoryExists() {
        Inventory inventory = new Inventory(UUID.randomUUID(), companyId, productId, 12);
        givenProductExists();
        when(inventoryRepository.findByCompanyIdAndProductId(companyId, productId))
                .thenReturn(Optional.of(inventory));

        Inventory result = inventoryService.getInventory(companyId, productId);

        assertSame(inventory, result);
        assertEquals(12, result.getQuantity());
        verify(inventoryRepository).findByCompanyIdAndProductId(companyId, productId);
    }

    @Test
    void shouldThrowExceptionWhenGettingNonExistingInventory() {
        givenProductExists();
        when(inventoryRepository.findByCompanyIdAndProductId(companyId, productId))
                .thenReturn(Optional.empty());

        assertThrows(InventoryNotFoundException.class, () ->
                inventoryService.getInventory(companyId, productId)
        );
    }

    @Test
    void shouldThrowExceptionWhenGettingInventoryOfNonExistingProduct() {
        when(productRepository.findByCompanyIdAndId(companyId, productId))
                .thenReturn(Optional.empty());

        assertThrows(ProductNotFoundException.class, () ->
                inventoryService.getInventory(companyId, productId)
        );

        verifyNoInteractions(inventoryRepository);
    }

    @Test
    void shouldThrowExceptionWhenCompanyIdIsNull() {
        assertThrows(InvalidInventoryOperationException.class, () ->
                inventoryService.getInventory(null, productId)
        );

        verifyNoInteractions(inventoryRepository, productRepository);
    }

    @Test
    void shouldThrowExceptionWhenProductIdIsNull() {
        assertThrows(InvalidInventoryOperationException.class, () ->
                inventoryService.getInventory(companyId, null)
        );

        verifyNoInteractions(inventoryRepository, productRepository);
    }

    @Test
    void shouldRegisterInboundWhenInventoryExists() {
        Inventory inventory = new Inventory(UUID.randomUUID(), companyId, productId, 10);
        givenProductExists();
        when(inventoryRepository.findByCompanyIdAndProductIdForUpdate(companyId, productId))
                .thenReturn(Optional.of(inventory));
        when(inventoryRepository.saveInventory(any(Inventory.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
        when(inventoryRepository.saveMovement(any(StockMovement.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        StockMovement result = inventoryService.registerInbound(
                companyId,
                productId,
                5,
                "Supplier delivery"
        );

        assertEquals(15, inventory.getQuantity());
        assertNotNull(result.getId());
        assertEquals(companyId, result.getCompanyId());
        assertEquals(productId, result.getProductId());
        assertEquals(StockMovementType.INBOUND, result.getType());
        assertEquals(5, result.getQuantityChange());
        assertEquals(15, result.getResultingStock());
        assertNotNull(result.getOccurredAt());
        assertEquals("Supplier delivery", result.getReason());

        ArgumentCaptor<StockMovement> movementCaptor = ArgumentCaptor.forClass(StockMovement.class);
        InOrder order = inOrder(inventoryRepository);
        order.verify(inventoryRepository).findByCompanyIdAndProductIdForUpdate(companyId, productId);
        order.verify(inventoryRepository).saveInventory(inventory);
        order.verify(inventoryRepository).saveMovement(movementCaptor.capture());
        assertSame(result, movementCaptor.getValue());
    }

    @Test
    void shouldCreateInventoryWhenRegisteringInboundForNonExistingInventory() {
        givenProductExists();
        when(inventoryRepository.findByCompanyIdAndProductIdForUpdate(companyId, productId))
                .thenReturn(Optional.empty());
        when(inventoryRepository.saveInventory(any(Inventory.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
        when(inventoryRepository.saveMovement(any(StockMovement.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        StockMovement result = inventoryService.registerInbound(
                companyId,
                productId,
                5,
                "Initial stock"
        );

        ArgumentCaptor<Inventory> inventoryCaptor = ArgumentCaptor.forClass(Inventory.class);
        verify(inventoryRepository).saveInventory(inventoryCaptor.capture());
        Inventory savedInventory = inventoryCaptor.getValue();

        assertNotNull(savedInventory.getId());
        assertEquals(companyId, savedInventory.getCompanyId());
        assertEquals(productId, savedInventory.getProductId());
        assertEquals(5, savedInventory.getQuantity());
        assertEquals(StockMovementType.INBOUND, result.getType());
        assertEquals(5, result.getQuantityChange());
        assertEquals(5, result.getResultingStock());
        verify(inventoryRepository).saveMovement(result);
    }

    @Test
    void shouldRejectInboundWithZeroQuantity() {
        assertThrows(InvalidInventoryOperationException.class, () ->
                inventoryService.registerInbound(companyId, productId, 0, "Invalid")
        );

        verifyNoInteractions(inventoryRepository, productRepository);
    }

    @Test
    void shouldRejectInboundWithNegativeQuantity() {
        assertThrows(InvalidInventoryOperationException.class, () ->
                inventoryService.registerInbound(companyId, productId, -2, "Invalid")
        );

        verifyNoInteractions(inventoryRepository, productRepository);
    }

    @Test
    void shouldRejectInboundForNonExistingProduct() {
        when(productRepository.findByCompanyIdAndId(companyId, productId))
                .thenReturn(Optional.empty());

        assertThrows(ProductNotFoundException.class, () ->
                inventoryService.registerInbound(companyId, productId, 5, "Supplier delivery")
        );

        verifyNoInteractions(inventoryRepository);
    }

    @Test
    void shouldRegisterOutboundWhenStockIsAvailable() {
        Inventory inventory = new Inventory(UUID.randomUUID(), companyId, productId, 10);
        givenProductExists();
        when(inventoryRepository.findByCompanyIdAndProductIdForUpdate(companyId, productId))
                .thenReturn(Optional.of(inventory));
        when(inventoryRepository.saveInventory(any(Inventory.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
        when(inventoryRepository.saveMovement(any(StockMovement.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        StockMovement result = inventoryService.registerOutbound(
                companyId,
                productId,
                4,
                "Customer order"
        );

        assertEquals(6, inventory.getQuantity());
        assertEquals(StockMovementType.OUTBOUND, result.getType());
        assertEquals(-4, result.getQuantityChange());
        assertEquals(6, result.getResultingStock());
        assertEquals("Customer order", result.getReason());
        verify(inventoryRepository).saveInventory(inventory);
        verify(inventoryRepository).saveMovement(result);
    }

    @Test
    void shouldRejectOutboundWhenStockIsInsufficient() {
        Inventory inventory = new Inventory(UUID.randomUUID(), companyId, productId, 10);
        givenProductExists();
        when(inventoryRepository.findByCompanyIdAndProductIdForUpdate(companyId, productId))
                .thenReturn(Optional.of(inventory));

        assertThrows(InsufficientStockException.class, () ->
                inventoryService.registerOutbound(companyId, productId, 11, "Customer order")
        );

        assertEquals(10, inventory.getQuantity());
        verify(inventoryRepository, never()).saveInventory(any(Inventory.class));
        verify(inventoryRepository, never()).saveMovement(any(StockMovement.class));
    }

    @Test
    void shouldRejectOutboundWhenInventoryDoesNotExist() {
        givenProductExists();
        when(inventoryRepository.findByCompanyIdAndProductIdForUpdate(companyId, productId))
                .thenReturn(Optional.empty());

        assertThrows(InventoryNotFoundException.class, () ->
                inventoryService.registerOutbound(companyId, productId, 1, "Customer order")
        );

        verify(inventoryRepository, never()).saveInventory(any(Inventory.class));
        verify(inventoryRepository, never()).saveMovement(any(StockMovement.class));
    }

    @Test
    void shouldRejectOutboundWithInvalidQuantity() {
        assertThrows(InvalidInventoryOperationException.class, () ->
                inventoryService.registerOutbound(companyId, productId, 0, "Customer order")
        );
        assertThrows(InvalidInventoryOperationException.class, () ->
                inventoryService.registerOutbound(companyId, productId, -1, "Customer order")
        );

        verifyNoInteractions(inventoryRepository, productRepository);
    }

    @Test
    void shouldRegisterPositiveStockAdjustment() {
        Inventory inventory = new Inventory(UUID.randomUUID(), companyId, productId, 10);
        givenProductExists();
        when(inventoryRepository.findByCompanyIdAndProductIdForUpdate(companyId, productId))
                .thenReturn(Optional.of(inventory));
        when(inventoryRepository.saveInventory(any(Inventory.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
        when(inventoryRepository.saveMovement(any(StockMovement.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        StockMovement result = inventoryService.registerStockAdjustment(
                companyId,
                productId,
                3,
                "Inventory count correction"
        );

        assertEquals(13, inventory.getQuantity());
        assertEquals(StockMovementType.ADJUSTMENT, result.getType());
        assertEquals(3, result.getQuantityChange());
        assertEquals(13, result.getResultingStock());
        verify(inventoryRepository).saveInventory(inventory);
        verify(inventoryRepository).saveMovement(result);
    }

    @Test
    void shouldRegisterNegativeStockAdjustment() {
        Inventory inventory = new Inventory(UUID.randomUUID(), companyId, productId, 10);
        givenProductExists();
        when(inventoryRepository.findByCompanyIdAndProductIdForUpdate(companyId, productId))
                .thenReturn(Optional.of(inventory));
        when(inventoryRepository.saveInventory(any(Inventory.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
        when(inventoryRepository.saveMovement(any(StockMovement.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        StockMovement result = inventoryService.registerStockAdjustment(
                companyId,
                productId,
                -4,
                "Damaged products"
        );

        assertEquals(6, inventory.getQuantity());
        assertEquals(StockMovementType.ADJUSTMENT, result.getType());
        assertEquals(-4, result.getQuantityChange());
        assertEquals(6, result.getResultingStock());
        verify(inventoryRepository).saveInventory(inventory);
        verify(inventoryRepository).saveMovement(result);
    }

    @Test
    void shouldCreateInventoryWhenRegisteringPositiveAdjustmentForNonExistingInventory() {
        givenProductExists();
        when(inventoryRepository.findByCompanyIdAndProductIdForUpdate(companyId, productId))
                .thenReturn(Optional.empty());
        when(inventoryRepository.saveInventory(any(Inventory.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
        when(inventoryRepository.saveMovement(any(StockMovement.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        StockMovement result = inventoryService.registerStockAdjustment(
                companyId,
                productId,
                7,
                "Initial adjustment"
        );

        ArgumentCaptor<Inventory> inventoryCaptor = ArgumentCaptor.forClass(Inventory.class);
        verify(inventoryRepository).saveInventory(inventoryCaptor.capture());
        Inventory savedInventory = inventoryCaptor.getValue();

        assertEquals(companyId, savedInventory.getCompanyId());
        assertEquals(productId, savedInventory.getProductId());
        assertEquals(7, savedInventory.getQuantity());
        assertEquals(StockMovementType.ADJUSTMENT, result.getType());
        assertEquals(7, result.getQuantityChange());
        assertEquals(7, result.getResultingStock());
    }

    @Test
    void shouldRejectStockAdjustmentWithZeroQuantityChange() {
        assertThrows(InvalidInventoryOperationException.class, () ->
                inventoryService.registerStockAdjustment(companyId, productId, 0, "Invalid")
        );

        verifyNoInteractions(inventoryRepository, productRepository);
    }

    @Test
    void shouldRejectStockAdjustmentResultingInNegativeStock() {
        Inventory inventory = new Inventory(UUID.randomUUID(), companyId, productId, 10);
        givenProductExists();
        when(inventoryRepository.findByCompanyIdAndProductIdForUpdate(companyId, productId))
                .thenReturn(Optional.of(inventory));

        assertThrows(InsufficientStockException.class, () ->
                inventoryService.registerStockAdjustment(companyId, productId, -11, "Invalid adjustment")
        );

        assertEquals(10, inventory.getQuantity());
        verify(inventoryRepository, never()).saveInventory(any(Inventory.class));
        verify(inventoryRepository, never()).saveMovement(any(StockMovement.class));
    }

    @Test
    void shouldRejectNegativeStockAdjustmentWhenInventoryDoesNotExist() {
        givenProductExists();
        when(inventoryRepository.findByCompanyIdAndProductIdForUpdate(companyId, productId))
                .thenReturn(Optional.empty());

        assertThrows(InsufficientStockException.class, () ->
                inventoryService.registerStockAdjustment(companyId, productId, -1, "Invalid adjustment")
        );

        verify(inventoryRepository, never()).saveInventory(any(Inventory.class));
        verify(inventoryRepository, never()).saveMovement(any(StockMovement.class));
    }

    @Test
    void shouldRejectStockAdjustmentForNonExistingProduct() {
        when(productRepository.findByCompanyIdAndId(companyId, productId))
                .thenReturn(Optional.empty());

        assertThrows(ProductNotFoundException.class, () ->
                inventoryService.registerStockAdjustment(companyId, productId, 3, "Adjustment")
        );

        verifyNoInteractions(inventoryRepository);
    }

    @Test
    void shouldListStockMovementsForCompanyAndProduct() {
        StockMovement inbound = new StockMovement(
                UUID.randomUUID(),
                companyId,
                productId,
                StockMovementType.INBOUND,
                5,
                5,
                LocalDateTime.of(2026, 12, 30, 10, 0),
                "Initial stock"
        );
        StockMovement outbound = new StockMovement(
                UUID.randomUUID(),
                companyId,
                productId,
                StockMovementType.OUTBOUND,
                -2,
                3,
                LocalDateTime.of(2026, 12, 30, 11, 0),
                "Customer order"
        );
        givenProductExists();
        when(inventoryRepository.findMovementsByCompanyIdAndProductId(companyId, productId))
                .thenReturn(List.of(inbound, outbound));

        List<StockMovement> result = inventoryService.listStockMovements(companyId, productId);

        assertEquals(2, result.size());
        assertSame(inbound, result.get(0));
        assertSame(outbound, result.get(1));
        verify(inventoryRepository).findMovementsByCompanyIdAndProductId(companyId, productId);
        verify(inventoryRepository, never()).saveInventory(any(Inventory.class));
        verify(inventoryRepository, never()).saveMovement(any(StockMovement.class));
    }

    @Test
    void shouldReturnEmptyStockMovementsWhenProductHasNoMovements() {
        givenProductExists();
        when(inventoryRepository.findMovementsByCompanyIdAndProductId(companyId, productId))
                .thenReturn(List.of());

        List<StockMovement> result = inventoryService.listStockMovements(companyId, productId);

        assertTrue(result.isEmpty());
    }

    @Test
    void shouldThrowExceptionWhenListingMovementsOfNonExistingProduct() {
        when(productRepository.findByCompanyIdAndId(companyId, productId))
                .thenReturn(Optional.empty());

        assertThrows(ProductNotFoundException.class, () ->
                inventoryService.listStockMovements(companyId, productId)
        );

        verifyNoInteractions(inventoryRepository);
    }

    @Test
    void shouldNotModifyInventoryWhenProductBelongsToAnotherCompany() {
        UUID otherCompanyId = UUID.randomUUID();
        when(productRepository.findByCompanyIdAndId(otherCompanyId, productId))
                .thenReturn(Optional.empty());

        assertThrows(ProductNotFoundException.class, () ->
                inventoryService.registerInbound(otherCompanyId, productId, 5, "Supplier delivery")
        );

        verifyNoInteractions(inventoryRepository);
    }

    @Test
    void shouldNotExposeMovementsWhenProductBelongsToAnotherCompany() {
        UUID otherCompanyId = UUID.randomUUID();
        when(productRepository.findByCompanyIdAndId(otherCompanyId, productId))
                .thenReturn(Optional.empty());

        assertThrows(ProductNotFoundException.class, () ->
                inventoryService.listStockMovements(otherCompanyId, productId)
        );

        verifyNoInteractions(inventoryRepository);
    }

    private void givenProductExists() {
        Product product = new Product(
                productId,
                companyId,
                "SKU-001",
                "Laptop",
                "Business laptop",
                new BigDecimal("999.99"),
                true
        );
        when(productRepository.findByCompanyIdAndId(companyId, productId))
                .thenReturn(Optional.of(product));
    }
}
