package com.retailflow.application.service;

import com.retailflow.application.exception.InsufficientStockException;
import com.retailflow.application.exception.OrderNotFoundException;
import com.retailflow.application.port.in.GetCustomerByIdUseCase;
import com.retailflow.application.port.in.GetInventoryUseCase;
import com.retailflow.application.port.in.GetOrderByIdUseCase;
import com.retailflow.application.port.in.GetProductByIdUseCase;
import com.retailflow.application.port.in.ListOrdersUseCase;
import com.retailflow.application.port.in.OrderLineRequest;
import com.retailflow.application.port.in.RegisterOrderUseCase;
import com.retailflow.application.port.in.RegisterOutboundStockUseCase;
import com.retailflow.application.port.out.OrderRepositoryPort;
import com.retailflow.domain.model.Inventory;
import com.retailflow.domain.model.Order;
import com.retailflow.domain.model.OrderLine;
import com.retailflow.domain.model.Product;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public class OrderService implements
        RegisterOrderUseCase,
        GetOrderByIdUseCase,
        ListOrdersUseCase {

    private final OrderRepositoryPort orderRepositoryPort;
    private final GetCustomerByIdUseCase getCustomerByIdUseCase;
    private final GetProductByIdUseCase getProductByIdUseCase;
    private final GetInventoryUseCase getInventoryUseCase;
    private final RegisterOutboundStockUseCase registerOutboundStockUseCase;

    public OrderService(
            OrderRepositoryPort orderRepositoryPort,
            GetCustomerByIdUseCase getCustomerByIdUseCase,
            GetProductByIdUseCase getProductByIdUseCase,
            GetInventoryUseCase getInventoryUseCase,
            RegisterOutboundStockUseCase registerOutboundStockUseCase
    ) {
        this.orderRepositoryPort = orderRepositoryPort;
        this.getCustomerByIdUseCase = getCustomerByIdUseCase;
        this.getProductByIdUseCase = getProductByIdUseCase;
        this.getInventoryUseCase = getInventoryUseCase;
        this.registerOutboundStockUseCase = registerOutboundStockUseCase;
    }

    @Override
    @Transactional
    public Order registerOrder(
            UUID companyId,
            UUID customerId,
            List<OrderLineRequest> lines
    ) {
        validateCompanyId(companyId);
        validateCustomerId(customerId);
        validateLines(lines);

        getCustomerByIdUseCase.getCustomerById(companyId, customerId);

        List<OrderLine> orderLines = new ArrayList<>(lines.size());
        for (OrderLineRequest line : lines) {
            Product product = getProductByIdUseCase.getProductById(
                    companyId,
                    line.productId()
            );
            orderLines.add(new OrderLine(
                    product.getId(),
                    line.quantity(),
                    product.getPrice()
            ));
        }

        validateAvailableStock(companyId, orderLines);

        Order order = new Order(
                UUID.randomUUID(),
                companyId,
                customerId,
                orderLines
        );

        for (OrderLine line : orderLines) {
            registerOutboundStockUseCase.registerOutbound(
                    companyId,
                    line.getProductId(),
                    line.getQuantity(),
                    "Order " + order.getId()
            );
        }

        return orderRepositoryPort.save(order);
    }

    @Override
    public Order getOrderById(UUID companyId, UUID orderId) {
        validateCompanyId(companyId);
        if (orderId == null) {
            throw new IllegalArgumentException("Order ID cannot be null");
        }

        return orderRepositoryPort.findByCompanyIdAndId(companyId, orderId)
                .orElseThrow(() -> new OrderNotFoundException("Order not found"));
    }

    @Override
    public List<Order> listOrders(UUID companyId) {
        validateCompanyId(companyId);

        return orderRepositoryPort.findAllByCompanyId(companyId);
    }

    private void validateAvailableStock(UUID companyId, List<OrderLine> lines) {
        Map<UUID, Long> requestedQuantities = new LinkedHashMap<>();
        for (OrderLine line : lines) {
            requestedQuantities.merge(
                    line.getProductId(),
                    (long) line.getQuantity(),
                    Long::sum
            );
        }

        for (Map.Entry<UUID, Long> entry : requestedQuantities.entrySet()) {
            Inventory inventory = getInventoryUseCase.getInventory(
                    companyId,
                    entry.getKey()
            );
            if (entry.getValue() > inventory.getQuantity()) {
                throw new InsufficientStockException("Insufficient stock for product " + entry.getKey());
            }
        }
    }

    private void validateCompanyId(UUID companyId) {
        if (companyId == null) {
            throw new IllegalArgumentException("Company ID cannot be null");
        }
    }

    private void validateCustomerId(UUID customerId) {
        if (customerId == null) {
            throw new IllegalArgumentException("Customer ID cannot be null");
        }
    }

    private void validateLines(List<OrderLineRequest> lines) {
        if (lines == null || lines.isEmpty()) {
            throw new IllegalArgumentException("Order must contain at least one line");
        }
        for (OrderLineRequest line : lines) {
            if (line == null) {
                throw new IllegalArgumentException("Order line cannot be null");
            }
            if (line.productId() == null) {
                throw new IllegalArgumentException("Product ID cannot be null");
            }
            if (line.quantity() <= 0) {
                throw new IllegalArgumentException("Order line quantity must be positive");
            }
        }
    }
}
