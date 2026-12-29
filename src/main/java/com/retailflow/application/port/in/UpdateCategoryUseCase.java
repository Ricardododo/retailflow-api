package com.retailflow.application.port.in;

import com.retailflow.domain.model.Category;

import java.util.UUID;

public interface UpdateCategoryUseCase {

    Category updateCategory(
            UUID companyId,
            UUID categoryId,
            String name,
            String description
    );
}
