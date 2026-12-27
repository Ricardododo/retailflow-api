package com.retailflow.application.port.in;

import com.retailflow.domain.model.Product;

import java.util.List;
import java.util.UUID;

public interface ListProductsUseCase {

    List<Product> listProducts(UUID companyId);
}
