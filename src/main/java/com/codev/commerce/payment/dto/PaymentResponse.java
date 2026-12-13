package com.codev.commerce.payment.dto;

import com.codev.commerce.payment.PaymentMethod;
import com.codev.commerce.payment.PaymentStatus;

import java.math.BigDecimal;

public class PaymentResponse {

    private Long id;
    private String paymentReference;
    private Long orderId;
    private BigDecimal amount;
    private String currency;
    private PaymentMethod method;
    private PaymentStatus status;
    private String failureReason;

    public PaymentResponse(Long id, String paymentReference, Long orderId, BigDecimal amount,
                           String currency, PaymentMethod method, PaymentStatus status, String failureReason) {
        this.id = id;
        this.paymentReference = paymentReference;
        this.orderId = orderId;
        this.amount = amount;
        this.currency = currency;
        this.method = method;
        this.status = status;
        this.failureReason = failureReason;
    }

    public Long getId() {
        return id;
    }

    public String getPaymentReference() {
        return paymentReference;
    }

    public Long getOrderId() {
        return orderId;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public String getCurrency() {
        return currency;
    }

    public PaymentMethod getMethod() {
        return method;
    }

    public PaymentStatus getStatus() {
        return status;
    }

    public String getFailureReason() {
        return failureReason;
    }
}
