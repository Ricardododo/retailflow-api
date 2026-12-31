package com.retailflow.infrastructure.adapter.out.persistence;

import com.retailflow.domain.model.Customer;

public class CustomerMapper {

    private CustomerMapper() {
    }

    public static CustomerEntity toEntity(Customer customer) {
        return new CustomerEntity(
                customer.getId(),
                customer.getCompanyId(),
                customer.getName(),
                customer.getEmail(),
                customer.getPhone()
        );
    }

    public static Customer toDomain(CustomerEntity entity) {
        return new Customer(
                entity.getId(),
                entity.getCompanyId(),
                entity.getName(),
                entity.getEmail(),
                entity.getPhone()
        );
    }
}
