package com.retailflow.infrastructure.adapter.in.web;

import com.retailflow.application.port.in.GetInventoryUseCase;
import com.retailflow.application.port.in.ListStockMovementsUseCase;
import com.retailflow.application.port.in.RegisterInboundStockUseCase;
import com.retailflow.application.port.in.RegisterOutboundStockUseCase;
import com.retailflow.application.port.in.RegisterStockAdjustmentUseCase;
import com.retailflow.domain.model.Inventory;
import com.retailflow.domain.model.StockMovement;
import com.retailflow.infrastructure.adapter.in.web.dto.InventoryResponse;
import com.retailflow.infrastructure.adapter.in.web.dto.InventoryWebMapper;
import com.retailflow.infrastructure.adapter.in.web.dto.StockAdjustmentRequest;
import com.retailflow.infrastructure.adapter.in.web.dto.StockInboundRequest;
import com.retailflow.infrastructure.adapter.in.web.dto.StockMovementListResponse;
import com.retailflow.infrastructure.adapter.in.web.dto.StockMovementResponse;
import com.retailflow.infrastructure.adapter.in.web.dto.StockOutboundRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/inventory/products")
public class InventoryController {

    private final GetInventoryUseCase getInventoryUseCase;
    private final RegisterInboundStockUseCase registerInboundStockUseCase;
    private final RegisterOutboundStockUseCase registerOutboundStockUseCase;
    private final RegisterStockAdjustmentUseCase registerStockAdjustmentUseCase;
    private final ListStockMovementsUseCase listStockMovementsUseCase;

    public InventoryController(
            GetInventoryUseCase getInventoryUseCase,
            RegisterInboundStockUseCase registerInboundStockUseCase,
            RegisterOutboundStockUseCase registerOutboundStockUseCase,
            RegisterStockAdjustmentUseCase registerStockAdjustmentUseCase,
            ListStockMovementsUseCase listStockMovementsUseCase
    ) {
        this.getInventoryUseCase = getInventoryUseCase;
        this.registerInboundStockUseCase = registerInboundStockUseCase;
        this.registerOutboundStockUseCase = registerOutboundStockUseCase;
        this.registerStockAdjustmentUseCase = registerStockAdjustmentUseCase;
        this.listStockMovementsUseCase = listStockMovementsUseCase;
    }

    @GetMapping("/{productId}")
    public ResponseEntity<InventoryResponse> getInventory(
            @RequestHeader("X-Company-Id") UUID companyId,
            @PathVariable UUID productId
    ) {
        Inventory inventory = getInventoryUseCase.getInventory(companyId, productId);

        return ResponseEntity.ok(InventoryWebMapper.toInventoryResponse(inventory));
    }

    @PostMapping("/{productId}/movements/inbound")
    public ResponseEntity<StockMovementResponse> registerInbound(
            @RequestHeader("X-Company-Id") UUID companyId,
            @PathVariable UUID productId,
            @Valid @RequestBody StockInboundRequest request
    ) {
        StockMovement movement = registerInboundStockUseCase.registerInbound(
                companyId,
                productId,
                request.quantity(),
                request.reason()
        );

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(InventoryWebMapper.toStockMovementResponse(movement));
    }

    @PostMapping("/{productId}/movements/outbound")
    public ResponseEntity<StockMovementResponse> registerOutbound(
            @RequestHeader("X-Company-Id") UUID companyId,
            @PathVariable UUID productId,
            @Valid @RequestBody StockOutboundRequest request
    ) {
        StockMovement movement = registerOutboundStockUseCase.registerOutbound(
                companyId,
                productId,
                request.quantity(),
                request.reason()
        );

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(InventoryWebMapper.toStockMovementResponse(movement));
    }

    @PostMapping("/{productId}/movements/adjustment")
    public ResponseEntity<StockMovementResponse> registerStockAdjustment(
            @RequestHeader("X-Company-Id") UUID companyId,
            @PathVariable UUID productId,
            @Valid @RequestBody StockAdjustmentRequest request
    ) {
        StockMovement movement = registerStockAdjustmentUseCase.registerStockAdjustment(
                companyId,
                productId,
                request.quantityChange(),
                request.reason()
        );

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(InventoryWebMapper.toStockMovementResponse(movement));
    }

    @GetMapping("/{productId}/movements")
    public ResponseEntity<StockMovementListResponse> listStockMovements(
            @RequestHeader("X-Company-Id") UUID companyId,
            @PathVariable UUID productId
    ) {
        List<StockMovement> movements = listStockMovementsUseCase.listStockMovements(
                companyId,
                productId
        );

        return ResponseEntity.ok(
                InventoryWebMapper.toStockMovementListResponse(movements)
        );
    }
}
