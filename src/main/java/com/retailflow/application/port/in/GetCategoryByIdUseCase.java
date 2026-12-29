package com.retailflow.application.port.in;

import com.retailflow.domain.model.Category;

import java.util.UUID;

public interface GetCategoryByIdUseCase {

    Category getCategoryById(UUID companyId, UUID categoryId);
}
