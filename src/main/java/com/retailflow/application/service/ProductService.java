package com.retailflow.application.service;

import com.retailflow.application.exception.DuplicateProductSkuException;
import com.retailflow.application.exception.ProductNotFoundException;
import com.retailflow.application.port.in.*;
import com.retailflow.application.port.out.ProductRepositoryPort;
import com.retailflow.domain.model.Product;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.UUID;
import java.util.List;

@Service
public class ProductService implements CreateProductUseCase, UpdateProductUseCase, DeactivateProductUseCase, ListProductsUseCase, GetProductByIdUseCase {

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
            throw new DuplicateProductSkuException(
                    "A product with this SKU already exists for the company"
            );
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
                .findByCompanyIdAndId(companyId, productId)
                .orElseThrow(() -> new ProductNotFoundException("Product not found"));

        product.update(name, description, price);

        return repositoryPort.save(product);
    }

    @Override
    public void deactivateProduct(
            UUID companyId,
            UUID productId
    ) {
        Product product = repositoryPort
                .findByCompanyIdAndId(companyId, productId)
                .orElseThrow(() -> new ProductNotFoundException("Product not found"));

        product.deactivate();

        repositoryPort.save(product);
    }

    @Override
    public List<Product> listProducts(UUID companyId) {
        return repositoryPort.findAllByCompanyId(companyId);
    }

    @Override
    public Product getProductById(UUID companyId, UUID productId) {
        return repositoryPort.findByCompanyIdAndId(companyId, productId)
                .orElseThrow(() -> new ProductNotFoundException("Product not found"));
    }
}
