package com.retailflow.infrastructure.adapter.in.web;

import com.retailflow.application.port.in.GetOrderByIdUseCase;
import com.retailflow.application.port.in.ListOrdersUseCase;
import com.retailflow.application.port.in.RegisterOrderUseCase;
import com.retailflow.domain.model.Order;
import com.retailflow.infrastructure.adapter.in.web.dto.CreateOrderRequest;
import com.retailflow.infrastructure.adapter.in.web.dto.OrderResponse;
import com.retailflow.infrastructure.adapter.in.web.dto.OrderWebMapper;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/orders")
public class OrderController {

    private final RegisterOrderUseCase registerOrderUseCase;
    private final GetOrderByIdUseCase getOrderByIdUseCase;
    private final ListOrdersUseCase listOrdersUseCase;

    public OrderController(
            RegisterOrderUseCase registerOrderUseCase,
            GetOrderByIdUseCase getOrderByIdUseCase,
            ListOrdersUseCase listOrdersUseCase
    ) {
        this.registerOrderUseCase = registerOrderUseCase;
        this.getOrderByIdUseCase = getOrderByIdUseCase;
        this.listOrdersUseCase = listOrdersUseCase;
    }

    @PostMapping
    public ResponseEntity<OrderResponse> registerOrder(
            @RequestHeader("X-Company-Id") UUID companyId,
            @Valid @RequestBody CreateOrderRequest request
    ) {
        Order order = registerOrderUseCase.registerOrder(
                companyId,
                request.customerId(),
                OrderWebMapper.toLineRequests(request.lines())
        );

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(OrderWebMapper.toResponse(order));
    }

    @GetMapping
    public ResponseEntity<List<OrderResponse>> listOrders(
            @RequestHeader("X-Company-Id") UUID companyId
    ) {
        List<OrderResponse> orders = listOrdersUseCase
                .listOrders(companyId)
                .stream()
                .map(OrderWebMapper::toResponse)
                .toList();

        return ResponseEntity.ok(orders);
    }

    @GetMapping("/{orderId}")
    public ResponseEntity<OrderResponse> getOrderById(
            @RequestHeader("X-Company-Id") UUID companyId,
            @PathVariable UUID orderId
    ) {
        Order order = getOrderByIdUseCase.getOrderById(companyId, orderId);

        return ResponseEntity.ok(OrderWebMapper.toResponse(order));
    }
}
