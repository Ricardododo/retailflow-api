package com.retailflow.infrastructure.adapter.in.web.dto;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record StockAdjustmentRequest(

        @NotNull
        Integer quantityChange,

        @Size(max = 500)
        String reason
) {

    @JsonIgnore
    @AssertTrue(message = "quantityChange must not be zero")
    public boolean isQuantityChangeNonZero() {
        return quantityChange == null || quantityChange != 0;
    }
}
