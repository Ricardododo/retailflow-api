package com.retailflow.infrastructure.adapter.in.web.dto;

import java.util.UUID;

public record CustomerResponse(

        UUID id,
        UUID companyId,
        String name,
        String email,
        String phone
) {
}
