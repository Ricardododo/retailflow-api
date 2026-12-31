package com.retailflow.infrastructure.adapter.out.persistence;

import com.retailflow.application.port.out.CustomerRepositoryPort;
import com.retailflow.domain.model.Customer;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
@Transactional
public class CustomerPersistenceAdapterTest {

    @Autowired
    private CustomerRepositoryPort customerRepositoryPort;

    @Autowired
    private CustomerJpaRepository customerJpaRepository;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    void shouldHaveAppliedCustomerFlywayMigration() {
        Integer appliedMigrations = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM flyway_schema_history WHERE version = '5' AND success = true",
                Integer.class
        );

        assertEquals(1, appliedMigrations);
    }

    @Test
    void shouldSaveAndRetrieveCustomer() {
        UUID companyId = UUID.randomUUID();
        UUID customerId = UUID.randomUUID();

        Customer customer = new Customer(
                customerId,
                companyId,
                "Jane Doe",
                "jane.doe@example.com",
                "+34 600 123 456"
        );

        customerRepositoryPort.save(customer);

        Customer retrieved = customerRepositoryPort
                .findByCompanyIdAndId(companyId, customerId)
                .orElseThrow();

        assertEquals(customerId, retrieved.getId());
        assertEquals(companyId, retrieved.getCompanyId());
        assertEquals("Jane Doe", retrieved.getName());
        assertEquals("jane.doe@example.com", retrieved.getEmail());
        assertEquals("+34 600 123 456", retrieved.getPhone());
    }

    @Test
    void shouldSaveAndRetrieveCustomerWithoutPhone() {
        UUID companyId = UUID.randomUUID();
        UUID customerId = UUID.randomUUID();

        customerRepositoryPort.save(new Customer(
                customerId,
                companyId,
                "Jane Doe",
                "jane.doe@example.com",
                null
        ));

        Customer retrieved = customerRepositoryPort
                .findByCompanyIdAndId(companyId, customerId)
                .orElseThrow();

        assertNull(retrieved.getPhone());
    }

    @Test
    void shouldNotRetrieveCustomerFromAnotherCompany() {
        UUID companyId = UUID.randomUUID();
        UUID anotherCompanyId = UUID.randomUUID();
        UUID customerId = UUID.randomUUID();

        customerRepositoryPort.save(new Customer(
                customerId,
                companyId,
                "Jane Doe",
                "jane.doe@example.com",
                null
        ));

        assertTrue(customerRepositoryPort
                .findByCompanyIdAndId(anotherCompanyId, customerId)
                .isEmpty());
    }

    @Test
    void shouldListCustomersForCompanyOnly() {
        UUID companyId = UUID.randomUUID();
        UUID anotherCompanyId = UUID.randomUUID();

        customerRepositoryPort.save(new Customer(
                UUID.randomUUID(),
                companyId,
                "Jane Doe",
                "jane.doe@example.com",
                null
        ));
        customerRepositoryPort.save(new Customer(
                UUID.randomUUID(),
                companyId,
                "John Smith",
                "john.smith@example.com",
                "+34 600 654 321"
        ));
        customerRepositoryPort.save(new Customer(
                UUID.randomUUID(),
                anotherCompanyId,
                "Other Customer",
                "other.customer@example.com",
                null
        ));

        List<Customer> customers = customerRepositoryPort.findAllByCompanyId(companyId);

        assertEquals(2, customers.size());
        assertTrue(customers.stream().allMatch(customer ->
                customer.getCompanyId().equals(companyId)
        ));
    }

    @Test
    void shouldAllowSameEmailForDifferentCustomers() {
        UUID companyId = UUID.randomUUID();

        customerRepositoryPort.save(new Customer(
                UUID.randomUUID(),
                companyId,
                "Jane Doe",
                "shared@example.com",
                null
        ));
        customerRepositoryPort.save(new Customer(
                UUID.randomUUID(),
                companyId,
                "John Smith",
                "shared@example.com",
                null
        ));

        assertEquals(2, customerRepositoryPort.findAllByCompanyId(companyId).size());
    }

    @Test
    void shouldRejectNullCompanyIdInDatabase() {
        assertThrows(DataIntegrityViolationException.class, () ->
                customerJpaRepository.saveAndFlush(new CustomerEntity(
                        UUID.randomUUID(),
                        null,
                        "Jane Doe",
                        "jane.doe@example.com",
                        null
                ))
        );
    }

    @Test
    void shouldRejectBlankNameInDatabase() {
        assertThrows(DataIntegrityViolationException.class, () ->
                customerJpaRepository.saveAndFlush(new CustomerEntity(
                        UUID.randomUUID(),
                        UUID.randomUUID(),
                        "   ",
                        "jane.doe@example.com",
                        null
                ))
        );
    }

    @Test
    void shouldRejectBlankEmailInDatabase() {
        assertThrows(DataIntegrityViolationException.class, () ->
                customerJpaRepository.saveAndFlush(new CustomerEntity(
                        UUID.randomUUID(),
                        UUID.randomUUID(),
                        "Jane Doe",
                        "   ",
                        null
                ))
        );
    }

    @Test
    void shouldRejectInvalidEmailFormatInDatabase() {
        assertThrows(DataIntegrityViolationException.class, () ->
                customerJpaRepository.saveAndFlush(new CustomerEntity(
                        UUID.randomUUID(),
                        UUID.randomUUID(),
                        "Jane Doe",
                        "invalid-email",
                        null
                ))
        );
    }

    @Test
    void shouldRejectBlankPhoneInDatabase() {
        assertThrows(DataIntegrityViolationException.class, () ->
                customerJpaRepository.saveAndFlush(new CustomerEntity(
                        UUID.randomUUID(),
                        UUID.randomUUID(),
                        "Jane Doe",
                        "jane.doe@example.com",
                        "   "
                ))
        );
    }
}
