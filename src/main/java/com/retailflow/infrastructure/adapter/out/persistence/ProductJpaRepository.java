package com.retailflow.infrastructure.adapter.out.persistence;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ProductJpaRepository extends JpaRepository<ProductEntity, UUID> {

    Optional<ProductEntity> findByCompanyIdAndId(UUID companyId, UUID productId);

    boolean existsByCompanyIdAndSku(UUID companyId, String sku);

    List<ProductEntity> findAllByCompanyId(UUID companyId);
}
