package com.codev.commerce.reporting;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.Arrays;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class RegionalTaxSummaryUnitTest {

    private final ReportingService reportingService = new ReportingService();

    @Test
    void mapsRegionalRowAndComputesEffectiveTaxRate() {
        Object[] row = new Object[]{
                "US-CA",
                3L,
                new BigDecimal("400.00"),
                new BigDecimal("33.00"),
                new BigDecimal("433.00")
        };

        RegionalTaxSummaryResponse summary = reportingService.mapRegionalRow(row);

        assertThat(summary.getRegionCode()).isEqualTo("US-CA");
        assertThat(summary.getOrderCount()).isEqualTo(3L);
        assertThat(summary.getTaxableSubtotal()).isEqualByComparingTo("400.00");
        assertThat(summary.getTaxCollected()).isEqualByComparingTo("33.00");
        assertThat(summary.getGrossTotal()).isEqualByComparingTo("433.00");
        assertThat(summary.getEffectiveTaxRate()).isEqualByComparingTo("0.0825");
    }

    @Test
    void handlesZeroTaxableSubtotalWithoutDivisionError() {
        BigDecimal rate = reportingService.computeEffectiveTaxRate(
                new BigDecimal("0.00"), BigDecimal.ZERO);

        assertThat(rate).isEqualByComparingTo("0.0000");
    }

    @Test
    void filtersRegionsBelowMinimumOrderThreshold() {
        List<Object[]> rows = Arrays.asList(
                new Object[]{"US-CA", 4L, new BigDecimal("500.00"), new BigDecimal("41.25"), new BigDecimal("541.25")},
                new Object[]{"US-OR", 1L, new BigDecimal("100.00"), new BigDecimal("0.00"), new BigDecimal("112.50")}
        );

        List<RegionalTaxSummaryResponse> filtered = reportingService.mapRegionalRows(rows, 2);

        assertThat(filtered).hasSize(1);
        assertThat(filtered.get(0).getRegionCode()).isEqualTo("US-CA");
    }

    @Test
    void defaultsNullRegionCodeToUnspecified() {
        Object[] row = new Object[]{
                null,
                2L,
                new BigDecimal("200.00"),
                new BigDecimal("16.00"),
                new BigDecimal("216.00")
        };

        RegionalTaxSummaryResponse summary = reportingService.mapRegionalRow(row);

        assertThat(summary.getRegionCode()).isEqualTo("UNSPECIFIED");
        assertThat(summary.getEffectiveTaxRate()).isEqualByComparingTo("0.0800");
    }
}
