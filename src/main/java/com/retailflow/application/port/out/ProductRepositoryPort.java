package com.retailflow.application.port.out;

import com.retailflow.domain.model.Product;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ProductRepositoryPort {

    Product save(Product product);

    Optional<Product> findByCompanyIdAndId(UUID companyId, UUID productId);

    boolean existsByCompanyIdAndSku(UUID companyId, String sku);

    List<Product> findAllByCompanyId(UUID companyId);
}
