package com.codev.commerce;

import com.codev.commerce.catalog.CatalogService;
import com.codev.commerce.catalog.dto.CategoryRequest;
import com.codev.commerce.catalog.dto.ProductRequest;
import com.codev.commerce.catalog.dto.ProductResponse;
import com.codev.commerce.common.BusinessRuleException;
import com.codev.commerce.config.CglibProxyConfig;
import com.codev.commerce.customer.CustomerService;
import com.codev.commerce.customer.CustomerTier;
import com.codev.commerce.customer.CustomerTierService;
import com.codev.commerce.customer.dto.CreateCustomerRequest;
import com.codev.commerce.customer.dto.CustomerAddressRequest;
import com.codev.commerce.customer.dto.CustomerAddressResponse;
import com.codev.commerce.customer.dto.CustomerResponse;
import com.codev.commerce.customer.dto.TierSummaryResponse;
import com.codev.commerce.pricing.Coupon;
import com.codev.commerce.pricing.CouponRepository;
import com.codev.commerce.pricing.DiscountCampaign;
import com.codev.commerce.pricing.DiscountCampaignRepository;
import com.codev.commerce.pricing.PricingRule;
import com.codev.commerce.pricing.PricingRuleRepository;
import com.codev.commerce.pricing.PricingService;
import com.codev.commerce.pricing.dto.PriceQuoteLineRequest;
import com.codev.commerce.pricing.dto.PriceQuoteRequest;
import com.codev.commerce.pricing.dto.PriceQuoteResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Collections;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class PricingAndTierIntegrationTest {

    @Autowired
    private CatalogService catalogService;

    @Autowired
    private CustomerService customerService;

    @Autowired
    private CustomerTierService customerTierService;

    @Autowired
    private PricingService pricingService;

    @Autowired
    private PricingRuleRepository pricingRuleRepository;

    @Autowired
    private DiscountCampaignRepository campaignRepository;

    @Autowired
    private CouponRepository couponRepository;

    @Autowired
    private CglibProxyConfig cglibProxyConfig;

    private ProductResponse product;
    private CustomerResponse bronzeCustomer;

    @BeforeEach
    void setUp() {
        CategoryRequest cat = new CategoryRequest();
        cat.setCode("OFFICE");
        cat.setName("Office Gear");
        catalogService.createCategory(cat);

        ProductRequest prod = new ProductRequest();
        prod.setSku("OFF-CHAIR-1");
        prod.setName("Ergonomic Chair");
        prod.setBasePrice(new BigDecimal("100.00"));
        prod.setCategoryCode("OFFICE");
        product = catalogService.createProduct(prod);

        CreateCustomerRequest cust = new CreateCustomerRequest();
        cust.setFullName("Nimal Silva");
        cust.setEmail("nimal@example.com");
        cust.setRegionCode("US-CA");
        bronzeCustomer = customerService.createCustomer(cust);
    }

    @Test
    void calculatesBronzeQuoteWithCaliforniaTaxAndStandardShipping() {
        PriceQuoteRequest req = quoteFor(bronzeCustomer.getId(), product.getId(), 1, null, "US-CA");
        PriceQuoteResponse quote = pricingService.calculateQuote(req);

        assertThat(quote.getSubtotal()).isEqualByComparingTo("100.00");
        assertThat(quote.getDiscounts().getTotalDiscount()).isEqualByComparingTo("0.00");
        assertThat(quote.getTaxAmount()).isEqualByComparingTo("8.25");
        assertThat(quote.getShippingEstimate()).isEqualByComparingTo("12.50");
        assertThat(quote.getGrandTotal()).isEqualByComparingTo("120.75");
    }

    @Test
    void appliesZeroTaxForOregonSeededViaDataSql() {
        PriceQuoteRequest req = quoteFor(bronzeCustomer.getId(), product.getId(), 1, null, "US-OR");
        PriceQuoteResponse quote = pricingService.calculateQuote(req);

        assertThat(quote.getTaxAmount()).isEqualByComparingTo("0.00");
        assertThat(quote.getGrandTotal()).isEqualByComparingTo("112.50");
    }

    @Test
    void waivesShippingAtOrAboveFreeShippingThreshold() {
        PriceQuoteRequest req = quoteFor(bronzeCustomer.getId(), product.getId(), 2, null, "US-OR");
        PriceQuoteResponse quote = pricingService.calculateQuote(req);

        assertThat(quote.getTaxableAmount()).isEqualByComparingTo("200.00");
        assertThat(quote.getShippingEstimate()).isEqualByComparingTo("0.00");
        assertThat(quote.getGrandTotal()).isEqualByComparingTo("200.00");
    }

    @Test
    void appliesCategoryVolumeDiscountRule() {
        PricingRule rule = new PricingRule();
        rule.setCategoryCode("OFFICE");
        rule.setMinQuantity(5);
        rule.setVolumeDiscountRate(new BigDecimal("0.10"));
        pricingRuleRepository.save(rule);

        PriceQuoteRequest req = quoteFor(bronzeCustomer.getId(), product.getId(), 5, null, "US-OR");
        PriceQuoteResponse quote = pricingService.calculateQuote(req);

        assertThat(quote.getSubtotal()).isEqualByComparingTo("500.00");
        assertThat(quote.getVolumeDiscount()).isEqualByComparingTo("50.00");
        assertThat(quote.getTaxableAmount()).isEqualByComparingTo("450.00");
    }

    @Test
    void appliesGoldTierDiscountAutomatically() {
        customerService.recordPurchaseSpend(bronzeCustomer.getId(), new BigDecimal("2500.00"), "HIST-1");

        PriceQuoteRequest req = quoteFor(bronzeCustomer.getId(), product.getId(), 2, null, "US-OR");
        PriceQuoteResponse quote = pricingService.calculateQuote(req);

        assertThat(quote.getDiscounts().getTierDiscount()).isEqualByComparingTo("20.00");
        assertThat(quote.getTaxableAmount()).isEqualByComparingTo("180.00");
    }

    @Test
    void appliesTierRestrictedCampaignOnlyToEligibleCustomers() {
        DiscountCampaign vipCampaign = new DiscountCampaign();
        vipCampaign.setCode("GOLD-SAVE-12");
        vipCampaign.setName("Gold Member Promo");
        vipCampaign.setDiscountRate(new BigDecimal("0.12"));
        vipCampaign.setMinOrderAmount(new BigDecimal("100.00"));
        vipCampaign.setMinimumTier(CustomerTier.GOLD);
        vipCampaign.setStartsOn(LocalDate.now().minusDays(1));
        vipCampaign.setEndsOn(LocalDate.now().plusDays(10));
        campaignRepository.save(vipCampaign);

        PriceQuoteResponse bronzeQuote = pricingService.calculateQuote(
                quoteFor(bronzeCustomer.getId(), product.getId(), 2, null, "US-OR"));
        assertThat(bronzeQuote.getDiscounts().getAppliedCampaignCode()).isNull();

        customerService.recordPurchaseSpend(bronzeCustomer.getId(), new BigDecimal("2100.00"), "HIST-2");
        PriceQuoteResponse goldQuote = pricingService.calculateQuote(
                quoteFor(bronzeCustomer.getId(), product.getId(), 2, null, "US-OR"));
        assertThat(goldQuote.getDiscounts().getAppliedCampaignCode()).isEqualTo("GOLD-SAVE-12");
        assertThat(goldQuote.getDiscounts().getCampaignDiscount()).isEqualByComparingTo("24.00");
    }

    @Test
    void appliesValidFlatCouponToQuote() {
        Coupon coupon = new Coupon();
        coupon.setCode("SAVE25");
        coupon.setFlatAmount(new BigDecimal("25.00"));
        coupon.setMinSubtotal(new BigDecimal("100.00"));
        coupon.setExpiresOn(LocalDate.now().plusDays(30));
        couponRepository.save(coupon);

        PriceQuoteResponse quote = pricingService.calculateQuote(
                quoteFor(bronzeCustomer.getId(), product.getId(), 2, "SAVE25", "US-OR"));

        assertThat(quote.getDiscounts().getCouponDiscount()).isEqualByComparingTo("25.00");
        assertThat(quote.getDiscounts().getAppliedCouponCode()).isEqualTo("SAVE25");
        assertThat(quote.getGrandTotal()).isEqualByComparingTo("175.00");
    }

    @Test
    void rejectsExpiredCouponDuringQuoteCalculation() {
        Coupon expired = new Coupon();
        expired.setCode("OLD10");
        expired.setFlatAmount(new BigDecimal("10.00"));
        expired.setExpiresOn(LocalDate.now().minusDays(1));
        couponRepository.save(expired);

        PriceQuoteRequest req = quoteFor(bronzeCustomer.getId(), product.getId(), 2, "OLD10", "US-OR");
        assertThatThrownBy(() -> pricingService.calculateQuote(req))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("Coupon rejected");
    }

    @Test
    void tierSummaryComputesRemainingSpendToNextTier() {
        customerService.recordPurchaseSpend(bronzeCustomer.getId(), new BigDecimal("350.00"), "HIST-3");

        TierSummaryResponse summary = customerTierService.getTierSummary(bronzeCustomer.getId(), Collections.emptyMap());
        assertThat(summary.getCurrentTier()).isEqualTo(CustomerTier.BRONZE);
        assertThat(summary.getNextTier()).isEqualTo(CustomerTier.SILVER);
        assertThat(summary.getSpendToNextTier()).isEqualByComparingTo("150.00");
    }

    @Test
    void tierSummaryProjectsUpgradeUsingPricingServiceSubtotal() {
        customerService.recordPurchaseSpend(bronzeCustomer.getId(), new BigDecimal("350.00"), "HIST-4");

        Map<Long, Integer> prospectiveBasket = Collections.singletonMap(product.getId(), 2);
        TierSummaryResponse summary = customerTierService.getTierSummary(bronzeCustomer.getId(), prospectiveBasket);

        assertThat(summary.getCurrentTier()).isEqualTo(CustomerTier.BRONZE);
        assertThat(summary.getProjectedTierAfterBasket()).isEqualTo(CustomerTier.SILVER);
    }

    @Test
    void taxCalculatorProxyTracksInvocationsDuringQuoteCalculation() {
        long before = cglibProxyConfig.getTaxCalculationInvocations();
        PriceQuoteRequest req = quoteFor(bronzeCustomer.getId(), product.getId(), 1, null, "US-CA");
        PriceQuoteResponse quote = pricingService.calculateQuote(req);

        assertThat(quote.getTaxAmount()).isEqualByComparingTo("8.25");
        assertThat(cglibProxyConfig.getTaxCalculationInvocations()).isEqualTo(before + 1);
    }

    @Test
    void managesCustomerAddressesAndMaintainsSingleDefault() {
        CustomerAddressRequest first = new CustomerAddressRequest();
        first.setLine1("100 Main St");
        first.setCity("San Francisco");
        first.setRegionCode("US-CA");
        first.setPostalCode("94105");
        first.setCountry("US");
        first.setDefaultAddress(true);

        CustomerAddressResponse savedFirst = customerService.addAddress(bronzeCustomer.getId(), first);
        assertThat(savedFirst.isDefaultAddress()).isTrue();

        CustomerAddressRequest second = new CustomerAddressRequest();
        second.setLine1("200 Market St");
        second.setCity("San Francisco");
        second.setRegionCode("US-CA");
        second.setPostalCode("94103");
        second.setCountry("US");
        second.setDefaultAddress(true);

        customerService.addAddress(bronzeCustomer.getId(), second);

        java.util.List<CustomerAddressResponse> addresses = customerService.listAddresses(bronzeCustomer.getId());
        assertThat(addresses).hasSize(2);
        assertThat(addresses).filteredOn(CustomerAddressResponse::isDefaultAddress)
                .extracting(CustomerAddressResponse::getLine1)
                .containsExactly("200 Market St");
    }

    private PriceQuoteRequest quoteFor(Long customerId, Long productId, int qty, String coupon, String region) {
        PriceQuoteRequest req = new PriceQuoteRequest();
        req.setCustomerId(customerId);
        req.setLines(Collections.singletonList(new PriceQuoteLineRequest(productId, qty)));
        req.setCouponCode(coupon);
        req.setRegionCode(region);
        return req;
    }
}
