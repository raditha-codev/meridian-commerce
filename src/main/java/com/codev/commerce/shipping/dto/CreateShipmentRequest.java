package com.codev.commerce.shipping.dto;

import com.codev.commerce.shipping.Carrier;

import javax.validation.constraints.NotNull;

public class CreateShipmentRequest {

    @NotNull
    private Long orderId;

    @NotNull
    private Carrier carrier = Carrier.FEDEX;

    public Long getOrderId() {
        return orderId;
    }

    public void setOrderId(Long orderId) {
        this.orderId = orderId;
    }

    public Carrier getCarrier() {
        return carrier;
    }

    public void setCarrier(Carrier carrier) {
        this.carrier = carrier;
    }
}
