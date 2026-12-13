package com.codev.commerce.pricing;

import com.codev.commerce.config.CommerceProperties;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;

@Service
public class TaxService {

    private final TaxRateRepository taxRateRepository;
    private final CommerceProperties commerceProperties;
    private final TaxRateCalculator taxRateCalculator;

    public TaxService(
            TaxRateRepository taxRateRepository,
            CommerceProperties commerceProperties,
            TaxRateCalculator taxRateCalculator) {
        this.taxRateRepository = taxRateRepository;
        this.commerceProperties = commerceProperties;
        this.taxRateCalculator = taxRateCalculator;
    }

    @Transactional(readOnly = true)
    public BigDecimal resolveTaxRate(String regionCode) {
        if (regionCode == null || regionCode.isBlank()) {
            return commerceProperties.getDefaultTaxRate();
        }
        return taxRateRepository.findByRegionCodeAndActiveTrue(regionCode)
                .map(TaxRate::getRate)
                .orElse(commerceProperties.getDefaultTaxRate());
    }

    @Transactional(readOnly = true)
    public BigDecimal calculateTax(BigDecimal taxableAmount, String regionCode) {
        if (taxableAmount == null || taxableAmount.compareTo(BigDecimal.ZERO) <= 0) {
            return BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        }
        BigDecimal rate = resolveTaxRate(regionCode);
        return taxRateCalculator.applyTax(taxableAmount, rate);
    }
}
