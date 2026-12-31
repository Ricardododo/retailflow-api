package com.retailflow.domain.model;

import java.util.UUID;
import java.util.regex.Pattern;

public class Customer {

    private static final Pattern EMAIL_PATTERN =
            Pattern.compile("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$");

    private final UUID id;
    private final UUID companyId;
    private final String name;
    private final String email;
    private final String phone;

    public Customer(
            UUID id,
            UUID companyId,
            String name,
            String email,
            String phone
    ) {
        if (id == null) {
            throw new IllegalArgumentException("Customer ID cannot be null");
        }
        if (companyId == null) {
            throw new IllegalArgumentException("Company ID cannot be null");
        }
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Customer name cannot be null or blank");
        }
        if (email == null || email.isBlank()) {
            throw new IllegalArgumentException("Customer email cannot be null or blank");
        }
        if (!EMAIL_PATTERN.matcher(email).matches()) {
            throw new IllegalArgumentException("Customer email format is invalid");
        }
        if (phone != null && phone.isBlank()) {
            throw new IllegalArgumentException("Customer phone cannot be blank");
        }

        this.id = id;
        this.companyId = companyId;
        this.name = name;
        this.email = email;
        this.phone = phone;
    }

    public UUID getId() {
        return id;
    }

    public UUID getCompanyId() {
        return companyId;
    }

    public String getName() {
        return name;
    }

    public String getEmail() {
        return email;
    }

    public String getPhone() {
        return phone;
    }
}
