package com.retailflow.infrastructure.adapter.in.web.dto;

import java.time.Instant;
import java.util.UUID;

public record StockMovementResponse(

        UUID id,
        UUID companyId,
        UUID productId,
        String type,
        int quantityChange,
        int resultingStock,
        Instant occurredAt,
        String reason
) {
}
