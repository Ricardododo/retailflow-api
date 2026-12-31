package com.retailflow.application.port.out;

import com.retailflow.domain.model.Customer;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface CustomerRepositoryPort {

    Customer save(Customer customer);

    Optional<Customer> findByCompanyIdAndId(UUID companyId, UUID customerId);

    List<Customer> findAllByCompanyId(UUID companyId);
}
