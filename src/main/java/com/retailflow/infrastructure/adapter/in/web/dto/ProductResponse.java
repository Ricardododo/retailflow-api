package com.retailflow.infrastructure.adapter.in.web.dto;

import java.math.BigDecimal;
import java.util.UUID;

public record ProductResponse(

        UUID id,
        UUID companyId,
        String sku,
        String name,
        String description,
        BigDecimal price,
        UUID categoryId,
        boolean active
) {
}
