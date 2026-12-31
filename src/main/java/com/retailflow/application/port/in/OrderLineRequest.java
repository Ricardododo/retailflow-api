package com.retailflow.application.port.in;

import java.util.UUID;

public record OrderLineRequest(
        UUID productId,
        int quantity
) {
}
