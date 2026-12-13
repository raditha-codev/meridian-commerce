package com.codev.commerce.pricing;

import com.codev.commerce.pricing.dto.CouponValidationResponse;
import com.codev.commerce.pricing.dto.PriceQuoteRequest;
import com.codev.commerce.pricing.dto.PriceQuoteResponse;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.validation.Valid;
import java.math.BigDecimal;

@RestController
@RequestMapping("/api/pricing")
@Api(tags = "Pricing")
public class PricingController {

    private final PricingService pricingService;
    private final DiscountService discountService;

    public PricingController(PricingService pricingService, DiscountService discountService) {
        this.pricingService = pricingService;
        this.discountService = discountService;
    }

    @PostMapping("/quote")
    @ApiOperation("Calculate a full price quote including tier, campaign, coupon, tax, and shipping")
    public PriceQuoteResponse calculateQuote(@Valid @RequestBody PriceQuoteRequest request) {
        return pricingService.calculateQuote(request);
    }

    @GetMapping("/coupons/validate")
    @ApiOperation("Validate a coupon code against a subtotal")
    public CouponValidationResponse validateCoupon(@RequestParam String code, @RequestParam BigDecimal subtotal) {
        return discountService.validateCoupon(code, subtotal);
    }
}
