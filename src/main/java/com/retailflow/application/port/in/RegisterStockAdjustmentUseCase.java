package com.retailflow.application.port.in;

import com.retailflow.domain.model.StockMovement;

import java.util.UUID;

public interface RegisterStockAdjustmentUseCase {

    StockMovement registerStockAdjustment(
            UUID companyId,
            UUID productId,
            int quantityChange,
            String reason
    );
}
