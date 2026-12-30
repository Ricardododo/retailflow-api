package com.retailflow.application.port.in;

import com.retailflow.domain.model.Product;

import java.math.BigDecimal;
import java.util.UUID;

public interface CreateProductUseCase {

    Product createProduct(
            UUID companyId,
            String sku,
            String name,
            String description,
            BigDecimal price,
            UUID categoryId
    );
}
