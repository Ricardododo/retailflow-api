package com.retailflow.application.port.in;

import java.util.UUID;

public interface DeactivateCategoryUseCase {

    void deactivateCategory(UUID companyId, UUID categoryId);
}
