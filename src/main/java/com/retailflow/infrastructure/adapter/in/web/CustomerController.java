package com.retailflow.infrastructure.adapter.in.web;

import com.retailflow.application.port.in.GetCustomerByIdUseCase;
import com.retailflow.application.port.in.ListCustomersUseCase;
import com.retailflow.application.port.in.RegisterCustomerUseCase;
import com.retailflow.domain.model.Customer;
import com.retailflow.infrastructure.adapter.in.web.dto.CreateCustomerRequest;
import com.retailflow.infrastructure.adapter.in.web.dto.CustomerResponse;
import com.retailflow.infrastructure.adapter.in.web.dto.CustomerWebMapper;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/customers")
public class CustomerController {

    private final RegisterCustomerUseCase registerCustomerUseCase;
    private final ListCustomersUseCase listCustomersUseCase;
    private final GetCustomerByIdUseCase getCustomerByIdUseCase;

    public CustomerController(
            RegisterCustomerUseCase registerCustomerUseCase,
            ListCustomersUseCase listCustomersUseCase,
            GetCustomerByIdUseCase getCustomerByIdUseCase
    ) {
        this.registerCustomerUseCase = registerCustomerUseCase;
        this.listCustomersUseCase = listCustomersUseCase;
        this.getCustomerByIdUseCase = getCustomerByIdUseCase;
    }

    @PostMapping
    public ResponseEntity<CustomerResponse> registerCustomer(
            @RequestHeader("X-Company-Id") UUID companyId,
            @Valid @RequestBody CreateCustomerRequest request
    ) {
        Customer customer = registerCustomerUseCase.registerCustomer(
                companyId,
                request.name(),
                request.email(),
                request.phone()
        );

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(CustomerWebMapper.toResponse(customer));
    }

    @GetMapping
    public ResponseEntity<List<CustomerResponse>> listCustomers(
            @RequestHeader("X-Company-Id") UUID companyId
    ) {
        List<CustomerResponse> customers = listCustomersUseCase
                .listCustomers(companyId)
                .stream()
                .map(CustomerWebMapper::toResponse)
                .toList();

        return ResponseEntity.ok(customers);
    }

    @GetMapping("/{customerId}")
    public ResponseEntity<CustomerResponse> getCustomerById(
            @RequestHeader("X-Company-Id") UUID companyId,
            @PathVariable UUID customerId
    ) {
        Customer customer = getCustomerByIdUseCase.getCustomerById(companyId, customerId);

        return ResponseEntity.ok(CustomerWebMapper.toResponse(customer));
    }
}
