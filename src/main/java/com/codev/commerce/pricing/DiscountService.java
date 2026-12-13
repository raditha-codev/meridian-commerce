package com.codev.commerce.pricing;

import com.codev.commerce.common.BusinessRuleException;
import com.codev.commerce.customer.CustomerTierService;
import com.codev.commerce.pricing.dto.CouponValidationResponse;
import com.codev.commerce.pricing.dto.DiscountBreakdown;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

@Service
public class DiscountService {

    @Autowired
    private CustomerTierService customerTierService;

    @Autowired
    private DiscountCampaignRepository campaignRepository;

    @Autowired
    private CouponRepository couponRepository;

    @Transactional(readOnly = true)
    public DiscountBreakdown evaluateDiscounts(Long customerId, BigDecimal netSubtotal, String couponCode) {
        BigDecimal safeSubtotal = netSubtotal.max(BigDecimal.ZERO);

        BigDecimal tierRate = customerTierService.getTierDiscountRate(customerId);
        BigDecimal tierDiscount = safeSubtotal.multiply(tierRate).setScale(2, RoundingMode.HALF_UP);

        BigDecimal campaignDiscount = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        String appliedCampaignCode = null;
        Optional<DiscountCampaign> bestCampaign = findBestEligibleCampaign(customerId, safeSubtotal, LocalDate.now());
        if (bestCampaign.isPresent()) {
            DiscountCampaign campaign = bestCampaign.get();
            campaignDiscount = safeSubtotal.multiply(campaign.getDiscountRate()).setScale(2, RoundingMode.HALF_UP);
            appliedCampaignCode = campaign.getCode();
        }

        BigDecimal couponDiscount = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        String appliedCouponCode = null;
        if (couponCode != null && !couponCode.isBlank()) {
            CouponValidationResponse validation = validateCoupon(couponCode, safeSubtotal);
            if (!validation.isValid()) {
                throw new BusinessRuleException("Coupon rejected: " + validation.getReason());
            }
            couponDiscount = validation.getEstimatedDiscount();
            appliedCouponCode = couponCode.trim().toUpperCase();
        }

        BigDecimal totalDiscount = tierDiscount.add(campaignDiscount).add(couponDiscount);
        if (totalDiscount.compareTo(safeSubtotal) > 0) {
            totalDiscount = safeSubtotal;
        }

        return new DiscountBreakdown(
                tierDiscount,
                campaignDiscount,
                couponDiscount,
                totalDiscount.setScale(2, RoundingMode.HALF_UP),
                appliedCampaignCode,
                appliedCouponCode);
    }

    @Transactional(readOnly = true)
    public CouponValidationResponse validateCoupon(String code, BigDecimal subtotal) {
        Optional<Coupon> found = couponRepository.findByCodeIgnoreCase(code.trim());
        if (found.isEmpty()) {
            return new CouponValidationResponse(code, false, BigDecimal.ZERO, "Coupon code not found");
        }
        Coupon coupon = found.get();
        if (!coupon.isRedeemable(LocalDate.now(), subtotal)) {
            return new CouponValidationResponse(coupon.getCode(), false, BigDecimal.ZERO,
                    "Coupon is expired, exhausted, or minimum subtotal not met");
        }
        BigDecimal discount = computeCouponAmount(coupon, subtotal);
        return new CouponValidationResponse(coupon.getCode(), true, discount, "Valid");
    }

    @Transactional
    public void recordCouponRedemption(String couponCode) {
        if (couponCode == null || couponCode.isBlank()) {
            return;
        }
        couponRepository.findByCodeIgnoreCase(couponCode.trim()).ifPresent(coupon -> {
            coupon.setRedemptionCount(coupon.getRedemptionCount() + 1);
            couponRepository.save(coupon);
        });
    }

    private Optional<DiscountCampaign> findBestEligibleCampaign(Long customerId, BigDecimal subtotal, LocalDate today) {
        List<DiscountCampaign> active = campaignRepository.findByActiveTrue();
        return active.stream()
                .filter(c -> c.isEffectiveOn(today))
                .filter(c -> subtotal.compareTo(c.getMinOrderAmount()) >= 0)
                .filter(c -> customerTierService.meetsMinimumTier(customerId, c.getMinimumTier()))
                .max(Comparator.comparing(DiscountCampaign::getDiscountRate));
    }

    private BigDecimal computeCouponAmount(Coupon coupon, BigDecimal subtotal) {
        BigDecimal amount = BigDecimal.ZERO;
        if (coupon.getFlatAmount() != null) {
            amount = amount.add(coupon.getFlatAmount());
        }
        if (coupon.getPercentOff() != null) {
            amount = amount.add(subtotal.multiply(coupon.getPercentOff()));
        }
        return amount.min(subtotal).setScale(2, RoundingMode.HALF_UP);
    }
}
