package com.codev.commerce.reporting;

import java.math.BigDecimal;

public class RegionalTaxSummaryResponse {

    private final String regionCode;
    private final long orderCount;
    private final BigDecimal taxableSubtotal;
    private final BigDecimal taxCollected;
    private final BigDecimal grossTotal;
    private final BigDecimal effectiveTaxRate;

    public RegionalTaxSummaryResponse(
            String regionCode,
            long orderCount,
            BigDecimal taxableSubtotal,
            BigDecimal taxCollected,
            BigDecimal grossTotal,
            BigDecimal effectiveTaxRate) {
        this.regionCode = regionCode;
        this.orderCount = orderCount;
        this.taxableSubtotal = taxableSubtotal;
        this.taxCollected = taxCollected;
        this.grossTotal = grossTotal;
        this.effectiveTaxRate = effectiveTaxRate;
    }

    public String getRegionCode() {
        return regionCode;
    }

    public long getOrderCount() {
        return orderCount;
    }

    public BigDecimal getTaxableSubtotal() {
        return taxableSubtotal;
    }

    public BigDecimal getTaxCollected() {
        return taxCollected;
    }

    public BigDecimal getGrossTotal() {
        return grossTotal;
    }

    public BigDecimal getEffectiveTaxRate() {
        return effectiveTaxRate;
    }
}
