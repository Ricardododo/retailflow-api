package com.retailflow.application.service;

import com.retailflow.application.exception.CategoryNotFoundException;
import com.retailflow.application.exception.DuplicateCategoryNameException;
import com.retailflow.application.port.out.CategoryRepositoryPort;
import com.retailflow.domain.model.Category;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class CategoryServiceTest {

    @Mock
    private CategoryRepositoryPort categoryRepository;

    private CategoryService categoryService;

    private UUID companyId;
    private UUID categoryId;

    @BeforeEach
    void setUp() {
        categoryService = new CategoryService(categoryRepository);
        companyId = UUID.randomUUID();
        categoryId = UUID.randomUUID();
    }

    @Test
    void shouldCreateCategoryWhenNameDoesNotExist() {
        when(categoryRepository.existsByCompanyIdAndName(companyId, "Electronics"))
                .thenReturn(false);
        when(categoryRepository.save(any(Category.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        Category result = categoryService.createCategory(
                companyId,
                "Electronics",
                "Electronic products"
        );

        assertNotNull(result.getId());
        assertEquals(companyId, result.getCompanyId());
        assertEquals("Electronics", result.getName());
        assertEquals("Electronic products", result.getDescription());
        assertTrue(result.isActive());

        verify(categoryRepository).save(any(Category.class));
    }

    @Test
    void shouldThrowExceptionWhenCreatingCategoryWithExistingName() {
        when(categoryRepository.existsByCompanyIdAndName(companyId, "Electronics"))
                .thenReturn(true);

        assertThrows(DuplicateCategoryNameException.class, () ->
                categoryService.createCategory(
                        companyId,
                        "Electronics",
                        "Electronic products"
                )
        );

        verify(categoryRepository, never()).save(any(Category.class));
    }

    @Test
    void shouldUpdateCategoryWhenCategoryExists() {
        Category category = new Category(
                categoryId,
                companyId,
                "Electronics",
                "Old description",
                true
        );

        when(categoryRepository.findByCompanyIdAndId(companyId, categoryId))
                .thenReturn(Optional.of(category));
        when(categoryRepository.existsByCompanyIdAndNameAndIdNot(
                companyId,
                "Technology",
                categoryId
        )).thenReturn(false);
        when(categoryRepository.save(category)).thenReturn(category);

        Category result = categoryService.updateCategory(
                companyId,
                categoryId,
                "Technology",
                "New description"
        );

        assertEquals("Technology", result.getName());
        assertEquals("New description", result.getDescription());

        verify(categoryRepository).save(category);
    }

    @Test
    void shouldThrowExceptionWhenUpdatingNonExistingCategory() {
        when(categoryRepository.findByCompanyIdAndId(companyId, categoryId))
                .thenReturn(Optional.empty());

        assertThrows(CategoryNotFoundException.class, () ->
                categoryService.updateCategory(
                        companyId,
                        categoryId,
                        "Technology",
                        "New description"
                )
        );

        verify(categoryRepository, never()).save(any(Category.class));
    }

    @Test
    void shouldThrowExceptionWhenUpdatingCategoryWithExistingName() {
        Category category = new Category(
                categoryId,
                companyId,
                "Electronics",
                "Electronic products",
                true
        );

        when(categoryRepository.findByCompanyIdAndId(companyId, categoryId))
                .thenReturn(Optional.of(category));
        when(categoryRepository.existsByCompanyIdAndNameAndIdNot(
                companyId,
                "Technology",
                categoryId
        )).thenReturn(true);

        assertThrows(DuplicateCategoryNameException.class, () ->
                categoryService.updateCategory(
                        companyId,
                        categoryId,
                        "Technology",
                        "New description"
                )
        );

        assertEquals("Electronics", category.getName());
        verify(categoryRepository, never()).save(any(Category.class));
    }

    @Test
    void shouldDeactivateCategoryWhenCategoryExists() {
        Category category = new Category(
                categoryId,
                companyId,
                "Electronics",
                "Electronic products",
                true
        );

        when(categoryRepository.findByCompanyIdAndId(companyId, categoryId))
                .thenReturn(Optional.of(category));

        categoryService.deactivateCategory(companyId, categoryId);

        assertFalse(category.isActive());
        verify(categoryRepository).save(category);
    }

    @Test
    void shouldThrowExceptionWhenDeactivatingNonExistingCategory() {
        when(categoryRepository.findByCompanyIdAndId(companyId, categoryId))
                .thenReturn(Optional.empty());

        assertThrows(CategoryNotFoundException.class, () ->
                categoryService.deactivateCategory(companyId, categoryId)
        );

        verify(categoryRepository, never()).save(any(Category.class));
    }

    @Test
    void shouldListCategoriesForCompany() {
        Category firstCategory = new Category(
                UUID.randomUUID(),
                companyId,
                "Electronics",
                "Electronic products",
                true
        );
        Category secondCategory = new Category(
                UUID.randomUUID(),
                companyId,
                "Furniture",
                "Home furniture",
                true
        );
        List<Category> categories = List.of(firstCategory, secondCategory);

        when(categoryRepository.findAllByCompanyId(companyId))
                .thenReturn(categories);

        List<Category> result = categoryService.listCategories(companyId);

        assertEquals(2, result.size());
        assertEquals("Electronics", result.get(0).getName());
        assertEquals("Furniture", result.get(1).getName());

        verify(categoryRepository).findAllByCompanyId(companyId);
    }

    @Test
    void shouldGetCategoryByIdWhenCategoryExists() {
        Category category = new Category(
                categoryId,
                companyId,
                "Electronics",
                "Electronic products",
                true
        );

        when(categoryRepository.findByCompanyIdAndId(companyId, categoryId))
                .thenReturn(Optional.of(category));

        Category result = categoryService.getCategoryById(companyId, categoryId);

        assertEquals(categoryId, result.getId());
        assertEquals(companyId, result.getCompanyId());
        assertEquals("Electronics", result.getName());

        verify(categoryRepository).findByCompanyIdAndId(companyId, categoryId);
    }

    @Test
    void shouldThrowExceptionWhenGettingNonExistingCategory() {
        when(categoryRepository.findByCompanyIdAndId(companyId, categoryId))
                .thenReturn(Optional.empty());

        assertThrows(CategoryNotFoundException.class, () ->
                categoryService.getCategoryById(companyId, categoryId)
        );

        verify(categoryRepository).findByCompanyIdAndId(companyId, categoryId);
    }

    @Test
    void shouldRejectNullCompanyIdOnCategoryOperations() {
        assertThrows(IllegalArgumentException.class, () ->
                categoryService.createCategory(null, "Electronics", "Electronic products")
        );
        assertThrows(IllegalArgumentException.class, () ->
                categoryService.listCategories(null)
        );
        assertThrows(IllegalArgumentException.class, () ->
                categoryService.getCategoryById(null, categoryId)
        );
        assertThrows(IllegalArgumentException.class, () ->
                categoryService.updateCategory(null, categoryId, "Technology", "New description")
        );
        assertThrows(IllegalArgumentException.class, () ->
                categoryService.deactivateCategory(null, categoryId)
        );

        verifyNoInteractions(categoryRepository);
    }

    @Test
    void shouldRejectNullCategoryIdOnCategoryLookupAndMutation() {
        assertThrows(IllegalArgumentException.class, () ->
                categoryService.getCategoryById(companyId, null)
        );
        assertThrows(IllegalArgumentException.class, () ->
                categoryService.updateCategory(companyId, null, "Technology", "New description")
        );
        assertThrows(IllegalArgumentException.class, () ->
                categoryService.deactivateCategory(companyId, null)
        );

        verifyNoInteractions(categoryRepository);
    }
}
