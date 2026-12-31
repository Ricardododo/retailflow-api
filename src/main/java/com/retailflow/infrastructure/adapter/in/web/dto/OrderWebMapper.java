package com.retailflow.infrastructure.adapter.in.web.dto;

import com.retailflow.domain.model.Order;
import com.retailflow.domain.model.OrderLine;

import java.util.List;

public class OrderWebMapper {

    private OrderWebMapper() {
    }

    public static List<com.retailflow.application.port.in.OrderLineRequest> toLineRequests(
            List<OrderLineRequest> lines
    ) {
        return lines.stream()
                .map(line -> new com.retailflow.application.port.in.OrderLineRequest(
                        line.productId(),
                        line.quantity()
                ))
                .toList();
    }

    public static OrderResponse toResponse(Order order) {
        List<OrderLineResponse> lines = order.getLines().stream()
                .map(OrderWebMapper::toLineResponse)
                .toList();

        return new OrderResponse(
                order.getId(),
                order.getCompanyId(),
                order.getCustomerId(),
                lines,
                order.getTotalAmount()
        );
    }

    private static OrderLineResponse toLineResponse(OrderLine line) {
        return new OrderLineResponse(
                line.getProductId(),
                line.getQuantity(),
                line.getUnitPrice(),
                line.getLineAmount()
        );
    }
}
