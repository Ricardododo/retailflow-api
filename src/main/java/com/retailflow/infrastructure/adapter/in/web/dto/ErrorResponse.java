package com.retailflow.infrastructure.adapter.in.web.dto;

public record ErrorResponse(

        int status,
        String code,
        String message
) {
}
