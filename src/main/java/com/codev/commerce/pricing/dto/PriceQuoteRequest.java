package com.codev.commerce.pricing.dto;

import javax.validation.Valid;
import javax.validation.constraints.NotEmpty;
import javax.validation.constraints.NotNull;
import java.util.List;

public class PriceQuoteRequest {

    @NotNull
    private Long customerId;

    @NotEmpty
    @Valid
    private List<PriceQuoteLineRequest> lines;

    private String couponCode;
    private String regionCode;

    public Long getCustomerId() {
        return customerId;
    }

    public void setCustomerId(Long customerId) {
        this.customerId = customerId;
    }

    public List<PriceQuoteLineRequest> getLines() {
        return lines;
    }

    public void setLines(List<PriceQuoteLineRequest> lines) {
        this.lines = lines;
    }

    public String getCouponCode() {
        return couponCode;
    }

    public void setCouponCode(String couponCode) {
        this.couponCode = couponCode;
    }

    public String getRegionCode() {
        return regionCode;
    }

    public void setRegionCode(String regionCode) {
        this.regionCode = regionCode;
    }
}
