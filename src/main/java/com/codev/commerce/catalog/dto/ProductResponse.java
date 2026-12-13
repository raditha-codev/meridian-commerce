package com.codev.commerce.catalog.dto;

import java.math.BigDecimal;

public class ProductResponse {

    private Long id;
    private String sku;
    private String name;
    private String description;
    private BigDecimal basePrice;
    private BigDecimal weightKg;
    private boolean active;
    private String categoryCode;

    public ProductResponse(Long id, String sku, String name, String description,
                           BigDecimal basePrice, BigDecimal weightKg, boolean active, String categoryCode) {
        this.id = id;
        this.sku = sku;
        this.name = name;
        this.description = description;
        this.basePrice = basePrice;
        this.weightKg = weightKg;
        this.active = active;
        this.categoryCode = categoryCode;
    }

    public Long getId() {
        return id;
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

    public BigDecimal getBasePrice() {
        return basePrice;
    }

    public BigDecimal getWeightKg() {
        return weightKg;
    }

    public boolean isActive() {
        return active;
    }

    public String getCategoryCode() {
        return categoryCode;
    }
}
