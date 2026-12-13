package com.codev.commerce.payment.dto;

import java.math.BigDecimal;

public class RefundResponse {

    private Long id;
    private String refundReference;
    private Long paymentId;
    private BigDecimal amount;
    private String reason;

    public RefundResponse(Long id, String refundReference, Long paymentId, BigDecimal amount, String reason) {
        this.id = id;
        this.refundReference = refundReference;
        this.paymentId = paymentId;
        this.amount = amount;
        this.reason = reason;
    }

    public Long getId() {
        return id;
    }

    public String getRefundReference() {
        return refundReference;
    }

    public Long getPaymentId() {
        return paymentId;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public String getReason() {
        return reason;
    }
}
