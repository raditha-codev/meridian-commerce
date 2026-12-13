package com.codev.commerce.shipping.dto;

import com.codev.commerce.shipping.Carrier;
import com.codev.commerce.shipping.ShipmentStatus;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public class ShipmentResponse {

    private Long id;
    private Long orderId;
    private String trackingNumber;
    private Carrier carrier;
    private ShipmentStatus status;
    private BigDecimal shippingCost;
    private LocalDateTime dispatchedAt;
    private LocalDateTime deliveredAt;

    public ShipmentResponse(Long id, Long orderId, String trackingNumber, Carrier carrier,
                            ShipmentStatus status, BigDecimal shippingCost,
                            LocalDateTime dispatchedAt, LocalDateTime deliveredAt) {
        this.id = id;
        this.orderId = orderId;
        this.trackingNumber = trackingNumber;
        this.carrier = carrier;
        this.status = status;
        this.shippingCost = shippingCost;
        this.dispatchedAt = dispatchedAt;
        this.deliveredAt = deliveredAt;
    }

    public Long getId() {
        return id;
    }

    public Long getOrderId() {
        return orderId;
    }

    public String getTrackingNumber() {
        return trackingNumber;
    }

    public Carrier getCarrier() {
        return carrier;
    }

    public ShipmentStatus getStatus() {
        return status;
    }

    public BigDecimal getShippingCost() {
        return shippingCost;
    }

    public LocalDateTime getDispatchedAt() {
        return dispatchedAt;
    }

    public LocalDateTime getDeliveredAt() {
        return deliveredAt;
    }
}
