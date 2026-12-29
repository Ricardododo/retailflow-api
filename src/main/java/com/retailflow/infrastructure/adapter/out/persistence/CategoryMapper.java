package com.retailflow.infrastructure.adapter.out.persistence;

import com.retailflow.domain.model.Category;

public class CategoryMapper {

    private CategoryMapper() {
    }

    public static CategoryEntity toEntity(Category category) {
        return new CategoryEntity(
                category.getId(),
                category.getCompanyId(),
                category.getName(),
                category.getDescription(),
                category.isActive()
        );
    }

    public static Category toDomain(CategoryEntity entity) {
        return new Category(
                entity.getId(),
                entity.getCompanyId(),
                entity.getName(),
                entity.getDescription(),
                entity.isActive()
        );
    }
}
