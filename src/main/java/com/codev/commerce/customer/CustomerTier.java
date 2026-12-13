package com.codev.commerce.customer;

import java.math.BigDecimal;

public enum CustomerTier {
    BRONZE(BigDecimal.ZERO, new BigDecimal("0.00")),
    SILVER(new BigDecimal("500.00"), new BigDecimal("0.05")),
    GOLD(new BigDecimal("2000.00"), new BigDecimal("0.10")),
    PLATINUM(new BigDecimal("5000.00"), new BigDecimal("0.15"));

    private final BigDecimal minAnnualSpend;
    private final BigDecimal discountRate;

    CustomerTier(BigDecimal minAnnualSpend, BigDecimal discountRate) {
        this.minAnnualSpend = minAnnualSpend;
        this.discountRate = discountRate;
    }

    public BigDecimal getMinAnnualSpend() {
        return minAnnualSpend;
    }

    public BigDecimal getDiscountRate() {
        return discountRate;
    }

    public static CustomerTier fromSpend(BigDecimal lifetimeSpend) {
        if (lifetimeSpend == null) {
            return BRONZE;
        }
        if (lifetimeSpend.compareTo(PLATINUM.minAnnualSpend) >= 0) {
            return PLATINUM;
        }
        if (lifetimeSpend.compareTo(GOLD.minAnnualSpend) >= 0) {
            return GOLD;
        }
        if (lifetimeSpend.compareTo(SILVER.minAnnualSpend) >= 0) {
            return SILVER;
        }
        return BRONZE;
    }

    public CustomerTier nextTier() {
        switch (this) {
            case BRONZE:
                return SILVER;
            case SILVER:
                return GOLD;
            case GOLD:
                return PLATINUM;
            default:
                return PLATINUM;
        }
    }
}
