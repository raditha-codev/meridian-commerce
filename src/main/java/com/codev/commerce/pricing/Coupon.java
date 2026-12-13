package com.codev.commerce.pricing;

import com.codev.commerce.common.BaseEntity;

import javax.persistence.Column;
import javax.persistence.Entity;
import javax.persistence.Table;
import java.math.BigDecimal;
import java.time.LocalDate;

@Entity
@Table(name = "coupons")
public class Coupon extends BaseEntity {

    @Column(nullable = false, unique = true, length = 40)
    private String code;

    @Column(name = "flat_amount", precision = 12, scale = 2)
    private BigDecimal flatAmount;

    @Column(name = "percent_off", precision = 5, scale = 4)
    private BigDecimal percentOff;

    @Column(name = "min_subtotal", nullable = false, precision = 12, scale = 2)
    private BigDecimal minSubtotal = BigDecimal.ZERO;

    @Column(name = "max_redemptions", nullable = false)
    private int maxRedemptions = 100;

    @Column(name = "redemption_count", nullable = false)
    private int redemptionCount = 0;

    @Column(name = "expires_on", nullable = false)
    private LocalDate expiresOn;

    @Column(nullable = false)
    private boolean active = true;

    public boolean isRedeemable(LocalDate today, BigDecimal subtotal) {
        return active
                && !today.isAfter(expiresOn)
                && redemptionCount < maxRedemptions
                && subtotal.compareTo(minSubtotal) >= 0;
    }

    public String getCode() {
        return code;
    }

    public void setCode(String code) {
        this.code = code;
    }

    public BigDecimal getFlatAmount() {
        return flatAmount;
    }

    public void setFlatAmount(BigDecimal flatAmount) {
        this.flatAmount = flatAmount;
    }

    public BigDecimal getPercentOff() {
        return percentOff;
    }

    public void setPercentOff(BigDecimal percentOff) {
        this.percentOff = percentOff;
    }

    public BigDecimal getMinSubtotal() {
        return minSubtotal;
    }

    public void setMinSubtotal(BigDecimal minSubtotal) {
        this.minSubtotal = minSubtotal;
    }

    public int getMaxRedemptions() {
        return maxRedemptions;
    }

    public void setMaxRedemptions(int maxRedemptions) {
        this.maxRedemptions = maxRedemptions;
    }

    public int getRedemptionCount() {
        return redemptionCount;
    }

    public void setRedemptionCount(int redemptionCount) {
        this.redemptionCount = redemptionCount;
    }

    public LocalDate getExpiresOn() {
        return expiresOn;
    }

    public void setExpiresOn(LocalDate expiresOn) {
        this.expiresOn = expiresOn;
    }

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }
}
