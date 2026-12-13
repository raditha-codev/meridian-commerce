package com.codev.commerce.pricing.dto;

import java.math.BigDecimal;

public class CouponValidationResponse {

    private String code;
    private boolean valid;
    private BigDecimal estimatedDiscount;
    private String reason;

    public CouponValidationResponse(String code, boolean valid, BigDecimal estimatedDiscount, String reason) {
        this.code = code;
        this.valid = valid;
        this.estimatedDiscount = estimatedDiscount;
        this.reason = reason;
    }

    public String getCode() {
        return code;
    }

    public boolean isValid() {
        return valid;
    }

    public BigDecimal getEstimatedDiscount() {
        return estimatedDiscount;
    }

    public String getReason() {
        return reason;
    }
}
