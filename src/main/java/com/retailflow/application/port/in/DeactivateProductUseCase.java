package com.retailflow.application.port.in;

import java.util.UUID;

public interface DeactivateProductUseCase {

    void deactivateProduct(UUID companyId, UUID productId);
}
