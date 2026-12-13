package com.codev.commerce.inventory;

import com.codev.commerce.inventory.dto.InventoryStatusResponse;
import com.codev.commerce.inventory.dto.StockAdjustmentRequest;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.validation.Valid;
import java.util.List;

@RestController
@RequestMapping("/api/inventory")
@Api(tags = "Inventory")
public class InventoryController {

    private final InventoryService inventoryService;

    public InventoryController(InventoryService inventoryService) {
        this.inventoryService = inventoryService;
    }

    @GetMapping("/products/{productId}")
    @ApiOperation("Inspect stock levels for a product across warehouses")
    public List<InventoryStatusResponse> getProductInventory(@PathVariable Long productId) {
        return inventoryService.getProductInventory(productId);
    }

    @PostMapping("/replenish")
    @PreAuthorize("hasAnyRole('ADMIN', 'STAFF')")
    @ApiOperation("Replenish inventory stock in a warehouse")
    public InventoryStatusResponse replenish(@Valid @RequestBody StockAdjustmentRequest request) {
        return inventoryService.addStock(
                request.getProductId(), request.getWarehouseCode(), request.getQuantityDelta());
    }
}
