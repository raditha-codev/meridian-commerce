package com.codev.commerce.order.dto;

import javax.validation.constraints.Min;
import javax.validation.constraints.NotNull;

public class OrderLineRequest {

    @NotNull
    private Long productId;

    @Min(1)
    private int quantity;

    public OrderLineRequest() {
    }

    public OrderLineRequest(Long productId, int quantity) {
        this.productId = productId;
        this.quantity = quantity;
    }

    public Long getProductId() {
        return productId;
    }

    public void setProductId(Long productId) {
        this.productId = productId;
    }

    public int getQuantity() {
        return quantity;
    }

    public void setQuantity(int quantity) {
        this.quantity = quantity;
    }
}
