package com.retailflow.application.port.in;

import com.retailflow.domain.model.Customer;

import java.util.UUID;

public interface GetCustomerByIdUseCase {

    Customer getCustomerById(UUID companyId, UUID customerId);
}
