package com.retailflow.application.service;

import com.retailflow.application.exception.CustomerNotFoundException;
import com.retailflow.application.port.out.CustomerRepositoryPort;
import com.retailflow.domain.model.Customer;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
public class CustomerServiceTest {

    @Mock
    private CustomerRepositoryPort customerRepository;

    private CustomerService customerService;

    private UUID companyId;
    private UUID customerId;

    @BeforeEach
    void setUp() {
        customerService = new CustomerService(customerRepository);
        companyId = UUID.randomUUID();
        customerId = UUID.randomUUID();
    }

    @Test
    void shouldRegisterCustomerWhenDataIsValid() {
        when(customerRepository.save(any(Customer.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        Customer result = customerService.registerCustomer(
                companyId,
                "Jane Doe",
                "jane.doe@example.com",
                "+34 600 123 456"
        );

        assertNotNull(result.getId());
        assertEquals(companyId, result.getCompanyId());
        assertEquals("Jane Doe", result.getName());
        assertEquals("jane.doe@example.com", result.getEmail());
        assertEquals("+34 600 123 456", result.getPhone());

        ArgumentCaptor<Customer> customerCaptor = ArgumentCaptor.forClass(Customer.class);
        verify(customerRepository).save(customerCaptor.capture());
        assertSame(result, customerCaptor.getValue());
    }

    @Test
    void shouldRegisterCustomerWithoutPhone() {
        when(customerRepository.save(any(Customer.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        Customer result = customerService.registerCustomer(
                companyId,
                "Jane Doe",
                "jane.doe@example.com",
                null
        );

        assertNull(result.getPhone());
        verify(customerRepository).save(result);
    }

    @Test
    void shouldRejectRegistrationWhenCompanyIdIsNull() {
        assertThrows(IllegalArgumentException.class, () ->
                customerService.registerCustomer(
                        null,
                        "Jane Doe",
                        "jane.doe@example.com",
                        null
                )
        );

        verifyNoInteractions(customerRepository);
    }

    @Test
    void shouldRejectRegistrationWhenNameIsNull() {
        assertThrows(IllegalArgumentException.class, () ->
                customerService.registerCustomer(
                        companyId,
                        null,
                        "jane.doe@example.com",
                        null
                )
        );

        verifyNoInteractions(customerRepository);
    }

    @Test
    void shouldRejectRegistrationWhenNameIsBlank() {
        assertThrows(IllegalArgumentException.class, () ->
                customerService.registerCustomer(
                        companyId,
                        "   ",
                        "jane.doe@example.com",
                        null
                )
        );

        verifyNoInteractions(customerRepository);
    }

    @Test
    void shouldRejectRegistrationWhenEmailIsInvalid() {
        assertThrows(IllegalArgumentException.class, () ->
                customerService.registerCustomer(
                        companyId,
                        "Jane Doe",
                        "invalid-email",
                        null
                )
        );

        verifyNoInteractions(customerRepository);
    }

    @Test
    void shouldRejectRegistrationWhenPhoneIsBlank() {
        assertThrows(IllegalArgumentException.class, () ->
                customerService.registerCustomer(
                        companyId,
                        "Jane Doe",
                        "jane.doe@example.com",
                        "   "
                )
        );

        verifyNoInteractions(customerRepository);
    }

    @Test
    void shouldGetCustomerByIdWhenCustomerExistsForCompany() {
        Customer customer = new Customer(
                customerId,
                companyId,
                "Jane Doe",
                "jane.doe@example.com",
                null
        );

        when(customerRepository.findByCompanyIdAndId(companyId, customerId))
                .thenReturn(Optional.of(customer));

        Customer result = customerService.getCustomerById(companyId, customerId);

        assertSame(customer, result);
        assertEquals(customerId, result.getId());
        assertEquals(companyId, result.getCompanyId());
        verify(customerRepository).findByCompanyIdAndId(companyId, customerId);
    }

    @Test
    void shouldThrowExceptionWhenCustomerDoesNotExistForCompany() {
        when(customerRepository.findByCompanyIdAndId(companyId, customerId))
                .thenReturn(Optional.empty());

        assertThrows(CustomerNotFoundException.class, () ->
                customerService.getCustomerById(companyId, customerId)
        );

        verify(customerRepository).findByCompanyIdAndId(companyId, customerId);
        verify(customerRepository, never()).save(any(Customer.class));
    }

    @Test
    void shouldRejectCustomerLookupWhenCompanyIdIsNull() {
        assertThrows(IllegalArgumentException.class, () ->
                customerService.getCustomerById(null, customerId)
        );

        verifyNoInteractions(customerRepository);
    }

    @Test
    void shouldRejectCustomerLookupWhenCustomerIdIsNull() {
        assertThrows(IllegalArgumentException.class, () ->
                customerService.getCustomerById(companyId, null)
        );

        verifyNoInteractions(customerRepository);
    }

    @Test
    void shouldListCustomersForCompany() {
        Customer firstCustomer = new Customer(
                UUID.randomUUID(),
                companyId,
                "Jane Doe",
                "jane.doe@example.com",
                null
        );
        Customer secondCustomer = new Customer(
                UUID.randomUUID(),
                companyId,
                "John Smith",
                "john.smith@example.com",
                "+34 600 654 321"
        );
        List<Customer> customers = List.of(firstCustomer, secondCustomer);

        when(customerRepository.findAllByCompanyId(companyId))
                .thenReturn(customers);

        List<Customer> result = customerService.listCustomers(companyId);

        assertEquals(2, result.size());
        assertSame(firstCustomer, result.get(0));
        assertSame(secondCustomer, result.get(1));
        assertTrue(result.stream().allMatch(customer -> companyId.equals(customer.getCompanyId())));
        verify(customerRepository).findAllByCompanyId(companyId);
    }

    @Test
    void shouldReturnEmptyListWhenCompanyHasNoCustomers() {
        when(customerRepository.findAllByCompanyId(companyId)).thenReturn(List.of());

        List<Customer> result = customerService.listCustomers(companyId);

        assertTrue(result.isEmpty());
        verify(customerRepository).findAllByCompanyId(companyId);
    }

    @Test
    void shouldRejectCustomerListingWhenCompanyIdIsNull() {
        assertThrows(IllegalArgumentException.class, () ->
                customerService.listCustomers(null)
        );

        verifyNoInteractions(customerRepository);
    }
}
