package com.codev.commerce.payment;

import com.codev.commerce.common.BusinessRuleException;
import com.codev.commerce.common.ResourceNotFoundException;
import com.codev.commerce.config.CommerceProperties;
import com.codev.commerce.notification.AuditTrailService;
import com.codev.commerce.order.Order;
import com.codev.commerce.order.OrderService;
import com.codev.commerce.order.OrderStatus;
import com.codev.commerce.payment.dto.PaymentResponse;
import com.codev.commerce.payment.dto.ProcessPaymentRequest;
import com.codev.commerce.payment.dto.RefundResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
public class PaymentService {

    @Autowired
    private PaymentRepository paymentRepository;

    @Autowired
    private RefundRepository refundRepository;

    @Autowired
    private OrderService orderService;

    @Autowired
    private AuditTrailService auditTrailService;

    @Autowired
    private CommerceProperties commerceProperties;

    @Transactional
    public PaymentResponse processPayment(ProcessPaymentRequest request) {
        Order order = orderService.getOrderEntity(request.getOrderId());
        if (order.getStatus() != OrderStatus.PENDING_PAYMENT && order.getStatus() != OrderStatus.PAYMENT_FAILED) {
            throw new BusinessRuleException("Order is not payable in status: " + order.getStatus());
        }
        if (order.getGrandTotal().compareTo(request.getAmount()) != 0) {
            throw new BusinessRuleException("Payment amount " + request.getAmount()
                    + " does not match order grand total " + order.getGrandTotal());
        }

        Payment payment = new Payment();
        payment.setPaymentReference("PAY-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase());
        payment.setOrderId(order.getId());
        payment.setAmount(request.getAmount());
        payment.setCurrency(commerceProperties.getDefaultCurrency());
        payment.setMethod(request.getMethod());

        boolean declined = request.getPaymentToken() != null
                && request.getPaymentToken().toUpperCase().startsWith("DECLINE");

        if (declined) {
            payment.setStatus(PaymentStatus.FAILED);
            payment.setFailureReason("Issuer declined authorization");
            payment = paymentRepository.save(payment);
            auditTrailService.record("PAYMENT", payment.getPaymentReference(), "FAILED", payment.getFailureReason());
            orderService.markOrderPaymentFailed(order.getId(), payment.getFailureReason());
        } else {
            payment.setStatus(PaymentStatus.CAPTURED);
            payment = paymentRepository.save(payment);
            auditTrailService.record("PAYMENT", payment.getPaymentReference(), "CAPTURED", "Amount=" + payment.getAmount());
            orderService.markOrderPaid(order.getId(), payment.getPaymentReference());
        }

        return toResponse(payment);
    }

    @Transactional
    public RefundResponse refundPayment(Long paymentId, String reason) {
        Payment payment = paymentRepository.findById(paymentId)
                .orElseThrow(() -> new ResourceNotFoundException("Payment", paymentId));
        if (payment.getStatus() != PaymentStatus.CAPTURED) {
            throw new BusinessRuleException("Only CAPTURED payments can be refunded; current status: " + payment.getStatus());
        }

        Refund refund = new Refund();
        refund.setRefundReference("REF-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase());
        refund.setPayment(payment);
        refund.setAmount(payment.getAmount());
        refund.setReason(reason);
        refund = refundRepository.save(refund);

        payment.setStatus(PaymentStatus.REFUNDED);
        paymentRepository.save(payment);

        auditTrailService.record("PAYMENT", payment.getPaymentReference(), "REFUNDED", reason);
        orderService.markOrderRefunded(payment.getOrderId(), refund.getRefundReference());

        return new RefundResponse(
                refund.getId(),
                refund.getRefundReference(),
                payment.getId(),
                refund.getAmount(),
                refund.getReason());
    }

    @Transactional
    public List<RefundResponse> refundOrderPayments(Long orderId, String reason) {
        List<Payment> payments = paymentRepository.findByOrderId(orderId);
        List<RefundResponse> refunds = new ArrayList<>();
        for (Payment payment : payments) {
            if (payment.getStatus() == PaymentStatus.CAPTURED) {
                refunds.add(refundPayment(payment.getId(), reason));
            }
        }
        return refunds;
    }

    @Transactional(readOnly = true)
    public List<PaymentResponse> getPaymentsForOrder(Long orderId) {
        return paymentRepository.findByOrderId(orderId).stream()
                .map(this::toResponse)
                .collect(Collectors.toList());
    }

    private PaymentResponse toResponse(Payment p) {
        return new PaymentResponse(
                p.getId(),
                p.getPaymentReference(),
                p.getOrderId(),
                p.getAmount(),
                p.getCurrency(),
                p.getMethod(),
                p.getStatus(),
                p.getFailureReason());
    }
}
