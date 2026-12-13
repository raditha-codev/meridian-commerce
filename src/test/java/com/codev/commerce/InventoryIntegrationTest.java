package com.codev.commerce;

import com.codev.commerce.catalog.CatalogService;
import com.codev.commerce.catalog.dto.ProductRequest;
import com.codev.commerce.catalog.dto.ProductResponse;
import com.codev.commerce.common.InsufficientStockException;
import com.codev.commerce.inventory.InventoryService;
import com.codev.commerce.inventory.dto.InventoryStatusResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class InventoryIntegrationTest {

    @Autowired
    private CatalogService catalogService;

    @Autowired
    private InventoryService inventoryService;

    private ProductResponse product;

    @BeforeEach
    void setUp() {
        ProductRequest req = new ProductRequest();
        req.setSku("INV-PROD-1");
        req.setName("4K Monitor");
        req.setBasePrice(new BigDecimal("399.00"));
        product = catalogService.createProduct(req);

        inventoryService.createWarehouse("WH-EAST", "East Hub", "US-NY");
        inventoryService.createWarehouse("WH-WEST", "West Hub", "US-CA");
    }

    @Test
    void replenishesStockAcrossMultipleWarehouses() {
        inventoryService.addStock(product.getId(), "WH-EAST", 15);
        inventoryService.addStock(product.getId(), "WH-WEST", 25);

        assertThat(inventoryService.getTotalAvailableQuantity(product.getId())).isEqualTo(40);
        List<InventoryStatusResponse> statuses = inventoryService.getProductInventory(product.getId());
        assertThat(statuses).hasSize(2);
    }

    @Test
    void reservesStockAcrossWarehousesWhenNeeded() {
        inventoryService.addStock(product.getId(), "WH-EAST", 5);
        inventoryService.addStock(product.getId(), "WH-WEST", 10);

        inventoryService.reserveStock(9001L, product.getId(), 12);

        assertThat(inventoryService.getTotalAvailableQuantity(product.getId())).isEqualTo(3);
    }

    @Test
    void throwsInsufficientStockWhenRequestedExceedsTotalAvailable() {
        inventoryService.addStock(product.getId(), "WH-EAST", 4);

        assertThatThrownBy(() -> inventoryService.reserveStock(9002L, product.getId(), 5))
                .isInstanceOf(InsufficientStockException.class)
                .satisfies(ex -> {
                    InsufficientStockException ise = (InsufficientStockException) ex;
                    assertThat(ise.getRequested()).isEqualTo(5);
                    assertThat(ise.getAvailable()).isEqualTo(4);
                });
    }

    @Test
    void commitReservationsDeductsOnHandAndReserved() {
        inventoryService.addStock(product.getId(), "WH-EAST", 20);
        inventoryService.reserveStock(9003L, product.getId(), 7);
        inventoryService.commitReservations(9003L);

        List<InventoryStatusResponse> status = inventoryService.getProductInventory(product.getId());
        assertThat(status.get(0).getQuantityOnHand()).isEqualTo(13);
        assertThat(status.get(0).getQuantityReserved()).isEqualTo(0);
        assertThat(status.get(0).getAvailableQuantity()).isEqualTo(13);
    }

    @Test
    void releaseReservationsRestoresAvailableStock() {
        inventoryService.addStock(product.getId(), "WH-EAST", 20);
        inventoryService.reserveStock(9004L, product.getId(), 8);
        assertThat(inventoryService.getTotalAvailableQuantity(product.getId())).isEqualTo(12);

        inventoryService.releaseReservations(9004L);
        assertThat(inventoryService.getTotalAvailableQuantity(product.getId())).isEqualTo(20);
    }

    @Test
    void flagsLowStockBelowReorderThreshold() {
        InventoryStatusResponse status = inventoryService.addStock(product.getId(), "WH-EAST", 6);
        assertThat(status.isBelowReorderThreshold()).isTrue();
    }
}
