package com.codev.commerce.order.dto;

import com.codev.commerce.order.OrderStatus;

import java.math.BigDecimal;
import java.util.List;

public class OrderResponse {

    private Long id;
    private String orderNumber;
    private Long customerId;
    private OrderStatus status;
    private BigDecimal subtotal;
    private BigDecimal discountTotal;
    private BigDecimal taxTotal;
    private BigDecimal shippingTotal;
    private BigDecimal grandTotal;
    private List<OrderLineResponse> lines;

    public OrderResponse(Long id, String orderNumber, Long customerId, OrderStatus status,
                         BigDecimal subtotal, BigDecimal discountTotal, BigDecimal taxTotal,
                         BigDecimal shippingTotal, BigDecimal grandTotal, List<OrderLineResponse> lines) {
        this.id = id;
        this.orderNumber = orderNumber;
        this.customerId = customerId;
        this.status = status;
        this.subtotal = subtotal;
        this.discountTotal = discountTotal;
        this.taxTotal = taxTotal;
        this.shippingTotal = shippingTotal;
        this.grandTotal = grandTotal;
        this.lines = lines;
    }

    public Long getId() {
        return id;
    }

    public String getOrderNumber() {
        return orderNumber;
    }

    public Long getCustomerId() {
        return customerId;
    }

    public OrderStatus getStatus() {
        return status;
    }

    public BigDecimal getSubtotal() {
        return subtotal;
    }

    public BigDecimal getDiscountTotal() {
        return discountTotal;
    }

    public BigDecimal getTaxTotal() {
        return taxTotal;
    }

    public BigDecimal getShippingTotal() {
        return shippingTotal;
    }

    public BigDecimal getGrandTotal() {
        return grandTotal;
    }

    public List<OrderLineResponse> getLines() {
        return lines;
    }
}
