package com.retailflow.infrastructure.adapter.in.web.dto;

import com.retailflow.domain.model.Customer;

public class CustomerWebMapper {

    private CustomerWebMapper() {
    }

    public static CustomerResponse toResponse(Customer customer) {
        return new CustomerResponse(
                customer.getId(),
                customer.getCompanyId(),
                customer.getName(),
                customer.getEmail(),
                customer.getPhone()
        );
    }
}
