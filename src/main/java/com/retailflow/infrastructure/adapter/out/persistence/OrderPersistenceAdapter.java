package com.retailflow.infrastructure.adapter.out.persistence;

import com.retailflow.application.port.out.OrderRepositoryPort;
import com.retailflow.domain.model.Order;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public class OrderPersistenceAdapter implements OrderRepositoryPort {

    private final OrderJpaRepository orderJpaRepository;

    public OrderPersistenceAdapter(OrderJpaRepository orderJpaRepository) {
        this.orderJpaRepository = orderJpaRepository;
    }

    @Override
    public Order save(Order order) {
        OrderEntity entity = OrderMapper.toEntity(order);
        OrderEntity savedEntity = orderJpaRepository.save(entity);
        return OrderMapper.toDomain(savedEntity);
    }

    @Override
    public Optional<Order> findByCompanyIdAndId(UUID companyId, UUID orderId) {
        return orderJpaRepository
                .findByCompanyIdAndId(companyId, orderId)
                .map(OrderMapper::toDomain);
    }

    @Override
    public List<Order> findAllByCompanyId(UUID companyId) {
        return orderJpaRepository.findAllByCompanyId(companyId)
                .stream()
                .map(OrderMapper::toDomain)
                .toList();
    }
}
