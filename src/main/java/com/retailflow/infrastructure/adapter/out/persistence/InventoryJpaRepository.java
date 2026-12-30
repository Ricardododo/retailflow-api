package com.retailflow.infrastructure.adapter.out.persistence;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.UUID;

public interface InventoryJpaRepository extends JpaRepository<InventoryEntity, UUID> {

    Optional<InventoryEntity> findByCompanyIdAndProductId(UUID companyId, UUID productId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            SELECT inventory
            FROM InventoryEntity inventory
            WHERE inventory.companyId = :companyId
              AND inventory.productId = :productId
            """)
    Optional<InventoryEntity> findByCompanyIdAndProductIdForUpdate(
            @Param("companyId") UUID companyId,
            @Param("productId") UUID productId
    );
}
