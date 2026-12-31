package com.retailflow.infrastructure.adapter.out.persistence;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface OrderJpaRepository extends JpaRepository<OrderEntity, UUID> {

    @EntityGraph(attributePaths = "lines")
    Optional<OrderEntity> findByCompanyIdAndId(UUID companyId, UUID orderId);

    @EntityGraph(attributePaths = "lines")
    List<OrderEntity> findAllByCompanyId(UUID companyId);
}
