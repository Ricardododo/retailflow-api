package com.retailflow.application.port.in;

import com.retailflow.domain.model.Category;

import java.util.UUID;

public interface CreateCategoryUseCase {

    Category createCategory(UUID companyId, String name, String description);
}
