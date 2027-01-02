package com.retailflow.infrastructure.adapter.in.web;

import com.retailflow.application.port.in.CreateProductUseCase;
import com.retailflow.application.port.in.DeactivateProductUseCase;
import com.retailflow.application.port.in.GetProductByIdUseCase;
import com.retailflow.application.port.in.ListProductsUseCase;
import com.retailflow.application.port.in.UpdateProductUseCase;
import com.retailflow.domain.model.Product;
import com.retailflow.infrastructure.adapter.in.web.dto.CreateProductRequest;
import com.retailflow.infrastructure.adapter.in.web.dto.ProductResponse;
import com.retailflow.infrastructure.adapter.in.web.dto.ProductWebMapper;
import com.retailflow.infrastructure.adapter.in.web.dto.UpdateProductRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/products")
public class ProductController {

    private final CreateProductUseCase createProductUseCase;
    private final ListProductsUseCase listProductsUseCase;
    private final GetProductByIdUseCase getProductByIdUseCase;
    private final UpdateProductUseCase updateProductUseCase;
    private final DeactivateProductUseCase deactivateProductUseCase;

    public ProductController(
            CreateProductUseCase createProductUseCase,
            ListProductsUseCase listProductsUseCase,
            GetProductByIdUseCase getProductByIdUseCase,
            UpdateProductUseCase updateProductUseCase,
            DeactivateProductUseCase deactivateProductUseCase
    ) {
        this.createProductUseCase = createProductUseCase;
        this.listProductsUseCase = listProductsUseCase;
        this.getProductByIdUseCase = getProductByIdUseCase;
        this.updateProductUseCase = updateProductUseCase;
        this.deactivateProductUseCase = deactivateProductUseCase;
    }

    @PostMapping
    public ResponseEntity<ProductResponse> createProduct(
            @RequestHeader("X-Company-Id") UUID companyId,
            @Valid @RequestBody CreateProductRequest request
    ) {
        Product product = createProductUseCase.createProduct(
                companyId,
                request.sku(),
                request.name(),
                request.description(),
                request.price(),
                request.categoryId()
        );

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ProductWebMapper.toResponse(product));
    }

    @GetMapping
    public ResponseEntity<List<ProductResponse>> listProducts(
            @RequestHeader("X-Company-Id") UUID companyId
    ) {
        List<ProductResponse> products = listProductsUseCase
                .listProducts(companyId)
                .stream()
                .map(ProductWebMapper::toResponse)
                .toList();

        return ResponseEntity.ok(products);
    }

    @GetMapping("/{productId}")
    public ResponseEntity<ProductResponse> getProductById(
            @RequestHeader("X-Company-Id") UUID companyId,
            @PathVariable UUID productId
    ) {
        Product product = getProductByIdUseCase.getProductById(companyId, productId);

        return ResponseEntity.ok(ProductWebMapper.toResponse(product));
    }

    @PutMapping("/{productId}")
    public ResponseEntity<ProductResponse> updateProduct(
            @RequestHeader("X-Company-Id") UUID companyId,
            @PathVariable UUID productId,
            @Valid @RequestBody UpdateProductRequest request
    ) {
        Product product = updateProductUseCase.updateProduct(
                companyId,
                productId,
                request.name(),
                request.description(),
                request.price(),
                request.categoryId()
        );

        return ResponseEntity.ok(ProductWebMapper.toResponse(product));
    }

    @PatchMapping("/{productId}/deactivation")
    public ResponseEntity<Void> deactivateProduct(
            @RequestHeader("X-Company-Id") UUID companyId,
            @PathVariable UUID productId
    ) {
        deactivateProductUseCase.deactivateProduct(companyId, productId);

        return ResponseEntity.noContent().build();
    }
}
