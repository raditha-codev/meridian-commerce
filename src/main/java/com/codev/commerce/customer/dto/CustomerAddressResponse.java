package com.codev.commerce.customer.dto;

public class CustomerAddressResponse {

    private final Long id;
    private final Long customerId;
    private final String line1;
    private final String city;
    private final String regionCode;
    private final String postalCode;
    private final String country;
    private final boolean defaultAddress;

    public CustomerAddressResponse(
            Long id,
            Long customerId,
            String line1,
            String city,
            String regionCode,
            String postalCode,
            String country,
            boolean defaultAddress) {
        this.id = id;
        this.customerId = customerId;
        this.line1 = line1;
        this.city = city;
        this.regionCode = regionCode;
        this.postalCode = postalCode;
        this.country = country;
        this.defaultAddress = defaultAddress;
    }

    public Long getId() {
        return id;
    }

    public Long getCustomerId() {
        return customerId;
    }

    public String getLine1() {
        return line1;
    }

    public String getCity() {
        return city;
    }

    public String getRegionCode() {
        return regionCode;
    }

    public String getPostalCode() {
        return postalCode;
    }

    public String getCountry() {
        return country;
    }

    public boolean isDefaultAddress() {
        return defaultAddress;
    }
}
