package com.codev.commerce.inventory.dto;

public class InventoryStatusResponse {

    private Long productId;
    private String productSku;
    private String warehouseCode;
    private int quantityOnHand;
    private int quantityReserved;
    private int availableQuantity;
    private boolean belowReorderThreshold;

    public InventoryStatusResponse(Long productId, String productSku, String warehouseCode,
                                   int quantityOnHand, int quantityReserved, int availableQuantity,
                                   boolean belowReorderThreshold) {
        this.productId = productId;
        this.productSku = productSku;
        this.warehouseCode = warehouseCode;
        this.quantityOnHand = quantityOnHand;
        this.quantityReserved = quantityReserved;
        this.availableQuantity = availableQuantity;
        this.belowReorderThreshold = belowReorderThreshold;
    }

    public Long getProductId() {
        return productId;
    }

    public String getProductSku() {
        return productSku;
    }

    public String getWarehouseCode() {
        return warehouseCode;
    }

    public int getQuantityOnHand() {
        return quantityOnHand;
    }

    public int getQuantityReserved() {
        return quantityReserved;
    }

    public int getAvailableQuantity() {
        return availableQuantity;
    }

    public boolean isBelowReorderThreshold() {
        return belowReorderThreshold;
    }
}
