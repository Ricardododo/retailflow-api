package com.retailflow.application.port.in;

import com.retailflow.domain.model.Product;

import java.math.BigDecimal;
import java.util.UUID;

public interface UpdateProductUseCase {

    Product updateProduct(
            UUID companyId,
            UUID productId,
            String name,
            String description,
            BigDecimal price,
            UUID categoryId
    );
}
