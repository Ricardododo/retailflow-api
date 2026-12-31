package com.retailflow.application.service;

import com.retailflow.application.exception.CustomerNotFoundException;
import com.retailflow.application.exception.InsufficientStockException;
import com.retailflow.application.exception.InventoryNotFoundException;
import com.retailflow.application.exception.OrderNotFoundException;
import com.retailflow.application.exception.ProductNotFoundException;
import com.retailflow.application.port.in.GetCustomerByIdUseCase;
import com.retailflow.application.port.in.GetInventoryUseCase;
import com.retailflow.application.port.in.GetProductByIdUseCase;
import com.retailflow.application.port.in.OrderLineRequest;
import com.retailflow.application.port.in.RegisterOutboundStockUseCase;
import com.retailflow.application.port.out.OrderRepositoryPort;
import com.retailflow.domain.model.Customer;
import com.retailflow.domain.model.Inventory;
import com.retailflow.domain.model.Order;
import com.retailflow.domain.model.OrderLine;
import com.retailflow.domain.model.Product;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
public class OrderServiceTest {

    @Mock
    private OrderRepositoryPort orderRepository;

    @Mock
    private GetCustomerByIdUseCase getCustomerByIdUseCase;

    @Mock
    private GetProductByIdUseCase getProductByIdUseCase;

    @Mock
    private GetInventoryUseCase getInventoryUseCase;

    @Mock
    private RegisterOutboundStockUseCase registerOutboundStockUseCase;

    private OrderService orderService;

    private UUID companyId;
    private UUID customerId;

    @BeforeEach
    void setUp() {
        orderService = new OrderService(
                orderRepository,
                getCustomerByIdUseCase,
                getProductByIdUseCase,
                getInventoryUseCase,
                registerOutboundStockUseCase
        );
        companyId = UUID.randomUUID();
        customerId = UUID.randomUUID();
    }

