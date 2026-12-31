package com.retailflow.infrastructure.adapter.out.persistence;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface CustomerJpaRepository extends JpaRepository<CustomerEntity, UUID> {

    Optional<CustomerEntity> findByCompanyIdAndId(UUID companyId, UUID customerId);

    List<CustomerEntity> findAllByCompanyId(UUID companyId);
}
