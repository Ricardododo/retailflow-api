package com.retailflow.infrastructure.adapter.out.persistence;

import com.retailflow.application.port.out.CustomerRepositoryPort;
import com.retailflow.application.port.out.OrderRepositoryPort;
import com.retailflow.application.port.out.ProductRepositoryPort;
import com.retailflow.domain.model.Customer;
import com.retailflow.domain.model.Order;
import com.retailflow.domain.model.OrderLine;
import com.retailflow.domain.model.Product;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
@Transactional
public class OrderPersistenceAdapterTest {

    @Autowired
    private OrderRepositoryPort orderRepositoryPort;

    @Autowired
    private CustomerRepositoryPort customerRepositoryPort;

    @Autowired
    private ProductRepositoryPort productRepositoryPort;

    @Autowired
    private OrderJpaRepository orderJpaRepository;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    void shouldHaveAppliedOrderFlywayMigration() {
        Integer appliedMigrations = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM flyway_schema_history WHERE version = '6' AND success = true",
                Integer.class
        );

        assertEquals(1, appliedMigrations);
    }

    @Test
    void shouldSaveAndRetrieveOrderWithLines() {
        UUID companyId = UUID.randomUUID();
        UUID customerId = createCustomer(companyId);
        UUID firstProductId = createProduct(companyId);
        UUID secondProductId = createProduct(companyId);
        UUID orderId = UUID.randomUUID();

        Order order = new Order(
                orderId,
                companyId,
                customerId,
                List.of(
                        new OrderLine(firstProductId, 3, new BigDecimal("19.99")),
                        new OrderLine(secondProductId, 2, new BigDecimal("5.50"))
                )
        );

        orderRepositoryPort.save(order);

        Order retrieved = orderRepositoryPort
                .findByCompanyIdAndId(companyId, orderId)
                .orElseThrow();

        assertEquals(orderId, retrieved.getId());
        assertEquals(companyId, retrieved.getCompanyId());
        assertEquals(customerId, retrieved.getCustomerId());
        assertEquals(2, retrieved.getLines().size());

        OrderLine firstLine = retrieved.getLines().get(0);
        assertEquals(firstProductId, firstLine.getProductId());
        assertEquals(3, firstLine.getQuantity());
        assertEquals(new BigDecimal("19.99"), firstLine.getUnitPrice());
        assertEquals(new BigDecimal("59.97"), firstLine.getLineAmount());

        OrderLine secondLine = retrieved.getLines().get(1);
        assertEquals(secondProductId, secondLine.getProductId());
        assertEquals(2, secondLine.getQuantity());
        assertEquals(new BigDecimal("5.50"), secondLine.getUnitPrice());
        assertEquals(new BigDecimal("11.00"), secondLine.getLineAmount());

        assertEquals(new BigDecimal("70.97"), retrieved.getTotalAmount());

        assertEquals(
                new BigDecimal("70.97"),
                jdbcTemplate.queryForObject(
                        "SELECT total_amount FROM orders WHERE id = ?",
                        BigDecimal.class,
                        orderId
                )
        );

        List<Map<String, Object>> lineRows = jdbcTemplate.queryForList(
                "SELECT company_id, product_id, line_index, quantity, unit_price, line_amount "
                        + "FROM order_lines WHERE order_id = ? ORDER BY line_index",
                orderId
        );
        assertEquals(2, lineRows.size());
        assertEquals(companyId, lineRows.get(0).get("company_id"));
        assertEquals(firstProductId, lineRows.get(0).get("product_id"));
        assertEquals(0, ((Number) lineRows.get(0).get("line_index")).intValue());
        assertEquals(3, ((Number) lineRows.get(0).get("quantity")).intValue());
        assertEquals(new BigDecimal("19.99"), lineRows.get(0).get("unit_price"));
        assertEquals(new BigDecimal("59.97"), lineRows.get(0).get("line_amount"));
        assertEquals(secondProductId, lineRows.get(1).get("product_id"));
        assertEquals(1, ((Number) lineRows.get(1).get("line_index")).intValue());
        assertEquals(2, ((Number) lineRows.get(1).get("quantity")).intValue());
        assertEquals(new BigDecimal("5.50"), lineRows.get(1).get("unit_price"));
        assertEquals(new BigDecimal("11.00"), lineRows.get(1).get("line_amount"));
    }

    @Test
    void shouldSaveAndRetrieveOrderWithZeroUnitPrice() {
        UUID companyId = UUID.randomUUID();
        UUID customerId = createCustomer(companyId);
        UUID productId = createProduct(companyId);
        UUID orderId = UUID.randomUUID();

        orderRepositoryPort.save(new Order(
                orderId,
                companyId,
                customerId,
                List.of(new OrderLine(productId, 5, new BigDecimal("0.00")))
        ));

        Order retrieved = orderRepositoryPort
                .findByCompanyIdAndId(companyId, orderId)
                .orElseThrow();

        assertEquals(1, retrieved.getLines().size());
        assertEquals(new BigDecimal("0.00"), retrieved.getLines().get(0).getUnitPrice());
        assertEquals(new BigDecimal("0.00"), retrieved.getLines().get(0).getLineAmount());
        assertEquals(new BigDecimal("0.00"), retrieved.getTotalAmount());
    }

    @Test
    void shouldNotRetrieveOrderFromAnotherCompany() {
        UUID companyId = UUID.randomUUID();
        UUID anotherCompanyId = UUID.randomUUID();
        UUID customerId = createCustomer(companyId);
        UUID productId = createProduct(companyId);
        UUID orderId = UUID.randomUUID();

        orderRepositoryPort.save(new Order(
                orderId,
                companyId,
                customerId,
                List.of(new OrderLine(productId, 1, new BigDecimal("10.00")))
        ));

        assertTrue(orderRepositoryPort
                .findByCompanyIdAndId(anotherCompanyId, orderId)
                .isEmpty());
    }

    @Test
    void shouldListOrdersForCompanyOnlyWithTheirLines() {
        UUID companyId = UUID.randomUUID();
        UUID anotherCompanyId = UUID.randomUUID();
        UUID customerId = createCustomer(companyId);
        UUID firstProductId = createProduct(companyId);
        UUID secondProductId = createProduct(companyId);
        UUID anotherCustomerId = createCustomer(anotherCompanyId);
        UUID anotherProductId = createProduct(anotherCompanyId);

        UUID firstOrderId = UUID.randomUUID();
        UUID secondOrderId = UUID.randomUUID();
        UUID anotherOrderId = UUID.randomUUID();

        orderRepositoryPort.save(new Order(
                firstOrderId,
                companyId,
                customerId,
                List.of(
                        new OrderLine(firstProductId, 2, new BigDecimal("10.00")),
                        new OrderLine(secondProductId, 1, new BigDecimal("5.00"))
                )
        ));
        orderRepositoryPort.save(new Order(
                secondOrderId,
                companyId,
                customerId,
                List.of(new OrderLine(firstProductId, 4, new BigDecimal("2.50")))
        ));
        orderRepositoryPort.save(new Order(
                anotherOrderId,
                anotherCompanyId,
                anotherCustomerId,
                List.of(new OrderLine(anotherProductId, 1, new BigDecimal("9.99")))
        ));

        List<Order> companyOrders = orderRepositoryPort.findAllByCompanyId(companyId);

        assertEquals(2, companyOrders.size());
        assertTrue(companyOrders.stream().allMatch(order ->
                companyId.equals(order.getCompanyId())
        ));
        Set<UUID> orderIds = companyOrders.stream()
                .map(Order::getId)
                .collect(Collectors.toSet());
        assertEquals(Set.of(firstOrderId, secondOrderId), orderIds);

        Order firstOrder = companyOrders.stream()
                .filter(order -> firstOrderId.equals(order.getId()))
                .findFirst()
                .orElseThrow();
        assertEquals(2, firstOrder.getLines().size());
        assertEquals(new BigDecimal("25.00"), firstOrder.getTotalAmount());

        List<Order> anotherCompanyOrders = orderRepositoryPort.findAllByCompanyId(anotherCompanyId);
        assertEquals(1, anotherCompanyOrders.size());
        assertEquals(anotherOrderId, anotherCompanyOrders.getFirst().getId());
    }

    @Test
    void shouldReturnEmptyListWhenCompanyHasNoOrders() {
        List<Order> orders = orderRepositoryPort.findAllByCompanyId(UUID.randomUUID());

        assertTrue(orders.isEmpty());
    }

    @Test
    void shouldRejectNullCompanyIdInDatabase() {
        UUID customerId = createCustomer(UUID.randomUUID());

        assertThrows(DataIntegrityViolationException.class, () ->
                orderJpaRepository.saveAndFlush(new OrderEntity(
                        UUID.randomUUID(),
                        null,
                        customerId,
                        new BigDecimal("10.00")
                ))
        );
    }

    @Test
    void shouldRejectNullCustomerIdInDatabase() {
        UUID companyId = UUID.randomUUID();

        assertThrows(DataIntegrityViolationException.class, () ->
                orderJpaRepository.saveAndFlush(new OrderEntity(
                        UUID.randomUUID(),
                        companyId,
                        null,
                        new BigDecimal("10.00")
                ))
        );
    }

    @Test
    void shouldRejectNegativeTotalAmountInDatabase() {
        UUID companyId = UUID.randomUUID();
        UUID customerId = createCustomer(companyId);

        assertThrows(DataIntegrityViolationException.class, () ->
                orderJpaRepository.saveAndFlush(new OrderEntity(
                        UUID.randomUUID(),
                        companyId,
                        customerId,
                        new BigDecimal("-1.00")
                ))
        );
    }

    @Test
    void shouldRejectOrderWithCustomerFromAnotherCompanyInDatabase() {
        UUID companyId = UUID.randomUUID();
        UUID anotherCompanyId = UUID.randomUUID();
        UUID anotherCustomerId = createCustomer(anotherCompanyId);

        assertThrows(DataIntegrityViolationException.class, () ->
                orderJpaRepository.saveAndFlush(new OrderEntity(
                        UUID.randomUUID(),
                        companyId,
                        anotherCustomerId,
                        new BigDecimal("10.00")
                ))
        );
    }

    @Test
    void shouldRejectOrderLineWithNonPositiveQuantityInDatabase() {
        UUID companyId = UUID.randomUUID();
        UUID customerId = createCustomer(companyId);
        UUID productId = createProduct(companyId);
        OrderEntity order = new OrderEntity(
                UUID.randomUUID(),
                companyId,
                customerId,
                new BigDecimal("0.00")
        );
        order.addLine(new OrderLineEntity(
                UUID.randomUUID(),
                order,
                companyId,
                productId,
                0,
                0,
                new BigDecimal("10.00"),
                new BigDecimal("0.00")
        ));

        assertThrows(DataIntegrityViolationException.class, () ->
                orderJpaRepository.saveAndFlush(order)
        );
    }

    @Test
    void shouldRejectOrderLineWithNegativeUnitPriceInDatabase() {
        UUID companyId = UUID.randomUUID();
        UUID customerId = createCustomer(companyId);
        UUID productId = createProduct(companyId);
        OrderEntity order = new OrderEntity(
                UUID.randomUUID(),
                companyId,
                customerId,
                new BigDecimal("10.00")
        );
        order.addLine(new OrderLineEntity(
                UUID.randomUUID(),
                order,
                companyId,
                productId,
                0,
                1,
                new BigDecimal("-1.00"),
                new BigDecimal("10.00")
        ));

        assertThrows(DataIntegrityViolationException.class, () ->
                orderJpaRepository.saveAndFlush(order)
        );
    }

    @Test
    void shouldRejectOrderLineWithProductFromAnotherCompanyInDatabase() {
        UUID companyId = UUID.randomUUID();
        UUID anotherCompanyId = UUID.randomUUID();
        UUID customerId = createCustomer(companyId);
        UUID anotherProductId = createProduct(anotherCompanyId);
        OrderEntity order = new OrderEntity(
                UUID.randomUUID(),
                companyId,
                customerId,
                new BigDecimal("10.00")
        );
        order.addLine(new OrderLineEntity(
                UUID.randomUUID(),
                order,
                companyId,
                anotherProductId,
                0,
                1,
                new BigDecimal("10.00"),
                new BigDecimal("10.00")
        ));

        assertThrows(DataIntegrityViolationException.class, () ->
                orderJpaRepository.saveAndFlush(order)
        );
    }

    @Test
    void shouldRejectOrderLineWithOrderFromAnotherCompanyInDatabase() {
        UUID companyA = UUID.randomUUID();
        UUID companyB = UUID.randomUUID();
        UUID customerA = createCustomer(companyA);
        UUID productB = createProduct(companyB);
        OrderEntity orderA = new OrderEntity(
                UUID.randomUUID(),
                companyA,
                customerA,
                new BigDecimal("10.00")
        );
        orderA.addLine(new OrderLineEntity(
                UUID.randomUUID(),
                orderA,
                companyB,
                productB,
                0,
                1,
                new BigDecimal("10.00"),
                new BigDecimal("10.00")
        ));

        assertThrows(DataIntegrityViolationException.class, () ->
                orderJpaRepository.saveAndFlush(orderA)
        );
    }

    private UUID createCustomer(UUID companyId) {
        UUID customerId = UUID.randomUUID();
        customerRepositoryPort.save(new Customer(
                customerId,
                companyId,
                "Jane Doe",
                "customer-" + customerId + "@example.com",
                null
        ));
        return customerId;
    }

    private UUID createProduct(UUID companyId) {
        UUID productId = UUID.randomUUID();
        productRepositoryPort.save(new Product(
                productId,
                companyId,
                "SKU-" + productId,
                "Test product",
                null,
                new BigDecimal("10.00"),
                true
        ));
        return productId;
    }
}
