package com.codev.commerce.customer.dto;

import com.codev.commerce.customer.CustomerTier;

import java.math.BigDecimal;

public class CustomerResponse {

    private Long id;
    private String customerCode;
    private String fullName;
    private String email;
    private String phone;
    private CustomerTier tier;
    private BigDecimal lifetimeSpend;
    private int loyaltyPoints;
    private String regionCode;

    public CustomerResponse(Long id, String customerCode, String fullName, String email, String phone,
                            CustomerTier tier, BigDecimal lifetimeSpend, int loyaltyPoints, String regionCode) {
        this.id = id;
        this.customerCode = customerCode;
        this.fullName = fullName;
        this.email = email;
        this.phone = phone;
        this.tier = tier;
        this.lifetimeSpend = lifetimeSpend;
        this.loyaltyPoints = loyaltyPoints;
        this.regionCode = regionCode;
    }

    public Long getId() {
        return id;
    }

    public String getCustomerCode() {
        return customerCode;
    }

    public String getFullName() {
        return fullName;
    }

    public String getEmail() {
        return email;
    }

    public String getPhone() {
        return phone;
    }

    public CustomerTier getTier() {
        return tier;
    }

    public BigDecimal getLifetimeSpend() {
        return lifetimeSpend;
    }

    public int getLoyaltyPoints() {
        return loyaltyPoints;
    }

    public String getRegionCode() {
        return regionCode;
    }
}
