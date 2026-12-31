package com.retailflow.application.port.in;

import com.retailflow.domain.model.Customer;

import java.util.UUID;

public interface RegisterCustomerUseCase {

    Customer registerCustomer(
            UUID companyId,
            String name,
            String email,
            String phone
    );
}
