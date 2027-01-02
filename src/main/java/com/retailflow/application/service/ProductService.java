package com.retailflow.application.service;

import com.retailflow.application.exception.DuplicateProductSkuException;
import com.retailflow.application.exception.InvalidProductCategoryException;
import com.retailflow.application.exception.ProductNotFoundException;
import com.retailflow.application.port.in.*;
import com.retailflow.application.port.out.CategoryRepositoryPort;
import com.retailflow.application.port.out.ProductRepositoryPort;
import com.retailflow.domain.model.Category;
import com.retailflow.domain.model.Product;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.UUID;
import java.util.List;

@Service
public class ProductService implements CreateProductUseCase, UpdateProductUseCase, DeactivateProductUseCase, ListProductsUseCase, GetProductByIdUseCase {

    private final ProductRepositoryPort repositoryPort;
    private final CategoryRepositoryPort categoryRepositoryPort;

    public ProductService(
            ProductRepositoryPort repositoryPort,
            CategoryRepositoryPort categoryRepositoryPort
    ) {
        this.repositoryPort = repositoryPort;
        this.categoryRepositoryPort = categoryRepositoryPort;
    }

    @Override
    public Product createProduct(
            UUID companyId,
            String sku,
            String name,
            String description,
            BigDecimal price,
            UUID categoryId
    ) {
        validateCompanyId(companyId);

        if (repositoryPort.existsByCompanyIdAndSku(companyId, sku)){
            throw new DuplicateProductSkuException(
                    "A product with this SKU already exists for the company"
            );
        }

        validateCategory(companyId, categoryId);

        Product product = new Product(
                UUID.randomUUID(),
                companyId,
                sku,
                name,
                description,
                price,
                categoryId,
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
            BigDecimal price,
            UUID categoryId
    ) {
        validateCompanyId(companyId);
        validateProductId(productId);

        Product product = repositoryPort
                .findByCompanyIdAndId(companyId, productId)
                .orElseThrow(() -> new ProductNotFoundException("Product not found"));

        validateCategory(companyId, categoryId);

        product.update(name, description, price, categoryId);

        return repositoryPort.save(product);
    }

    @Override
    public void deactivateProduct(
            UUID companyId,
            UUID productId
    ) {
        validateCompanyId(companyId);
        validateProductId(productId);

        Product product = repositoryPort
                .findByCompanyIdAndId(companyId, productId)
                .orElseThrow(() -> new ProductNotFoundException("Product not found"));

        product.deactivate();

        repositoryPort.save(product);
    }

    @Override
    public List<Product> listProducts(UUID companyId) {
        validateCompanyId(companyId);

        return repositoryPort.findAllByCompanyId(companyId);
    }

    @Override
    public Product getProductById(UUID companyId, UUID productId) {
        validateCompanyId(companyId);
        validateProductId(productId);

        return repositoryPort.findByCompanyIdAndId(companyId, productId)
                .orElseThrow(() -> new ProductNotFoundException("Product not found"));
    }

    private void validateCompanyId(UUID companyId) {
        if (companyId == null) {
            throw new IllegalArgumentException("Company ID cannot be null");
        }
    }

    private void validateProductId(UUID productId) {
        if (productId == null) {
            throw new IllegalArgumentException("Product ID cannot be null");
        }
    }

    private void validateCategory(UUID companyId, UUID categoryId) {
        if (categoryId == null) {
            return;
        }

        Category category = categoryRepositoryPort
                .findByCompanyIdAndId(companyId, categoryId)
                .orElseThrow(() -> new InvalidProductCategoryException(
                        "Product category not found for the company"
                ));

        if (!category.isActive()) {
            throw new InvalidProductCategoryException(
                    "Product category must be active"
            );
        }
    }
}
