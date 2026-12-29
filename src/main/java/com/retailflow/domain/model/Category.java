package com.retailflow.domain.model;

import java.util.UUID;

public class Category {

    private final UUID id;
    private final UUID companyId;
    private String name;
    private String description;
    private boolean active;

    public Category(
            UUID id,
            UUID companyId,
            String name,
            String description,
            boolean active
    ) {
        if (id == null) {
            throw new IllegalArgumentException("Category ID cannot be null");
        }
        if (companyId == null) {
            throw new IllegalArgumentException("Company ID cannot be null");
        }
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Category name cannot be null or blank");
        }

        this.id = id;
        this.companyId = companyId;
        this.name = name;
        this.description = description;
        this.active = active;
    }

    public void update(String name, String description) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Category name cannot be null or blank");
        }

        this.name = name;
        this.description = description;
    }

    public void deactivate() {
        this.active = false;
    }

    public UUID getId() { return id; }
    public UUID getCompanyId() { return companyId; }
    public String getName() { return name; }
    public String getDescription() { return description; }
    public boolean isActive() { return active; }
}
