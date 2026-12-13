package com.codev.commerce.payment.dto;

import javax.validation.constraints.NotBlank;

public class RefundRequest {

    @NotBlank
    private String reason;

    public RefundRequest() {
    }

    public RefundRequest(String reason) {
        this.reason = reason;
    }

    public String getReason() {
        return reason;
    }

    public void setReason(String reason) {
        this.reason = reason;
    }
}
