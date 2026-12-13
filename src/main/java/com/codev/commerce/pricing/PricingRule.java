package com.codev.commerce.pricing;

import com.codev.commerce.common.BaseEntity;

import javax.persistence.Column;
import javax.persistence.Entity;
import javax.persistence.Table;
import java.math.BigDecimal;

@Entity
@Table(name = "pricing_rules")
public class PricingRule extends BaseEntity {

    @Column(name = "category_code", nullable = false, length = 60)
    private String categoryCode;

    @Column(name = "min_quantity", nullable = false)
    private int minQuantity;

    @Column(name = "volume_discount_rate", nullable = false, precision = 5, scale = 4)
    private BigDecimal volumeDiscountRate;

    @Column(nullable = false)
    private boolean active = true;

    public String getCategoryCode() {
        return categoryCode;
    }

    public void setCategoryCode(String categoryCode) {
        this.categoryCode = categoryCode;
    }

    public int getMinQuantity() {
        return minQuantity;
    }

    public void setMinQuantity(int minQuantity) {
        this.minQuantity = minQuantity;
    }

    public BigDecimal getVolumeDiscountRate() {
        return volumeDiscountRate;
    }

    public void setVolumeDiscountRate(BigDecimal volumeDiscountRate) {
        this.volumeDiscountRate = volumeDiscountRate;
    }

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }
}
