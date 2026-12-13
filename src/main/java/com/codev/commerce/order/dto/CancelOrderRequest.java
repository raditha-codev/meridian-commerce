package com.codev.commerce.order.dto;

import javax.validation.constraints.NotBlank;

public class CancelOrderRequest {

    @NotBlank
    private String reason;

    public CancelOrderRequest() {
    }

    public CancelOrderRequest(String reason) {
        this.reason = reason;
    }

    public String getReason() {
        return reason;
    }

    public void setReason(String reason) {
        this.reason = reason;
    }
}
