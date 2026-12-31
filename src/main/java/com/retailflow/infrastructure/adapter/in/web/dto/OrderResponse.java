package com.retailflow.infrastructure.adapter.in.web.dto;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

public record OrderResponse(

        UUID id,
        UUID companyId,
        UUID customerId,
        List<OrderLineResponse> lines,
        BigDecimal totalAmount

) {
}
