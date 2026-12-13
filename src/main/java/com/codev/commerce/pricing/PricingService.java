package com.codev.commerce.pricing;

import com.codev.commerce.catalog.CatalogService;
import com.codev.commerce.catalog.Product;
import com.codev.commerce.config.CommerceProperties;
import com.codev.commerce.customer.Customer;
import com.codev.commerce.customer.CustomerService;
import com.codev.commerce.pricing.dto.DiscountBreakdown;
import com.codev.commerce.pricing.dto.PriceQuoteLineRequest;
import com.codev.commerce.pricing.dto.PriceQuoteRequest;
import com.codev.commerce.pricing.dto.PriceQuoteResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.Map;

@Service
public class PricingService {

    private static final BigDecimal STANDARD_SHIPPING_FEE = new BigDecimal("12.50");

    @Autowired
    private CatalogService catalogService;

    @Autowired
    private CustomerService customerService;

    @Autowired
    private DiscountService discountService;

    @Autowired
    private TaxService taxService;

    @Autowired
    private PricingRuleRepository pricingRuleRepository;

    @Autowired
    private CommerceProperties commerceProperties;

    @Transactional(readOnly = true)
    public BigDecimal calculateBaseSubtotal(Map<Long, Integer> productQuantities) {
        BigDecimal subtotal = BigDecimal.ZERO;
        for (Map.Entry<Long, Integer> entry : productQuantities.entrySet()) {
            Product product = catalogService.getProductEntity(entry.getKey());
            BigDecimal lineTotal = product.getBasePrice().multiply(BigDecimal.valueOf(entry.getValue()));
            subtotal = subtotal.add(lineTotal);
        }
        return subtotal.setScale(2, RoundingMode.HALF_UP);
    }

    @Transactional(readOnly = true)
    public PriceQuoteResponse calculateQuote(PriceQuoteRequest request) {
        Customer customer = customerService.getCustomerEntity(request.getCustomerId());

        BigDecimal subtotal = BigDecimal.ZERO;
        BigDecimal volumeDiscount = BigDecimal.ZERO;

        for (PriceQuoteLineRequest line : request.getLines()) {
            Product product = catalogService.getProductEntity(line.getProductId());
            BigDecimal lineSubtotal = product.getBasePrice().multiply(BigDecimal.valueOf(line.getQuantity()));
            subtotal = subtotal.add(lineSubtotal);

            if (product.getCategory() != null) {
                BigDecimal rate = resolveVolumeDiscountRate(product.getCategory().getCode(), line.getQuantity());
                volumeDiscount = volumeDiscount.add(lineSubtotal.multiply(rate));
            }
        }

        subtotal = subtotal.setScale(2, RoundingMode.HALF_UP);
        volumeDiscount = volumeDiscount.setScale(2, RoundingMode.HALF_UP);
        BigDecimal afterVolume = subtotal.subtract(volumeDiscount).max(BigDecimal.ZERO);

        DiscountBreakdown discounts = discountService.evaluateDiscounts(
                customer.getId(), afterVolume, request.getCouponCode());

        BigDecimal taxableAmount = afterVolume.subtract(discounts.getTotalDiscount())
                .max(BigDecimal.ZERO)
                .setScale(2, RoundingMode.HALF_UP);

        String regionCode = (request.getRegionCode() != null && !request.getRegionCode().isBlank())
                ? request.getRegionCode()
                : customer.getRegionCode();

        BigDecimal taxAmount = taxService.calculateTax(taxableAmount, regionCode);

        BigDecimal shippingEstimate = taxableAmount.compareTo(commerceProperties.getFreeShippingThreshold()) >= 0
                ? BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP)
                : STANDARD_SHIPPING_FEE;

        BigDecimal grandTotal = taxableAmount.add(taxAmount).add(shippingEstimate)
                .setScale(2, RoundingMode.HALF_UP);

        return new PriceQuoteResponse(
                subtotal,
                volumeDiscount,
                discounts,
                taxableAmount,
                taxAmount,
                shippingEstimate,
                grandTotal);
    }

    private BigDecimal resolveVolumeDiscountRate(String categoryCode, int quantity) {
        List<PricingRule> rules = pricingRuleRepository
                .findByCategoryCodeAndActiveTrueOrderByMinQuantityDesc(categoryCode);
        for (PricingRule rule : rules) {
            if (quantity >= rule.getMinQuantity()) {
                return rule.getVolumeDiscountRate();
            }
        }
        return BigDecimal.ZERO;
    }
}
