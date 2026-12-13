package com.codev.commerce;

import com.codev.commerce.shipping.Carrier;
import com.codev.commerce.shipping.ShippingService;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;

class ShippingCostUnitTest {

    private final ShippingService shippingService = new ShippingService(null, null);

    @Test
    void calculatesDhlShippingCost() {
        assertThat(shippingService.calculateCarrierCost(Carrier.DHL, new BigDecimal("2.0")))
                .isEqualByComparingTo("21.00");
    }

    @Test
    void calculatesFedexShippingCost() {
        assertThat(shippingService.calculateCarrierCost(Carrier.FEDEX, new BigDecimal("4.0")))
                .isEqualByComparingTo("22.00");
    }

    @Test
    void calculatesUpsShippingCost() {
        assertThat(shippingService.calculateCarrierCost(Carrier.UPS, new BigDecimal("2.0")))
                .isEqualByComparingTo("15.00");
    }

    @Test
    void calculatesLocalCourierShippingCost() {
        assertThat(shippingService.calculateCarrierCost(Carrier.LOCAL_COURIER, new BigDecimal("2.0")))
                .isEqualByComparingTo("9.00");
    }

    @Test
    void enforcesMinimumHalfKgWeightFloor() {
        assertThat(shippingService.calculateCarrierCost(Carrier.UPS, new BigDecimal("0.1")))
                .isEqualByComparingTo("11.25");
    }
}
