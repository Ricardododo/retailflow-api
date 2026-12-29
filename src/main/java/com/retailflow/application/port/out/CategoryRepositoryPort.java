package com.retailflow.application.port.out;

import com.retailflow.domain.model.Category;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface CategoryRepositoryPort {

    Category save(Category category);

    Optional<Category> findByCompanyIdAndId(UUID companyId, UUID categoryId);

    boolean existsByCompanyIdAndName(UUID companyId, String name);

    boolean existsByCompanyIdAndNameAndIdNot(UUID companyId, String name, UUID categoryId);

    List<Category> findAllByCompanyId(UUID companyId);
}
