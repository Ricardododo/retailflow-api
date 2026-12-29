package com.retailflow.infrastructure.adapter.out.persistence;

import com.retailflow.application.port.out.CategoryRepositoryPort;
import com.retailflow.domain.model.Category;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public class CategoryPersistenceAdapter implements CategoryRepositoryPort {

    private final CategoryJpaRepository categoryJpaRepository;

    public CategoryPersistenceAdapter(CategoryJpaRepository categoryJpaRepository) {
        this.categoryJpaRepository = categoryJpaRepository;
    }

    @Override
    public Category save(Category category) {
        CategoryEntity entity = CategoryMapper.toEntity(category);
        CategoryEntity savedEntity = categoryJpaRepository.save(entity);
        return CategoryMapper.toDomain(savedEntity);
    }

    @Override
    public Optional<Category> findByCompanyIdAndId(UUID companyId, UUID categoryId) {
        return categoryJpaRepository
                .findByCompanyIdAndId(companyId, categoryId)
                .map(CategoryMapper::toDomain);
    }

    @Override
    public boolean existsByCompanyIdAndName(UUID companyId, String name) {
        return categoryJpaRepository.existsByCompanyIdAndName(companyId, name);
    }

    @Override
    public boolean existsByCompanyIdAndNameAndIdNot(UUID companyId, String name, UUID categoryId) {
        return categoryJpaRepository.existsByCompanyIdAndNameAndIdNot(
                companyId,
                name,
                categoryId
        );
    }

    @Override
    public List<Category> findAllByCompanyId(UUID companyId) {
        return categoryJpaRepository.findAllByCompanyId(companyId)
                .stream()
                .map(CategoryMapper::toDomain)
                .toList();
    }
}
