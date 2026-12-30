package com.retailflow.application.port.in;

import com.retailflow.domain.model.StockMovement;

import java.util.List;
import java.util.UUID;

public interface ListStockMovementsUseCase {

    List<StockMovement> listStockMovements(UUID companyId, UUID productId);
}
