package com.codev.commerce.payment;

import com.codev.commerce.payment.dto.PaymentResponse;
import com.codev.commerce.payment.dto.ProcessPaymentRequest;
import com.codev.commerce.payment.dto.RefundRequest;
import com.codev.commerce.payment.dto.RefundResponse;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.validation.Valid;
import java.util.List;

@RestController
@RequestMapping("/api/payments")
@Api(tags = "Payments")
public class PaymentController {

    private final PaymentService paymentService;

    public PaymentController(PaymentService paymentService) {
        this.paymentService = paymentService;
    }

    @PostMapping
    @ApiOperation("Process payment for an order")
    public ResponseEntity<PaymentResponse> processPayment(@Valid @RequestBody ProcessPaymentRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(paymentService.processPayment(request));
    }

    @PostMapping("/{id}/refund")
    @ApiOperation("Refund a captured payment")
    public RefundResponse refundPayment(@PathVariable Long id, @Valid @RequestBody RefundRequest request) {
        return paymentService.refundPayment(id, request.getReason());
    }

    @GetMapping
    @ApiOperation("List payments for an order")
    public List<PaymentResponse> listPayments(@RequestParam Long orderId) {
        return paymentService.getPaymentsForOrder(orderId);
    }
}
