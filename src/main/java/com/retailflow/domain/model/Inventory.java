package com.retailflow.domain.model;

import java.util.UUID;

public class Inventory {

    private final UUID id;
    private final UUID companyId;
    private final UUID productId;
    private int quantity;

    public Inventory(
            UUID id,
            UUID companyId,
            UUID productId,
            int quantity
    ) {
        if (id == null) {
            throw new IllegalArgumentException("Inventory ID cannot be null");
        }
        if (companyId == null) {
            throw new IllegalArgumentException("Company ID cannot be null");
        }
        if (productId == null) {
            throw new IllegalArgumentException("Product ID cannot be null");
        }
        if (quantity < 0) {
            throw new IllegalArgumentException("Inventory quantity cannot be negative");
        }

        this.id = id;
        this.companyId = companyId;
        this.productId = productId;
        this.quantity = quantity;
    }

    public void increase(int quantity) {
        if (quantity <= 0) {
            throw new IllegalArgumentException("Increase quantity must be positive");
        }

        long newQuantity = (long) this.quantity + quantity;
        if (newQuantity > Integer.MAX_VALUE) {
            throw new IllegalArgumentException("Inventory quantity exceeds maximum supported value");
        }

        this.quantity = (int) newQuantity;
    }

    public void decrease(int quantity) {
        if (quantity <= 0) {
            throw new IllegalArgumentException("Decrease quantity must be positive");
        }
        if (quantity > this.quantity) {
            throw new IllegalArgumentException("Insufficient stock for decrease");
        }

        this.quantity -= quantity;
    }

    public void adjust(int quantityChange) {
        if (quantityChange == 0) {
            throw new IllegalArgumentException("Adjustment quantity cannot be zero");
        }

        long newQuantity = (long) this.quantity + quantityChange;
        if (newQuantity < 0) {
            throw new IllegalArgumentException("Resulting inventory quantity cannot be negative");
        }
        if (newQuantity > Integer.MAX_VALUE) {
            throw new IllegalArgumentException("Inventory quantity exceeds maximum supported value");
        }

        this.quantity = (int) newQuantity;
    }

    public UUID getId() {
        return id;
    }

    public UUID getCompanyId() {
        return companyId;
    }

    public UUID getProductId() {
        return productId;
    }

    public int getQuantity() {
        return quantity;
    }
}
