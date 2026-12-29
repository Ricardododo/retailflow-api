package com.retailflow.application.service;

import com.retailflow.application.exception.CategoryNotFoundException;
import com.retailflow.application.exception.DuplicateCategoryNameException;
import com.retailflow.application.port.in.*;
import com.retailflow.application.port.out.CategoryRepositoryPort;
import com.retailflow.domain.model.Category;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.UUID;

@Service
public class CategoryService implements CreateCategoryUseCase, UpdateCategoryUseCase, DeactivateCategoryUseCase, ListCategoriesUseCase, GetCategoryByIdUseCase {

    private final CategoryRepositoryPort repositoryPort;

    public CategoryService(CategoryRepositoryPort repositoryPort) {
        this.repositoryPort = repositoryPort;
    }

    @Override
    public Category createCategory(
            UUID companyId,
            String name,
            String description
    ) {
        if (repositoryPort.existsByCompanyIdAndName(companyId, name)) {
            throw new DuplicateCategoryNameException(
                    "A category with this name already exists for the company"
            );
        }

        Category category = new Category(
                UUID.randomUUID(),
                companyId,
                name,
                description,
                true
        );
        return repositoryPort.save(category);
    }

    @Override
    public Category updateCategory(
            UUID companyId,
            UUID categoryId,
            String name,
            String description
    ) {
        Category category = repositoryPort
                .findByCompanyIdAndId(companyId, categoryId)
                .orElseThrow(() -> new CategoryNotFoundException("Category not found"));

        if (repositoryPort.existsByCompanyIdAndNameAndIdNot(companyId, name, categoryId)) {
            throw new DuplicateCategoryNameException(
                    "A category with this name already exists for the company"
            );
        }

        category.update(name, description);

        return repositoryPort.save(category);
    }

    @Override
    public void deactivateCategory(
            UUID companyId,
            UUID categoryId
    ) {
        Category category = repositoryPort
                .findByCompanyIdAndId(companyId, categoryId)
                .orElseThrow(() -> new CategoryNotFoundException("Category not found"));

        category.deactivate();

        repositoryPort.save(category);
    }

    @Override
    public List<Category> listCategories(UUID companyId) {
        return repositoryPort.findAllByCompanyId(companyId);
    }

    @Override
    public Category getCategoryById(UUID companyId, UUID categoryId) {
        return repositoryPort.findByCompanyIdAndId(companyId, categoryId)
                .orElseThrow(() -> new CategoryNotFoundException("Category not found"));
    }
}
