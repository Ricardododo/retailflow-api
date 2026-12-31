package com.retailflow.infrastructure.adapter.out.persistence;

import com.retailflow.application.port.out.CustomerRepositoryPort;
import com.retailflow.domain.model.Customer;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public class CustomerPersistenceAdapter implements CustomerRepositoryPort {

    private final CustomerJpaRepository customerJpaRepository;

    public CustomerPersistenceAdapter(CustomerJpaRepository customerJpaRepository) {
        this.customerJpaRepository = customerJpaRepository;
    }

    @Override
    public Customer save(Customer customer) {
        CustomerEntity entity = CustomerMapper.toEntity(customer);
        CustomerEntity savedEntity = customerJpaRepository.save(entity);
        return CustomerMapper.toDomain(savedEntity);
    }

    @Override
    public Optional<Customer> findByCompanyIdAndId(UUID companyId, UUID customerId) {
        return customerJpaRepository
                .findByCompanyIdAndId(companyId, customerId)
                .map(CustomerMapper::toDomain);
    }

    @Override
    public List<Customer> findAllByCompanyId(UUID companyId) {
        return customerJpaRepository.findAllByCompanyId(companyId)
                .stream()
                .map(CustomerMapper::toDomain)
                .toList();
    }
}
