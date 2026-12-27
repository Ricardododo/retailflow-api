package com.retailflow.infrastructure.adapter.out.persistence;

import com.retailflow.application.port.out.ProductRepositoryPort;
import com.retailflow.domain.model.Product;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public class ProductPersistenceAdapter implements ProductRepositoryPort {

    private final ProductJpaRepository productJpaRepository;

    public ProductPersistenceAdapter(ProductJpaRepository productJpaRepository) {
        this.productJpaRepository = productJpaRepository;
    }

    @Override
    public Product save(Product product) {
        ProductEntity entity = ProductMapper.toEntity(product);
        ProductEntity savedEntity = productJpaRepository.save(entity);
        return ProductMapper.toDomain(savedEntity);
    }

    @Override
    public Optional<Product> findByCompanyIdAndId(UUID companyId, UUID productId) {
        return productJpaRepository
                .findByCompanyIdAndId(companyId, productId)
                .map(ProductMapper::toDomain);
    }

    @Override
    public boolean existsByCompanyIdAndSku(UUID companyId, String sku) {
        return productJpaRepository.existsByCompanyIdAndSku(companyId, sku);
    }

    @Override
    public List<Product> findAllByCompanyId(UUID companyId) {
        return productJpaRepository.findAllByCompanyId(companyId)
                .stream()
                .map(ProductMapper::toDomain)
                .toList();
    }
}
