package com.retailflow.infrastructure.adapter.in.web.dto;

import com.retailflow.domain.model.Category;

public class CategoryWebMapper {

    private CategoryWebMapper() {
    }

    public static CategoryResponse toResponse(Category category) {
        return new CategoryResponse(
                category.getId(),
                category.getCompanyId(),
                category.getName(),
                category.getDescription(),
                category.isActive()
        );
    }
}
