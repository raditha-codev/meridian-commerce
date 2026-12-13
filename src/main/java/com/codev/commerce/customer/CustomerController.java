package com.codev.commerce.customer;

import com.codev.commerce.customer.dto.CreateCustomerRequest;
import com.codev.commerce.customer.dto.CustomerAddressRequest;
import com.codev.commerce.customer.dto.CustomerAddressResponse;
import com.codev.commerce.customer.dto.CustomerResponse;
import com.codev.commerce.customer.dto.TierSummaryResponse;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.validation.Valid;
import java.util.Collections;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/customers")
@Api(tags = "Customers")
public class CustomerController {

    private final CustomerService customerService;
    private final CustomerTierService customerTierService;

    public CustomerController(CustomerService customerService, CustomerTierService customerTierService) {
        this.customerService = customerService;
        this.customerTierService = customerTierService;
    }

    @PostMapping
    @ApiOperation("Register a new customer")
    public ResponseEntity<CustomerResponse> createCustomer(@Valid @RequestBody CreateCustomerRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(customerService.createCustomer(request));
    }

    @GetMapping("/{id}")
    @ApiOperation("Get customer profile by id")
    public CustomerResponse getCustomer(@PathVariable Long id) {
        return customerService.getCustomer(id);
    }

    @GetMapping
    @ApiOperation("List all customers")
    public List<CustomerResponse> listCustomers() {
        return customerService.listCustomers();
    }

    @GetMapping("/{id}/tier")
    @ApiOperation("Get customer loyalty tier summary")
    public TierSummaryResponse getTierSummary(@PathVariable Long id) {
        return customerTierService.getTierSummary(id, Collections.emptyMap());
    }

    @PostMapping("/{id}/tier/preview")
    @ApiOperation("Preview customer loyalty tier after a prospective basket")
    public TierSummaryResponse previewTier(@PathVariable Long id, @RequestBody Map<Long, Integer> basket) {
        return customerTierService.getTierSummary(id, basket);
    }

    @PostMapping("/{id}/addresses")
    @ApiOperation("Add a shipping or billing address for a customer")
    public ResponseEntity<CustomerAddressResponse> addAddress(
            @PathVariable Long id,
            @Valid @RequestBody CustomerAddressRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(customerService.addAddress(id, request));
    }

    @GetMapping("/{id}/addresses")
    @ApiOperation("List addresses for a customer")
    public List<CustomerAddressResponse> listAddresses(@PathVariable Long id) {
        return customerService.listAddresses(id);
    }
}
