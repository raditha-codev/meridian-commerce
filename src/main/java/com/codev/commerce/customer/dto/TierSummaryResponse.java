package com.codev.commerce.customer.dto;

import com.codev.commerce.customer.CustomerTier;

import java.math.BigDecimal;

public class TierSummaryResponse {

    private Long customerId;
    private CustomerTier currentTier;
    private BigDecimal currentDiscountRate;
    private BigDecimal lifetimeSpend;
    private CustomerTier nextTier;
    private BigDecimal spendToNextTier;
    private CustomerTier projectedTierAfterBasket;

    public TierSummaryResponse(Long customerId, CustomerTier currentTier, BigDecimal currentDiscountRate,
                               BigDecimal lifetimeSpend, CustomerTier nextTier, BigDecimal spendToNextTier,
                               CustomerTier projectedTierAfterBasket) {
        this.customerId = customerId;
        this.currentTier = currentTier;
        this.currentDiscountRate = currentDiscountRate;
        this.lifetimeSpend = lifetimeSpend;
        this.nextTier = nextTier;
        this.spendToNextTier = spendToNextTier;
        this.projectedTierAfterBasket = projectedTierAfterBasket;
    }

    public Long getCustomerId() {
        return customerId;
    }

    public CustomerTier getCurrentTier() {
        return currentTier;
    }

    public BigDecimal getCurrentDiscountRate() {
        return currentDiscountRate;
    }

    public BigDecimal getLifetimeSpend() {
        return lifetimeSpend;
    }

    public CustomerTier getNextTier() {
        return nextTier;
    }

    public BigDecimal getSpendToNextTier() {
        return spendToNextTier;
    }

    public CustomerTier getProjectedTierAfterBasket() {
        return projectedTierAfterBasket;
    }
}
