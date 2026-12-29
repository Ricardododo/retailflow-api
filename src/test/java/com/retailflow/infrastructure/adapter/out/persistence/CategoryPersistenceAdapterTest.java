package com.retailflow.infrastructure.adapter.out.persistence;

import com.retailflow.application.port.out.CategoryRepositoryPort;
import com.retailflow.domain.model.Category;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@Transactional
public class CategoryPersistenceAdapterTest {

    @Autowired
    private CategoryRepositoryPort categoryRepositoryPort;

    @Autowired
    private CategoryJpaRepository categoryJpaRepository;

    @Test
    void shouldSaveAndRetrieveCategory() {
        UUID companyId = UUID.randomUUID();
        UUID categoryId = UUID.randomUUID();

        Category category = new Category(
                categoryId,
                companyId,
                "Electronics",
                "Electronic products",
                true
        );

        categoryRepositoryPort.save(category);

        Category retrieved = categoryRepositoryPort
                .findByCompanyIdAndId(companyId, categoryId)
                .orElseThrow();

        assertEquals(categoryId, retrieved.getId());
        assertEquals(companyId, retrieved.getCompanyId());
        assertEquals("Electronics", retrieved.getName());
        assertEquals("Electronic products", retrieved.getDescription());
        assertTrue(retrieved.isActive());
    }

    @Test
    void shouldNotRetrieveCategoryFromAnotherCompany() {
        UUID companyId = UUID.randomUUID();
        UUID anotherCompanyId = UUID.randomUUID();
        UUID categoryId = UUID.randomUUID();

        Category category = new Category(
                categoryId,
                companyId,
                "Electronics",
                "Electronic products",
                true
        );

        categoryRepositoryPort.save(category);

        assertTrue(categoryRepositoryPort
                .findByCompanyIdAndId(anotherCompanyId, categoryId)
                .isEmpty());
    }

    @Test
    void shouldListCategoriesForCompanyOnly() {
        UUID companyId = UUID.randomUUID();
        UUID anotherCompanyId = UUID.randomUUID();

        categoryRepositoryPort.save(new Category(
                UUID.randomUUID(),
                companyId,
                "Electronics",
                "Electronic products",
                true
        ));
        categoryRepositoryPort.save(new Category(
                UUID.randomUUID(),
                companyId,
                "Furniture",
                "Home furniture",
                true
        ));
        categoryRepositoryPort.save(new Category(
                UUID.randomUUID(),
                anotherCompanyId,
                "Electronics",
                "Other company category",
                true
        ));

        List<Category> categories = categoryRepositoryPort.findAllByCompanyId(companyId);

        assertEquals(2, categories.size());
        assertTrue(categories.stream().allMatch(category ->
                category.getCompanyId().equals(companyId)
        ));
    }

    @Test
    void shouldCheckNameUniquenessWithinCompany() {
        UUID companyId = UUID.randomUUID();
        UUID anotherCompanyId = UUID.randomUUID();
        UUID categoryId = UUID.randomUUID();

        Category category = new Category(
                categoryId,
                companyId,
                "Electronics",
                null,
                true
        );

        assertFalse(categoryRepositoryPort.existsByCompanyIdAndName(companyId, "Electronics"));

        categoryRepositoryPort.save(category);

        assertTrue(categoryRepositoryPort.existsByCompanyIdAndName(companyId, "Electronics"));
        assertFalse(categoryRepositoryPort.existsByCompanyIdAndName(anotherCompanyId, "Electronics"));
        assertFalse(categoryRepositoryPort.existsByCompanyIdAndNameAndIdNot(
                companyId,
                "Electronics",
                categoryId
        ));
        assertTrue(categoryRepositoryPort.existsByCompanyIdAndNameAndIdNot(
                companyId,
                "Electronics",
                UUID.randomUUID()
        ));
    }

    @Test
    void shouldEnforceUniqueNameWithinCompany() {
        UUID companyId = UUID.randomUUID();

        Category firstCategory = new Category(
                UUID.randomUUID(),
                companyId,
                "Electronics",
                "First category",
                true
        );

        Category duplicateCategory = new Category(
                UUID.randomUUID(),
                companyId,
                "Electronics",
                "Duplicate category",
                true
        );

        categoryJpaRepository.saveAndFlush(CategoryMapper.toEntity(firstCategory));

        assertThrows(DataIntegrityViolationException.class, () ->
                categoryJpaRepository.saveAndFlush(CategoryMapper.toEntity(duplicateCategory))
        );
    }

    @Test
    void shouldAllowSameNameForDifferentCompanies() {
        Category firstCategory = new Category(
                UUID.randomUUID(),
                UUID.randomUUID(),
                "Electronics",
                "First category",
                true
        );

        Category secondCategory = new Category(
                UUID.randomUUID(),
                UUID.randomUUID(),
                "Electronics",
                "Second category",
                true
        );

        assertDoesNotThrow(() -> {
            categoryJpaRepository.saveAndFlush(CategoryMapper.toEntity(firstCategory));
            categoryJpaRepository.saveAndFlush(CategoryMapper.toEntity(secondCategory));
        });
    }

    @Test
    void shouldUpdateAndDeactivateCategory() {
        UUID companyId = UUID.randomUUID();
        UUID categoryId = UUID.randomUUID();

        categoryRepositoryPort.save(new Category(
                categoryId,
                companyId,
                "Electronics",
                "Old description",
                true
        ));

        Category updated = categoryRepositoryPort.save(new Category(
                categoryId,
                companyId,
                "Technology",
                "New description",
                false
        ));

        Category retrieved = categoryRepositoryPort
                .findByCompanyIdAndId(companyId, categoryId)
                .orElseThrow();

        assertEquals("Technology", updated.getName());
        assertFalse(updated.isActive());
        assertEquals("Technology", retrieved.getName());
        assertEquals("New description", retrieved.getDescription());
        assertFalse(retrieved.isActive());
    }
}
