package com.retailflow.application.service;

import com.retailflow.application.port.in.CreateProductUseCase;
import com.retailflow.application.port.in.DeactivateProductUseCase;
import com.retailflow.application.port.in.UpdateProductUseCase;
import com.retailflow.application.port.out.ProductRepositoryPort;
import com.retailflow.domain.model.Product;

import java.math.BigDecimal;
import java.util.UUID;

public class ProductService implements CreateProductUseCase, UpdateProductUseCase, DeactivateProductUseCase {

    private final ProductRepositoryPort repositoryPort;

    public ProductService(ProductRepositoryPort repositoryPort) {
        this.repositoryPort = repositoryPort;
    }

    @Override
    public Product createProduct(
            UUID companyId,
            String sku,
            String name,
            String description,
            BigDecimal price
    ) {
        if (repositoryPort.existsByCompanyIdAndSku(companyId, sku)){
            throw new IllegalArgumentException("A product with this SKU already exists for the company");
        }

        Product product = new Product(
                UUID.randomUUID(),
                companyId,
                sku,
                name,
                description,
                price,
                true
        );
        return repositoryPort.save(product);
    }

    @Override
    public Product updateProduct(
            UUID companyId,
            UUID productId,
            String name,
            String description,
            BigDecimal price
    ) {
        Product product = repositoryPort
                .findByCompanyIdAndID(companyId, productId)
                .orElseThrow(() -> new IllegalArgumentException("Product not found"));

        product.update(name, description, price);

        return repositoryPort.save(product);
    }

    @Override
    public void deactivateProduct(
            UUID companyId,
            UUID productId
    ) {
        Product product = repositoryPort
                .findByCompanyIdAndID(companyId, productId)
                .orElseThrow(() -> new IllegalArgumentException("Product not found"));

        product.deactivate();

        repositoryPort.save(product);
    }
}
