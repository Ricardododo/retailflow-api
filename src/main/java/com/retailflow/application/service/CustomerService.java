package com.retailflow.application.service;

import com.retailflow.application.exception.CustomerNotFoundException;
import com.retailflow.application.port.in.GetCustomerByIdUseCase;
import com.retailflow.application.port.in.ListCustomersUseCase;
import com.retailflow.application.port.in.RegisterCustomerUseCase;
import com.retailflow.application.port.out.CustomerRepositoryPort;
import com.retailflow.domain.model.Customer;

import java.util.List;
import java.util.UUID;

public class CustomerService implements
        RegisterCustomerUseCase,
        GetCustomerByIdUseCase,
        ListCustomersUseCase {

    private final CustomerRepositoryPort customerRepositoryPort;

    public CustomerService(CustomerRepositoryPort customerRepositoryPort) {
        this.customerRepositoryPort = customerRepositoryPort;
    }

    @Override
    public Customer registerCustomer(
            UUID companyId,
            String name,
            String email,
            String phone
    ) {
        validateCompanyId(companyId);

        Customer customer = new Customer(
                UUID.randomUUID(),
                companyId,
                name,
                email,
                phone
        );

        return customerRepositoryPort.save(customer);
    }

    @Override
    public Customer getCustomerById(UUID companyId, UUID customerId) {
        validateCompanyId(companyId);
        validateCustomerId(customerId);

        return customerRepositoryPort
                .findByCompanyIdAndId(companyId, customerId)
                .orElseThrow(() -> new CustomerNotFoundException("Customer not found"));
    }

    @Override
    public List<Customer> listCustomers(UUID companyId) {
        validateCompanyId(companyId);

        return customerRepositoryPort.findAllByCompanyId(companyId);
    }

    private void validateCompanyId(UUID companyId) {
        if (companyId == null) {
            throw new IllegalArgumentException("Company ID cannot be null");
        }
    }

    private void validateCustomerId(UUID customerId) {
        if (customerId == null) {
            throw new IllegalArgumentException("Customer ID cannot be null");
        }
    }
}
