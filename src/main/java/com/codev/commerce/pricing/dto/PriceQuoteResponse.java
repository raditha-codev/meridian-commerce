package com.codev.commerce.pricing.dto;

import java.math.BigDecimal;

public class PriceQuoteResponse {

    private BigDecimal subtotal;
    private BigDecimal volumeDiscount;
    private DiscountBreakdown discounts;
    private BigDecimal taxableAmount;
    private BigDecimal taxAmount;
    private BigDecimal shippingEstimate;
    private BigDecimal grandTotal;

    public PriceQuoteResponse(BigDecimal subtotal, BigDecimal volumeDiscount, DiscountBreakdown discounts,
                              BigDecimal taxableAmount, BigDecimal taxAmount, BigDecimal shippingEstimate,
                              BigDecimal grandTotal) {
        this.subtotal = subtotal;
        this.volumeDiscount = volumeDiscount;
        this.discounts = discounts;
        this.taxableAmount = taxableAmount;
        this.taxAmount = taxAmount;
        this.shippingEstimate = shippingEstimate;
        this.grandTotal = grandTotal;
    }

    public BigDecimal getSubtotal() {
        return subtotal;
    }

    public BigDecimal getVolumeDiscount() {
        return volumeDiscount;
    }

    public DiscountBreakdown getDiscounts() {
        return discounts;
    }

    public BigDecimal getTaxableAmount() {
        return taxableAmount;
    }

    public BigDecimal getTaxAmount() {
        return taxAmount;
    }

    public BigDecimal getShippingEstimate() {
        return shippingEstimate;
    }

    public BigDecimal getGrandTotal() {
        return grandTotal;
    }
}
