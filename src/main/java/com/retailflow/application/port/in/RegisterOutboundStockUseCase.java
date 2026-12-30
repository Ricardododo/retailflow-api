package com.retailflow.application.port.in;

import com.retailflow.domain.model.StockMovement;

import java.util.UUID;

public interface RegisterOutboundStockUseCase {

    StockMovement registerOutbound(
            UUID companyId,
            UUID productId,
            int quantity,
            String reason
    );
}
