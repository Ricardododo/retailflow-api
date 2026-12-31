package com.retailflow.infrastructure.adapter.in.web.dto;

import java.time.LocalDateTime;
import java.util.UUID;

public record StockMovementResponse(

        UUID id,
        UUID companyId,
        UUID productId,
        String type,
        int quantityChange,
        int resultingStock,
        LocalDateTime occurredAt,
        String reason
) {
}
