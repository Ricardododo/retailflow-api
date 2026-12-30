package com.retailflow.infrastructure.adapter.in.web;

import com.retailflow.application.port.in.*;
import com.retailflow.domain.model.Category;
import com.retailflow.infrastructure.adapter.in.web.dto.CategoryResponse;
import com.retailflow.infrastructure.adapter.in.web.dto.CategoryWebMapper;
import com.retailflow.infrastructure.adapter.in.web.dto.CreateCategoryRequest;
import com.retailflow.infrastructure.adapter.in.web.dto.UpdateCategoryRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/categories")
public class CategoryController {

    private final CreateCategoryUseCase createCategoryUseCase;
    private final ListCategoriesUseCase listCategoriesUseCase;
    private final GetCategoryByIdUseCase getCategoryByIdUseCase;
    private final UpdateCategoryUseCase updateCategoryUseCase;
    private final DeactivateCategoryUseCase deactivateCategoryUseCase;

    public CategoryController(
            CreateCategoryUseCase createCategoryUseCase,
            ListCategoriesUseCase listCategoriesUseCase,
            GetCategoryByIdUseCase getCategoryByIdUseCase,
            UpdateCategoryUseCase updateCategoryUseCase,
            DeactivateCategoryUseCase deactivateCategoryUseCase
    ) {
        this.createCategoryUseCase = createCategoryUseCase;
        this.listCategoriesUseCase = listCategoriesUseCase;
        this.getCategoryByIdUseCase = getCategoryByIdUseCase;
        this.updateCategoryUseCase = updateCategoryUseCase;
        this.deactivateCategoryUseCase = deactivateCategoryUseCase;
    }

    @PostMapping
    public ResponseEntity<CategoryResponse> createCategory(
            @RequestHeader("X-Company-Id") UUID companyId,
            @Valid @RequestBody CreateCategoryRequest request
    ) {
        Category category = createCategoryUseCase.createCategory(
                companyId,
                request.name(),
                request.description()
        );

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(CategoryWebMapper.toResponse(category));
    }

    @GetMapping
    public ResponseEntity<List<CategoryResponse>> listCategories(
            @RequestHeader("X-Company-Id") UUID companyId
    ) {
        List<CategoryResponse> categories = listCategoriesUseCase
                .listCategories(companyId)
                .stream()
                .map(CategoryWebMapper::toResponse)
                .toList();

        return ResponseEntity.ok(categories);
    }

    @GetMapping("/{categoryId}")
    public ResponseEntity<CategoryResponse> getCategoryById(
            @RequestHeader("X-Company-Id") UUID companyId,
            @PathVariable UUID categoryId
    ) {
        Category category = getCategoryByIdUseCase.getCategoryById(companyId, categoryId);

        return ResponseEntity.ok(CategoryWebMapper.toResponse(category));
    }

    @PutMapping("/{categoryId}")
    public ResponseEntity<CategoryResponse> updateCategory(
            @RequestHeader("X-Company-Id") UUID companyId,
            @PathVariable UUID categoryId,
            @Valid @RequestBody UpdateCategoryRequest request
    ) {
        Category category = updateCategoryUseCase.updateCategory(
                companyId,
                categoryId,
                request.name(),
                request.description()
        );

        return ResponseEntity.ok(CategoryWebMapper.toResponse(category));
    }

    @PatchMapping("/{categoryId}/deactivation")
    public ResponseEntity<Void> deactivateCategory(
            @RequestHeader("X-Company-Id") UUID companyId,
            @PathVariable UUID categoryId
    ) {
        deactivateCategoryUseCase.deactivateCategory(companyId, categoryId);

        return ResponseEntity.noContent().build();
    }
}
