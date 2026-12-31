package com.retailflow.infrastructure.adapter.in.web.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record StockOutboundRequest(

        @NotNull
        @Min(1)
        Integer quantity,

        @Size(max = 500)
        String reason
) {
}
