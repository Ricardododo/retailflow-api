package com.retailflow.infrastructure.adapter.in.web.dto;

import com.retailflow.domain.model.Product;

public class ProductWebMapper {

    private ProductWebMapper() {
    }

    public static ProductResponse toResponse(Product product) {
        return new ProductResponse(
                product.getId(),
                product.getCompanyId(),
                product.getSku(),
                product.getName(),
                product.getDescription(),
                product.getPrice(),
                product.getCategoryId(),
                product.isActive()
        );
    }
}
