package com.retailflow.application.port.in;

import com.retailflow.domain.model.StockMovement;

import java.util.UUID;

public interface RegisterInboundStockUseCase {

    StockMovement registerInbound(
            UUID companyId,
            UUID productId,
            int quantity,
            String reason
    );
}
