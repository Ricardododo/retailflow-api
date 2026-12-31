package com.retailflow.infrastructure.adapter.in.web.dto;

import java.util.UUID;

public record InventoryResponse(

        UUID id,
        UUID companyId,
        UUID productId,
        int quantity
) {
}
