package com.codev.commerce.pricing.dto;

import java.math.BigDecimal;

public class DiscountBreakdown {

    private BigDecimal tierDiscount;
    private BigDecimal campaignDiscount;
    private BigDecimal couponDiscount;
    private BigDecimal totalDiscount;
    private String appliedCampaignCode;
    private String appliedCouponCode;

    public DiscountBreakdown(BigDecimal tierDiscount, BigDecimal campaignDiscount, BigDecimal couponDiscount,
                             BigDecimal totalDiscount, String appliedCampaignCode, String appliedCouponCode) {
        this.tierDiscount = tierDiscount;
        this.campaignDiscount = campaignDiscount;
        this.couponDiscount = couponDiscount;
        this.totalDiscount = totalDiscount;
        this.appliedCampaignCode = appliedCampaignCode;
        this.appliedCouponCode = appliedCouponCode;
    }

    public BigDecimal getTierDiscount() {
        return tierDiscount;
    }

    public BigDecimal getCampaignDiscount() {
        return campaignDiscount;
    }

    public BigDecimal getCouponDiscount() {
        return couponDiscount;
    }

    public BigDecimal getTotalDiscount() {
        return totalDiscount;
    }

    public String getAppliedCampaignCode() {
        return appliedCampaignCode;
    }

    public String getAppliedCouponCode() {
        return appliedCouponCode;
    }
}
