package com.retailflow.infrastructure.adapter.in.web.dto;

import java.math.BigDecimal;
import java.util.UUID;

public record OrderLineResponse(

        UUID productId,
        int quantity,
        BigDecimal unitPrice,
        BigDecimal lineAmount

) {
}
