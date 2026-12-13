package com.codev.commerce.customer;

import com.codev.commerce.customer.dto.TierSummaryResponse;
import com.codev.commerce.pricing.PricingService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.Map;

@Service
public class CustomerTierService {

    @Autowired
    private CustomerService customerService;

    @Autowired
    private PricingService pricingService;

    @Transactional(readOnly = true)
    public CustomerTier getCustomerTier(Long customerId) {
        return customerService.getCustomerEntity(customerId).getTier();
    }

    @Transactional(readOnly = true)
    public BigDecimal getTierDiscountRate(Long customerId) {
        return getCustomerTier(customerId).getDiscountRate();
    }

    @Transactional(readOnly = true)
    public boolean meetsMinimumTier(Long customerId, CustomerTier minimumTier) {
        if (minimumTier == null) {
            return true;
        }
        CustomerTier current = getCustomerTier(customerId);
        return current.ordinal() >= minimumTier.ordinal();
    }

    @Transactional(readOnly = true)
    public TierSummaryResponse getTierSummary(Long customerId, Map<Long, Integer> prospectiveBasket) {
        Customer customer = customerService.getCustomerEntity(customerId);
        CustomerTier current = customer.getTier();
        CustomerTier next = current.nextTier();

        BigDecimal spendToNext = next == current
                ? BigDecimal.ZERO
                : next.getMinAnnualSpend().subtract(customer.getLifetimeSpend()).max(BigDecimal.ZERO);

        BigDecimal prospectiveSubtotal = (prospectiveBasket == null || prospectiveBasket.isEmpty())
                ? BigDecimal.ZERO
                : pricingService.calculateBaseSubtotal(prospectiveBasket);

        CustomerTier projected = CustomerTier.fromSpend(customer.getLifetimeSpend().add(prospectiveSubtotal));

        return new TierSummaryResponse(
                customer.getId(),
                current,
                current.getDiscountRate(),
                customer.getLifetimeSpend(),
                next,
                spendToNext,
                projected);
    }
}
