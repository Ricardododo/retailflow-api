package com.retailflow.infrastructure.adapter.in.web.dto;

import com.fasterxml.jackson.annotation.JsonValue;

import java.util.List;

public record StockMovementListResponse(
        List<StockMovementResponse> movements
) {

    @JsonValue
    public List<StockMovementResponse> asList() {
        return movements;
    }
}
