package com.codev.commerce.customer;

import com.codev.commerce.common.BusinessRuleException;
import com.codev.commerce.common.ResourceNotFoundException;
import com.codev.commerce.customer.dto.CreateCustomerRequest;
import com.codev.commerce.customer.dto.CustomerAddressRequest;
import com.codev.commerce.customer.dto.CustomerAddressResponse;
import com.codev.commerce.customer.dto.CustomerResponse;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
public class CustomerService {

    private final CustomerRepository customerRepository;
    private final LoyaltyLedgerRepository loyaltyLedgerRepository;
    private final CustomerAddressRepository customerAddressRepository;

    public CustomerService(
            CustomerRepository customerRepository,
            LoyaltyLedgerRepository loyaltyLedgerRepository,
            CustomerAddressRepository customerAddressRepository) {
        this.customerRepository = customerRepository;
        this.loyaltyLedgerRepository = loyaltyLedgerRepository;
        this.customerAddressRepository = customerAddressRepository;
    }

    @Transactional
    public CustomerResponse createCustomer(CreateCustomerRequest request) {
        if (customerRepository.findByEmail(request.getEmail()).isPresent()) {
            throw new BusinessRuleException("Customer already exists with email: " + request.getEmail());
        }
        Customer customer = new Customer();
        customer.setCustomerCode("CUST-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase());
        customer.setFullName(request.getFullName());
        customer.setEmail(request.getEmail());
        customer.setPhone(request.getPhone());
        customer.setRegionCode(request.getRegionCode() == null || request.getRegionCode().isBlank()
                ? "US-CA" : request.getRegionCode());
        customer.setTier(CustomerTier.BRONZE);
        customer.setLifetimeSpend(BigDecimal.ZERO);
        customer.setLoyaltyPoints(0);
        return toResponse(customerRepository.save(customer));
    }

    @Transactional(readOnly = true)
    public Customer getCustomerEntity(Long customerId) {
        return customerRepository.findById(customerId)
                .orElseThrow(() -> new ResourceNotFoundException("Customer", customerId));
    }

    @Transactional(readOnly = true)
    public CustomerResponse getCustomer(Long customerId) {
        return toResponse(getCustomerEntity(customerId));
    }

    @Transactional(readOnly = true)
    public List<CustomerResponse> listCustomers() {
        return customerRepository.findAll().stream()
                .map(this::toResponse)
                .collect(Collectors.toList());
    }

    @Transactional
    public CustomerResponse recordPurchaseSpend(Long customerId, BigDecimal orderTotal, String referenceId) {
        Customer customer = getCustomerEntity(customerId);
        BigDecimal updatedSpend = customer.getLifetimeSpend().add(orderTotal);
        customer.setLifetimeSpend(updatedSpend);
        customer.setTier(CustomerTier.fromSpend(updatedSpend));

        int earnedPoints = orderTotal.intValue();
        if (earnedPoints > 0) {
            customer.setLoyaltyPoints(customer.getLoyaltyPoints() + earnedPoints);
            LoyaltyLedger entry = new LoyaltyLedger();
            entry.setCustomer(customer);
            entry.setPointsDelta(earnedPoints);
            entry.setReason("Order purchase reward");
            entry.setReferenceId(referenceId);
            loyaltyLedgerRepository.save(entry);
        }

        return toResponse(customerRepository.save(customer));
    }

    @Transactional
    public CustomerAddressResponse addAddress(Long customerId, CustomerAddressRequest request) {
        Customer customer = customerRepository.findByIdForUpdate(customerId)
                .orElseThrow(() -> new ResourceNotFoundException("Customer", customerId));
        if (request.isDefaultAddress()) {
            List<CustomerAddress> existing = customerAddressRepository.findByCustomerId(customerId);
            for (CustomerAddress addr : existing) {
                if (addr.isDefaultAddress()) {
                    addr.setDefaultAddress(false);
                    customerAddressRepository.save(addr);
                }
            }
        }
        CustomerAddress address = new CustomerAddress();
        address.setCustomer(customer);
        address.setLine1(request.getLine1());
        address.setCity(request.getCity());
        address.setRegionCode(request.getRegionCode());
        address.setPostalCode(request.getPostalCode());
        address.setCountry(request.getCountry());
        address.setDefaultAddress(request.isDefaultAddress());
        return toAddressResponse(customerAddressRepository.save(address));
    }

    @Transactional(readOnly = true)
    public List<CustomerAddressResponse> listAddresses(Long customerId) {
        getCustomerEntity(customerId);
        return customerAddressRepository.findByCustomerId(customerId).stream()
                .map(this::toAddressResponse)
                .collect(Collectors.toList());
    }

    private CustomerResponse toResponse(Customer c) {
        return new CustomerResponse(
                c.getId(), c.getCustomerCode(), c.getFullName(), c.getEmail(),
                c.getPhone(), c.getTier(), c.getLifetimeSpend(), c.getLoyaltyPoints(), c.getRegionCode());
    }

    private CustomerAddressResponse toAddressResponse(CustomerAddress a) {
        return new CustomerAddressResponse(
                a.getId(), a.getCustomer().getId(), a.getLine1(), a.getCity(),
                a.getRegionCode(), a.getPostalCode(), a.getCountry(), a.isDefaultAddress());
    }
}
