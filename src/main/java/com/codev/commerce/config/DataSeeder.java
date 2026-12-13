package com.codev.commerce.config;

import com.codev.commerce.catalog.CatalogService;
import com.codev.commerce.catalog.dto.CategoryRequest;
import com.codev.commerce.catalog.dto.ProductRequest;
import com.codev.commerce.catalog.dto.ProductResponse;
import com.codev.commerce.customer.CustomerService;
import com.codev.commerce.customer.dto.CreateCustomerRequest;
import com.codev.commerce.inventory.InventoryService;
import com.codev.commerce.security.CustomUserDetailsService;
import com.codev.commerce.security.Role;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

import javax.annotation.PostConstruct;
import java.math.BigDecimal;

@Component
public class DataSeeder {

    private static final Logger log = LoggerFactory.getLogger(DataSeeder.class);

    private final CommerceProperties properties;
    private final CustomUserDetailsService userDetailsService;
    private final CatalogService catalogService;
    private final InventoryService inventoryService;
    private final CustomerService customerService;

    public DataSeeder(
            CommerceProperties properties,
            CustomUserDetailsService userDetailsService,
            CatalogService catalogService,
            InventoryService inventoryService,
            CustomerService customerService) {
        this.properties = properties;
        this.userDetailsService = userDetailsService;
        this.catalogService = catalogService;
        this.inventoryService = inventoryService;
        this.customerService = customerService;
    }

    @PostConstruct
    public void logInitializationMode() {
        log.info("Meridian Commerce DataSeeder initialized (seedSampleData={})", properties.isSeedSampleData());
    }

    @EventListener(ApplicationReadyEvent.class)
    public void seedIfEnabled() {
        if (!properties.isSeedSampleData()) {
            return;
        }
        try {
            userDetailsService.registerAccount("admin", "admin@meridian.local", "AdminPass123!", Role.ADMIN);
            userDetailsService.registerAccount("staff", "staff@meridian.local", "StaffPass123!", Role.STAFF);

            CategoryRequest electronics = new CategoryRequest();
            electronics.setCode("ELECTRONICS");
            electronics.setName("Electronics");
            electronics.setDescription("Consumer electronics and accessories");
            catalogService.createCategory(electronics);

            ProductRequest laptop = new ProductRequest();
            laptop.setSku("MER-LAP-001");
            laptop.setName("Meridian Pro 14 Laptop");
            laptop.setBasePrice(new BigDecimal("1299.00"));
            laptop.setWeightKg(new BigDecimal("1.45"));
            laptop.setCategoryCode("ELECTRONICS");
            ProductResponse createdLaptop = catalogService.createProduct(laptop);

            inventoryService.createWarehouse("WH-WEST", "West Coast Fulfillment", "US-CA");
            inventoryService.addStock(createdLaptop.getId(), "WH-WEST", 50);

            CreateCustomerRequest customer = new CreateCustomerRequest();
            customer.setFullName("Asha Perera");
            customer.setEmail("asha@example.com");
            customer.setRegionCode("US-CA");
            customerService.createCustomer(customer);
        } catch (Exception ex) {
            log.debug("Sample data seed skipped: {}", ex.getMessage());
        }
    }
}
