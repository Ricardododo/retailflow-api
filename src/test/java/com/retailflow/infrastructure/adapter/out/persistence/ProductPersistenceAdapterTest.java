package com.retailflow.infrastructure.adapter.out.persistence;

import com.retailflow.application.port.out.CategoryRepositoryPort;
import com.retailflow.application.port.out.ProductRepositoryPort;
import com.retailflow.domain.model.Category;
import com.retailflow.domain.model.Product;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@Transactional
public class ProductPersistenceAdapterTest {

    @Autowired
    private ProductRepositoryPort productRepositoryPort;

    @Autowired
    private ProductJpaRepository productJpaRepository;

    @Autowired
    private CategoryRepositoryPort categoryRepositoryPort;

    @Test
    void shouldSaveAndRetrieveProduct() {
        UUID companyId = UUID.randomUUID();
        UUID productId = UUID.randomUUID();

        Product product = new Product(
                productId,
                companyId,
                "SKU-001",
                "Test product",
                "Product description",
                new BigDecimal("19.99"),
                true
        );

        productRepositoryPort.save(product);

        Product retrieved = productRepositoryPort
                .findByCompanyIdAndId(companyId, productId)
                .orElseThrow();

        assertEquals(productId, retrieved.getId());
        assertEquals(companyId, retrieved.getCompanyId());
        assertEquals("SKU-001", retrieved.getSku());
        assertEquals("Test product", retrieved.getName());
        assertEquals("Product description", retrieved.getDescription());
        assertEquals(new BigDecimal("19.99"), retrieved.getPrice());
        assertTrue(retrieved.isActive());
    }

    @Test
    void shouldCheckSkuUniquenessWithinCompany() {
        UUID companyId = UUID.randomUUID();
        UUID anotherCompanyId = UUID.randomUUID();

        Product product = new Product(
                UUID.randomUUID(),
                companyId,
                "SKU-002",
                "Test product",
                null,
                new BigDecimal("10.00"),
                true
        );

        assertFalse(productRepositoryPort.existsByCompanyIdAndSku(companyId, "SKU-002"));

        productRepositoryPort.save(product);

        assertTrue(productRepositoryPort.existsByCompanyIdAndSku(companyId, "SKU-002"));
        assertFalse(productRepositoryPort.existsByCompanyIdAndSku(anotherCompanyId, "SKU-002"));
    }

    @Test
    void shouldEnforceUniqueSkuWithinCompany() {
        UUID companyId = UUID.randomUUID();

        Product firstProduct = new Product(
                UUID.randomUUID(),
                companyId,
                "SKU-003",
                "First product",
                null,
                new BigDecimal("10.00"),
                true
        );

        Product duplicateProduct = new Product(
                UUID.randomUUID(),
                companyId,
                "SKU-003",
                "Duplicate product",
                null,
                new BigDecimal("15.00"),
                true
        );

        productJpaRepository.saveAndFlush(ProductMapper.toEntity(firstProduct));

        assertThrows(DataIntegrityViolationException.class, () ->
                productJpaRepository.saveAndFlush(ProductMapper.toEntity(duplicateProduct))
        );
    }

    @Test
    void shouldAllowSameSkuForDifferentCompanies() {
        Product firstProduct = new Product(
                UUID.randomUUID(),
                UUID.randomUUID(),
                "SKU-004",
                "First product",
                null,
                new BigDecimal("10.00"),
                true
        );

        Product secondProduct = new Product(
                UUID.randomUUID(),
                UUID.randomUUID(),
                "SKU-004",
                "Second product",
                null,
                new BigDecimal("15.00"),
                true
        );

        assertDoesNotThrow(() -> {
            productJpaRepository.saveAndFlush(ProductMapper.toEntity(firstProduct));
            productJpaRepository.saveAndFlush(ProductMapper.toEntity(secondProduct));
        });
    }

    @Test
    void shouldPersistProductCategoryRelation() {
        UUID companyId = UUID.randomUUID();
        UUID productId = UUID.randomUUID();
        UUID categoryId = UUID.randomUUID();

        Category category = new Category(
                categoryId,
                companyId,
                "Electronics",
                "Electronic products",
                true
        );
        categoryRepositoryPort.save(category);

        Product product = new Product(
                productId,
                companyId,
                "SKU-005",
                "Laptop",
                "Business laptop",
                new BigDecimal("999.99"),
                categoryId,
                true
        );
        productRepositoryPort.save(product);

        Product retrieved = productRepositoryPort
                .findByCompanyIdAndId(companyId, productId)
                .orElseThrow();

        assertEquals(categoryId, retrieved.getCategoryId());
    }

    @Test
    void shouldEnforceProductCategoryBelongsToSameCompanyInDatabase() {
        UUID companyA = UUID.randomUUID();
        UUID companyB = UUID.randomUUID();
        UUID categoryId = UUID.randomUUID();

        Category category = new Category(
                categoryId,
                companyA,
                "Electronics",
                "Electronic products",
                true
        );
        categoryRepositoryPort.save(category);

        Product product = new Product(
                UUID.randomUUID(),
                companyB,
                "SKU-006",
                "Laptop",
                "Business laptop",
                new BigDecimal("999.99"),
                categoryId,
                true
        );

        assertThrows(DataIntegrityViolationException.class, () ->
                productJpaRepository.saveAndFlush(ProductMapper.toEntity(product))
        );
    }
}
