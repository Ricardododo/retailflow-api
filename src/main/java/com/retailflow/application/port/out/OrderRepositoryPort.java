package com.retailflow.application.port.out;

import com.retailflow.domain.model.Order;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface OrderRepositoryPort {

    Order save(Order order);

    Optional<Order> findByCompanyIdAndId(UUID companyId, UUID orderId);

    List<Order> findAllByCompanyId(UUID companyId);
}