    @Test
    void shouldRegisterOrderWhenDataIsValid() {
        UUID firstProductId = UUID.randomUUID();
        UUID secondProductId = UUID.randomUUID();
        givenCustomerExists();
        givenProduct(firstProductId, new BigDecimal("19.99"));
        givenProduct(secondProductId, new BigDecimal("5.50"));
        givenInventory(firstProductId, 10);
        givenInventory(secondProductId, 10);
        when(orderRepository.save(any(Order.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        Order result = orderService.registerOrder(
                companyId,
                customerId,
                List.of(
                        new OrderLineRequest(firstProductId, 3),
                        new OrderLineRequest(secondProductId, 2)
                )
        );

        assertNotNull(result.getId());
        assertEquals(companyId, result.getCompanyId());
        assertEquals(customerId, result.getCustomerId());
        assertEquals(2, result.getLines().size());

        OrderLine firstLine = result.getLines().get(0);
        assertEquals(firstProductId, firstLine.getProductId());
        assertEquals(3, firstLine.getQuantity());
        assertEquals(new BigDecimal("19.99"), firstLine.getUnitPrice());
        assertEquals(new BigDecimal("59.97"), firstLine.getLineAmount());

        OrderLine secondLine = result.getLines().get(1);
        assertEquals(secondProductId, secondLine.getProductId());
        assertEquals(2, secondLine.getQuantity());
        assertEquals(new BigDecimal("5.50"), secondLine.getUnitPrice());
        assertEquals(new BigDecimal("11.00"), secondLine.getLineAmount());

        assertEquals(new BigDecimal("70.97"), result.getTotalAmount());

        ArgumentCaptor<Order> orderCaptor = ArgumentCaptor.forClass(Order.class);
        verify(orderRepository).save(orderCaptor.capture());
        assertSame(result, orderCaptor.getValue());

        InOrder inOrder = inOrder(registerOutboundStockUseCase, orderRepository);
        inOrder.verify(registerOutboundStockUseCase).registerOutbound(
                companyId,
                firstProductId,
                3,
                "Order " + result.getId()
        );
        inOrder.verify(registerOutboundStockUseCase).registerOutbound(
                companyId,
                secondProductId,
                2,
                "Order " + result.getId()
        );
        inOrder.verify(orderRepository).save(result);
    }

    @Test
    void shouldUseCurrentProductPriceWhenRegisteringOrder() {
        UUID productId = UUID.randomUUID();
        givenCustomerExists();
        givenProduct(productId, new BigDecimal("12.50"));
        givenInventory(productId, 5);
        when(orderRepository.save(any(Order.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        Order result = orderService.registerOrder(
                companyId,
                customerId,
                List.of(new OrderLineRequest(productId, 4))
        );

        OrderLine line = result.getLines().get(0);
        assertEquals(new BigDecimal("12.50"), line.getUnitPrice());
        assertEquals(new BigDecimal("50.00"), line.getLineAmount());
        assertEquals(new BigDecimal("50.00"), result.getTotalAmount());
        verify(registerOutboundStockUseCase).registerOutbound(
                companyId,
                productId,
                4,
                "Order " + result.getId()
        );
        verify(orderRepository).save(result);
    }

    @Test
    void shouldRejectRegistrationWhenCustomerDoesNotExistForCompany() {
        when(getCustomerByIdUseCase.getCustomerById(companyId, customerId))
                .thenThrow(new CustomerNotFoundException("Customer not found"));

        assertThrows(CustomerNotFoundException.class, () ->
                orderService.registerOrder(
                        companyId,
                        customerId,
                        List.of(new OrderLineRequest(UUID.randomUUID(), 1))
                )
        );

        verifyNoInteractions(
                getProductByIdUseCase,
                getInventoryUseCase,
                registerOutboundStockUseCase,
                orderRepository
        );
    }

    @Test
    void shouldRejectRegistrationWhenProductDoesNotExistForCompany() {
        UUID productId = UUID.randomUUID();
        givenCustomerExists();
        when(getProductByIdUseCase.getProductById(companyId, productId))
                .thenThrow(new ProductNotFoundException("Product not found"));

        assertThrows(ProductNotFoundException.class, () ->
                orderService.registerOrder(
                        companyId,
                        customerId,
                        List.of(new OrderLineRequest(productId, 1))
                )
        );

        verifyNoInteractions(
                getInventoryUseCase,
                registerOutboundStockUseCase,
                orderRepository
        );
    }

    @Test
    void shouldRejectRegistrationWhenStockIsInsufficient() {
        UUID productId = UUID.randomUUID();
        givenCustomerExists();
        givenProduct(productId, new BigDecimal("10.00"));
        givenInventory(productId, 2);

        assertThrows(InsufficientStockException.class, () ->
                orderService.registerOrder(
                        companyId,
                        customerId,
                        List.of(new OrderLineRequest(productId, 3))
                )
        );

        verifyNoInteractions(registerOutboundStockUseCase, orderRepository);
    }

    @Test
    void shouldNotApplyPartialDeductionsWhenLaterLineHasInsufficientStock() {
        UUID firstProductId = UUID.randomUUID();
        UUID secondProductId = UUID.randomUUID();
        givenCustomerExists();
        givenProduct(firstProductId, new BigDecimal("10.00"));
        givenProduct(secondProductId, new BigDecimal("20.00"));
        givenInventory(firstProductId, 10);
        givenInventory(secondProductId, 1);

        assertThrows(InsufficientStockException.class, () ->
                orderService.registerOrder(
                        companyId,
                        customerId,
                        List.of(
                                new OrderLineRequest(firstProductId, 2),
                                new OrderLineRequest(secondProductId, 3)
                        )
                )
        );

        verify(getInventoryUseCase).getInventory(companyId, firstProductId);
        verify(getInventoryUseCase).getInventory(companyId, secondProductId);
        verifyNoInteractions(registerOutboundStockUseCase, orderRepository);
    }

    @Test
    void shouldRejectRegistrationWhenInventoryDoesNotExist() {
        UUID productId = UUID.randomUUID();
        givenCustomerExists();
        givenProduct(productId, new BigDecimal("10.00"));
        when(getInventoryUseCase.getInventory(companyId, productId))
                .thenThrow(new InventoryNotFoundException("Inventory not found"));

        assertThrows(InventoryNotFoundException.class, () ->
                orderService.registerOrder(
                        companyId,
                        customerId,
                        List.of(new OrderLineRequest(productId, 1))
                )
        );

        verifyNoInteractions(registerOutboundStockUseCase, orderRepository);
    }

    @Test
    void shouldRejectRegistrationWhenDuplicateLinesExceedAvailableStock() {
        UUID productId = UUID.randomUUID();
        givenCustomerExists();
        givenProduct(productId, new BigDecimal("10.00"));
        givenInventory(productId, 5);

        assertThrows(InsufficientStockException.class, () ->
                orderService.registerOrder(
                        companyId,
                        customerId,
                        List.of(
                                new OrderLineRequest(productId, 3),
                                new OrderLineRequest(productId, 3)
                        )
                )
        );

        verifyNoInteractions(registerOutboundStockUseCase, orderRepository);
    }

    @Test
    void shouldNotSaveOrderWhenStockDeductionFails() {
        UUID firstProductId = UUID.randomUUID();
        UUID secondProductId = UUID.randomUUID();
        givenCustomerExists();
        givenProduct(firstProductId, new BigDecimal("10.00"));
        givenProduct(secondProductId, new BigDecimal("20.00"));
        givenInventory(firstProductId, 10);
        givenInventory(secondProductId, 10);
        doAnswer(invocation -> {
            UUID productId = invocation.getArgument(1);
            if (secondProductId.equals(productId)) {
                throw new InsufficientStockException("Insufficient stock for outbound movement");
            }
            return null;
        }).when(registerOutboundStockUseCase)
                .registerOutbound(any(), any(), anyInt(), anyString());

        assertThrows(InsufficientStockException.class, () ->
                orderService.registerOrder(
                        companyId,
                        customerId,
                        List.of(
                                new OrderLineRequest(firstProductId, 1),
                                new OrderLineRequest(secondProductId, 2)
                        )
                )
        );

        verify(registerOutboundStockUseCase).registerOutbound(
                eq(companyId),
                eq(firstProductId),
                eq(1),
                anyString()
        );
        verify(registerOutboundStockUseCase).registerOutbound(
                eq(companyId),
                eq(secondProductId),
                eq(2),
                anyString()
        );
        verify(orderRepository, never()).save(any(Order.class));
    }

    @Test
    void shouldRejectRegistrationWhenCompanyIdIsNull() {
        assertThrows(IllegalArgumentException.class, () ->
                orderService.registerOrder(
                        null,
                        customerId,
                        List.of(new OrderLineRequest(UUID.randomUUID(), 1))
                )
        );

        verifyNoInteractions(
                orderRepository,
                getCustomerByIdUseCase,
                getProductByIdUseCase,
                getInventoryUseCase,
                registerOutboundStockUseCase
        );
    }

    @Test
    void shouldRejectRegistrationWhenCustomerIdIsNull() {
        assertThrows(IllegalArgumentException.class, () ->
                orderService.registerOrder(
                        companyId,
                        null,
                        List.of(new OrderLineRequest(UUID.randomUUID(), 1))
                )
        );

        verifyNoInteractions(
                orderRepository,
                getCustomerByIdUseCase,
                getProductByIdUseCase,
                getInventoryUseCase,
                registerOutboundStockUseCase
        );
    }

    @Test
    void shouldRejectRegistrationWhenLinesAreNull() {
        assertThrows(IllegalArgumentException.class, () ->
                orderService.registerOrder(companyId, customerId, null)
        );

        verifyNoInteractions(
                orderRepository,
                getCustomerByIdUseCase,
                getProductByIdUseCase,
                getInventoryUseCase,
                registerOutboundStockUseCase
        );
    }

    @Test
    void shouldRejectRegistrationWhenLinesAreEmpty() {
        assertThrows(IllegalArgumentException.class, () ->
                orderService.registerOrder(companyId, customerId, List.of())
        );

        verifyNoInteractions(
                orderRepository,
                getCustomerByIdUseCase,
                getProductByIdUseCase,
                getInventoryUseCase,
                registerOutboundStockUseCase
        );
    }

    @Test
    void shouldRejectRegistrationWhenLineIsNull() {
        assertThrows(IllegalArgumentException.class, () ->
                orderService.registerOrder(
                        companyId,
                        customerId,
                        Arrays.asList((OrderLineRequest) null)
                )
        );

        verifyNoInteractions(
                orderRepository,
                getCustomerByIdUseCase,
                getProductByIdUseCase,
                getInventoryUseCase,
                registerOutboundStockUseCase
        );
    }

    @Test
    void shouldRejectRegistrationWhenLineProductIdIsNull() {
        assertThrows(IllegalArgumentException.class, () ->
                orderService.registerOrder(
                        companyId,
                        customerId,
                        List.of(new OrderLineRequest(null, 1))
                )
        );

        verifyNoInteractions(
                orderRepository,
                getCustomerByIdUseCase,
                getProductByIdUseCase,
                getInventoryUseCase,
                registerOutboundStockUseCase
        );
    }

    @Test
    void shouldRejectRegistrationWhenLineQuantityIsZero() {
        assertThrows(IllegalArgumentException.class, () ->
                orderService.registerOrder(
                        companyId,
                        customerId,
                        List.of(new OrderLineRequest(UUID.randomUUID(), 0))
                )
        );

        verifyNoInteractions(
                orderRepository,
                getCustomerByIdUseCase,
                getProductByIdUseCase,
                getInventoryUseCase,
                registerOutboundStockUseCase
        );
    }

    @Test
    void shouldRejectRegistrationWhenLineQuantityIsNegative() {
        assertThrows(IllegalArgumentException.class, () ->
                orderService.registerOrder(
                        companyId,
                        customerId,
                        List.of(new OrderLineRequest(UUID.randomUUID(), -1))
                )
        );

        verifyNoInteractions(
                orderRepository,
                getCustomerByIdUseCase,
                getProductByIdUseCase,
                getInventoryUseCase,
                registerOutboundStockUseCase
        );
    }

    @Test
    void shouldGetOrderByIdWhenOrderExistsForCompany() {
        UUID orderId = UUID.randomUUID();
        Order order = new Order(
                orderId,
                companyId,
                customerId,
                List.of(new OrderLine(UUID.randomUUID(), 1, new BigDecimal("10.00")))
        );
        when(orderRepository.findByCompanyIdAndId(companyId, orderId))
                .thenReturn(Optional.of(order));

        Order result = orderService.getOrderById(companyId, orderId);

        assertSame(order, result);
        assertEquals(orderId, result.getId());
        assertEquals(companyId, result.getCompanyId());
        verify(orderRepository).findByCompanyIdAndId(companyId, orderId);
    }

    @Test
    void shouldThrowExceptionWhenOrderDoesNotExistForCompany() {
        UUID orderId = UUID.randomUUID();
        when(orderRepository.findByCompanyIdAndId(companyId, orderId))
                .thenReturn(Optional.empty());

        assertThrows(OrderNotFoundException.class, () ->
                orderService.getOrderById(companyId, orderId)
        );

        verify(orderRepository).findByCompanyIdAndId(companyId, orderId);
    }

    @Test
    void shouldRejectOrderLookupWhenCompanyIdIsNull() {
        assertThrows(IllegalArgumentException.class, () ->
                orderService.getOrderById(null, UUID.randomUUID())
        );

        verifyNoInteractions(orderRepository);
    }

    @Test
    void shouldRejectOrderLookupWhenOrderIdIsNull() {
        assertThrows(IllegalArgumentException.class, () ->
                orderService.getOrderById(companyId, null)
        );

        verifyNoInteractions(orderRepository);
    }

    @Test
    void shouldListOrdersForCompany() {
        Order firstOrder = new Order(
                UUID.randomUUID(),
                companyId,
                customerId,
                List.of(new OrderLine(UUID.randomUUID(), 1, new BigDecimal("10.00")))
        );
        Order secondOrder = new Order(
                UUID.randomUUID(),
                companyId,
                customerId,
                List.of(new OrderLine(UUID.randomUUID(), 2, new BigDecimal("5.00")))
        );
        List<Order> orders = List.of(firstOrder, secondOrder);
        when(orderRepository.findAllByCompanyId(companyId)).thenReturn(orders);

        List<Order> result = orderService.listOrders(companyId);

        assertEquals(2, result.size());
        assertSame(firstOrder, result.get(0));
        assertSame(secondOrder, result.get(1));
        assertTrue(result.stream().allMatch(order -> companyId.equals(order.getCompanyId())));
        verify(orderRepository).findAllByCompanyId(companyId);
    }

    @Test
    void shouldReturnEmptyListWhenCompanyHasNoOrders() {
        when(orderRepository.findAllByCompanyId(companyId)).thenReturn(List.of());

        List<Order> result = orderService.listOrders(companyId);

        assertTrue(result.isEmpty());
        verify(orderRepository).findAllByCompanyId(companyId);
    }

    @Test
    void shouldRejectOrderListingWhenCompanyIdIsNull() {
        assertThrows(IllegalArgumentException.class, () ->
                orderService.listOrders(null)
        );

        verifyNoInteractions(orderRepository);
    }

    private void givenCustomerExists() {
        Customer customer = new Customer(
                customerId,
                companyId,
                "Jane Doe",
                "jane.doe@example.com",
                null
        );
        when(getCustomerByIdUseCase.getCustomerById(companyId, customerId))
                .thenReturn(customer);
    }

    private void givenProduct(UUID productId, BigDecimal price) {
        Product product = new Product(
                productId,
                companyId,
                "SKU-" + productId,
                "Product",
                null,
                price,
                true
        );
        when(getProductByIdUseCase.getProductById(companyId, productId))
                .thenReturn(product);
    }

    private void givenInventory(UUID productId, int quantity) {
        Inventory inventory = new Inventory(
                UUID.randomUUID(),
                companyId,
                productId,
                quantity
        );
        when(getInventoryUseCase.getInventory(companyId, productId))
                .thenReturn(inventory);
    }
}
