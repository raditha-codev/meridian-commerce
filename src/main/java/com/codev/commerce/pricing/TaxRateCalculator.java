package com.codev.commerce.pricing;

import java.math.BigDecimal;
import java.math.RoundingMode;

public class TaxRateCalculator {

    public BigDecimal applyTax(BigDecimal taxableAmount, BigDecimal rate) {
        if (taxableAmount == null || taxableAmount.compareTo(BigDecimal.ZERO) <= 0) {
            return BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        }
        return taxableAmount.multiply(rate).setScale(2, RoundingMode.HALF_UP);
    }
}
