package com.retailflow.domain.model;

import java.math.BigDecimal;
import java.util.UUID;

public class Product {

    private final UUID id;
    private final UUID companyId;
    private final String sku;
    private String name;
    private String description;
    private BigDecimal price;
    private UUID categoryId;
    private boolean active;

    public Product(
            UUID id,
            UUID companyId,
            String sku,
            String name,
            String description,
            BigDecimal price,
            boolean active
    ) {
        this(
                id,
                companyId,
                sku,
                name,
                description,
                price,
                null,
                active
        );
    }

    public Product(
            UUID id,
            UUID companyId,
            String sku,
            String name,
            String description,
            BigDecimal price,
            UUID categoryId,
            boolean active
    ) {
        if (id == null) {
            throw new IllegalArgumentException("Product ID cannot be null");
        }
        if (companyId == null) {
            throw new IllegalArgumentException("Company ID cannot be null");
        }
        if (sku == null || sku.isBlank()) {
            throw new IllegalArgumentException("SKU cannot be null or blank");
        }
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Product name cannot be null or blank");
        }
        if (price == null || price.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException("Product price cannot be null or negative");
        }

        this.id = id;
        this.companyId = companyId;
        this.sku = sku;
        this.name = name;
        this.description = description;
        this.price = price;
        this.categoryId = categoryId;
        this.active = active;
    }

    public void update(String name, String description, BigDecimal price) {
        update(name, description, price, this.categoryId);
    }

    public void update(String name, String description, BigDecimal price, UUID categoryId) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Product name cannot be null or blank");
        }
        if (price == null || price.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException("Product price cannot be null or negative");
        }

        this.name = name;
        this.description = description;
        this.price = price;
        this.categoryId = categoryId;
    }

    public void deactivate() {
        this.active = false;
    }

    public UUID getId() {
        return id;
    }

    public UUID getCompanyId() {
        return companyId;
    }

    public String getSku() {
        return sku;
    }

    public String getName() {
        return name;
    }

    public String getDescription() {
        return description;
    }

    public BigDecimal getPrice() {
        return price;
    }

    public UUID getCategoryId() {
        return categoryId;
    }

    public boolean isActive() {
        return active;
    }
}
