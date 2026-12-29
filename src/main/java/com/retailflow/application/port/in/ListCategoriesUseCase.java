package com.retailflow.application.port.in;

import com.retailflow.domain.model.Category;

import java.util.List;
import java.util.UUID;

public interface ListCategoriesUseCase {

    List<Category> listCategories(UUID companyId);
}
