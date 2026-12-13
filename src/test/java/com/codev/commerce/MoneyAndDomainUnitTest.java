package com.codev.commerce;

import com.codev.commerce.common.BusinessRuleException;
import com.codev.commerce.common.Money;
import com.codev.commerce.customer.CustomerTier;
import com.codev.commerce.pricing.Coupon;
import com.codev.commerce.pricing.DiscountCampaign;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class MoneyAndDomainUnitTest {

    @Test
    void moneyAddsAndRoundsToTwoDecimals() {
        Money a = Money.usd(new BigDecimal("10.125"));
        Money b = Money.usd(new BigDecimal("5.004"));
        assertThat(a.add(b).getAmount()).isEqualByComparingTo("15.13");
    }

    @Test
    void moneySubtractsAndDetectsNegative() {
        Money result = Money.usd(new BigDecimal("10.00")).subtract(Money.usd(new BigDecimal("15.50")));
        assertThat(result.isNegative()).isTrue();
        assertThat(result.getAmount()).isEqualByComparingTo("-5.50");
    }

    @Test
    void moneyMultiplyScalesCorrectly() {
        Money unit = Money.usd(new BigDecimal("19.99"));
        assertThat(unit.multiply(new BigDecimal("3")).getAmount()).isEqualByComparingTo("59.97");
    }

    @Test
    void moneyThrowsOnCurrencyMismatch() {
        Money usd = Money.of(new BigDecimal("10.00"), "USD");
        Money eur = Money.of(new BigDecimal("10.00"), "EUR");
        assertThatThrownBy(() -> usd.add(eur))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("Currency mismatch");
    }

    @Test
    void customerTierThresholdsResolveCorrectly() {
        assertThat(CustomerTier.fromSpend(null)).isEqualTo(CustomerTier.BRONZE);
        assertThat(CustomerTier.fromSpend(new BigDecimal("499.99"))).isEqualTo(CustomerTier.BRONZE);
        assertThat(CustomerTier.fromSpend(new BigDecimal("500.00"))).isEqualTo(CustomerTier.SILVER);
        assertThat(CustomerTier.fromSpend(new BigDecimal("1999.99"))).isEqualTo(CustomerTier.SILVER);
        assertThat(CustomerTier.fromSpend(new BigDecimal("2000.00"))).isEqualTo(CustomerTier.GOLD);
        assertThat(CustomerTier.fromSpend(new BigDecimal("5000.00"))).isEqualTo(CustomerTier.PLATINUM);
    }

    @Test
    void customerTierNextTierProgressesUpToPlatinum() {
        assertThat(CustomerTier.BRONZE.nextTier()).isEqualTo(CustomerTier.SILVER);
        assertThat(CustomerTier.SILVER.nextTier()).isEqualTo(CustomerTier.GOLD);
        assertThat(CustomerTier.GOLD.nextTier()).isEqualTo(CustomerTier.PLATINUM);
        assertThat(CustomerTier.PLATINUM.nextTier()).isEqualTo(CustomerTier.PLATINUM);
    }

    @Test
    void discountCampaignChecksActiveAndDateWindow() {
        DiscountCampaign campaign = new DiscountCampaign();
        campaign.setActive(true);
        campaign.setStartsOn(LocalDate.of(2026, 1, 1));
        campaign.setEndsOn(LocalDate.of(2026, 12, 31));

        assertThat(campaign.isEffectiveOn(LocalDate.of(2026, 6, 15))).isTrue();
        assertThat(campaign.isEffectiveOn(LocalDate.of(2025, 12, 31))).isFalse();
        campaign.setActive(false);
        assertThat(campaign.isEffectiveOn(LocalDate.of(2026, 6, 15))).isFalse();
    }

    @Test
    void couponRedeemabilityChecksExpiryQuotaAndMinimum() {
        Coupon coupon = new Coupon();
        coupon.setActive(true);
        coupon.setExpiresOn(LocalDate.of(2027, 1, 1));
        coupon.setMaxRedemptions(5);
        coupon.setRedemptionCount(4);
        coupon.setMinSubtotal(new BigDecimal("50.00"));

        assertThat(coupon.isRedeemable(LocalDate.of(2026, 12, 1), new BigDecimal("50.00"))).isTrue();
        assertThat(coupon.isRedeemable(LocalDate.of(2026, 12, 1), new BigDecimal("49.99"))).isFalse();
        assertThat(coupon.isRedeemable(LocalDate.of(2027, 1, 2), new BigDecimal("100.00"))).isFalse();
        coupon.setRedemptionCount(5);
        assertThat(coupon.isRedeemable(LocalDate.of(2026, 12, 1), new BigDecimal("100.00"))).isFalse();
    }
}
