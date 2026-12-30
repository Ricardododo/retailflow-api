package com.retailflow.application.port.in;

import com.retailflow.domain.model.Inventory;

import java.util.UUID;

public interface GetInventoryUseCase {

    Inventory getInventory(UUID companyId, UUID productId);
}
