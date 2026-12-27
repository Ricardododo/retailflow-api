package com.retailflow.application.port.in;

import com.retailflow.domain.model.Product;
import java.util.UUID;

public interface GetProductByIdUseCase {

    Product getProductById(UUID companyId, UUID productId);
}
