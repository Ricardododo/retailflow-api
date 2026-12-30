package com.retailflow.infrastructure.adapter.in.web.dto;

import java.util.UUID;

public record CategoryResponse(

        UUID id,
        UUID companyId,
        String name,
        String description,
        boolean active
) {
}
