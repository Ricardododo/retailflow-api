package com.retailflow.application.port.in;

import com.retailflow.domain.model.Customer;

import java.util.List;
import java.util.UUID;

public interface ListCustomersUseCase {

    List<Customer> listCustomers(UUID companyId);
}
