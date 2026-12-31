package com.retailflow.infrastructure.adapter.out.persistence;

import com.retailflow.domain.model.Order;
import com.retailflow.domain.model.OrderLine;

import java.util.List;
import java.util.UUID;

public class OrderMapper {

    private OrderMapper() {
    }

    public static OrderEntity toEntity(Order order) {
        OrderEntity entity = new OrderEntity(
                order.getId(),
                order.getCompanyId(),
                order.getCustomerId(),
                order.getTotalAmount()
        );

        List<OrderLine> lines = order.getLines();
        for (int index = 0; index < lines.size(); index++) {
            OrderLine line = lines.get(index);
            entity.addLine(new OrderLineEntity(
                    UUID.randomUUID(),
                    entity,
                    order.getCompanyId(),
                    line.getProductId(),
                    index,
                    line.getQuantity(),
                    line.getUnitPrice(),
                    line.getLineAmount()
            ));
        }

        return entity;
    }

    public static Order toDomain(OrderEntity entity) {
        List<OrderLine> lines = entity.getLines()
                .stream()
                .map(line -> new OrderLine(
                        line.getProductId(),
                        line.getQuantity(),
                        line.getUnitPrice()
                ))
                .toList();

        return new Order(
                entity.getId(),
                entity.getCompanyId(),
                entity.getCustomerId(),
                lines
        );
    }
}
