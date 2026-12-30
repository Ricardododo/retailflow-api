package com.retailflow.infrastructure.adapter.out.persistence;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface StockMovementJpaRepository extends JpaRepository<StockMovementEntity, UUID> {

    List<StockMovementEntity> findByCompanyIdAndProductIdOrderByOccurredAtAsc(
            UUID companyId,
            UUID productId
    );
}
