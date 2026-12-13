package com.codev.commerce;

import com.codev.commerce.catalog.CatalogService;
import com.codev.commerce.catalog.dto.ProductRequest;
import com.codev.commerce.catalog.dto.ProductResponse;
import com.codev.commerce.common.BusinessRuleException;
import com.codev.commerce.customer.CustomerService;
import com.codev.commerce.customer.dto.CreateCustomerRequest;
import com.codev.commerce.customer.dto.CustomerResponse;
import com.codev.commerce.inventory.InventoryService;
import com.codev.commerce.notification.NotificationService;
import com.codev.commerce.order.OrderService;
import com.codev.commerce.order.OrderStatus;
import com.codev.commerce.order.dto.CreateOrderRequest;
import com.codev.commerce.order.dto.OrderLineRequest;
import com.codev.commerce.order.dto.OrderResponse;
import com.codev.commerce.payment.PaymentMethod;
import com.codev.commerce.payment.PaymentService;
import com.codev.commerce.payment.PaymentStatus;
import com.codev.commerce.payment.dto.PaymentResponse;
import com.codev.commerce.payment.dto.ProcessPaymentRequest;
import com.codev.commerce.payment.dto.RefundResponse;
import com.codev.commerce.shipping.Carrier;
import com.codev.commerce.shipping.ShippingService;
import com.codev.commerce.shipping.dto.CreateShipmentRequest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.Collections;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class OrderPaymentIntegrationTest {

    @Autowired
    private CatalogService catalogService;

    @Autowired
    private InventoryService inventoryService;

    @Autowired
    private CustomerService customerService;

    @Autowired
    private OrderService orderService;

    @Autowired
    private PaymentService paymentService;

    @Autowired
    private ShippingService shippingService;

    @Autowired
    private NotificationService notificationService;

    private ProductResponse product;
    private CustomerResponse customer;

    @BeforeEach
    void setUp() {
        ProductRequest prod = new ProductRequest();
        prod.setSku("ORD-ITEM-1");
        prod.setName("Standing Desk");
        prod.setBasePrice(new BigDecimal("200.00"));
        prod.setWeightKg(new BigDecimal("12.0"));
        product = catalogService.createProduct(prod);

        inventoryService.createWarehouse("WH-MAIN", "Main Warehouse", "US-OR");
        inventoryService.addStock(product.getId(), "WH-MAIN", 20);

        CreateCustomerRequest cust = new CreateCustomerRequest();
        cust.setFullName("Kavindi Fernando");
        cust.setEmail("kavindi@example.com");
        cust.setRegionCode("US-OR");
        customer = customerService.createCustomer(cust);
    }

    @Test
    void placesOrderInPendingPaymentAndReservesInventory() {
        OrderResponse order = orderService.placeOrder(orderRequest(2, false, null));

        assertThat(order.getStatus()).isEqualTo(OrderStatus.PENDING_PAYMENT);
        assertThat(order.getGrandTotal()).isEqualByComparingTo("400.00");
        assertThat(inventoryService.getTotalAvailableQuantity(product.getId())).isEqualTo(18);
        assertThat(orderService.getStatusHistory(order.getId())).hasSize(1);
    }

    @Test
    void processingPaymentMarksOrderPaidCommitsStockAndUpdatesCustomerLoyalty() {
        OrderResponse order = orderService.placeOrder(orderRequest(2, false, null));

        ProcessPaymentRequest payReq = new ProcessPaymentRequest();
        payReq.setOrderId(order.getId());
        payReq.setAmount(order.getGrandTotal());
        payReq.setMethod(PaymentMethod.CREDIT_CARD);
        payReq.setPaymentToken("TOK_OK_123");

        PaymentResponse payment = paymentService.processPayment(payReq);

        assertThat(payment.getStatus()).isEqualTo(PaymentStatus.CAPTURED);
        assertThat(orderService.getOrder(order.getId()).getStatus()).isEqualTo(OrderStatus.PAID);
        assertThat(inventoryService.getProductInventory(product.getId()).get(0).getQuantityOnHand()).isEqualTo(18);
        assertThat(inventoryService.getProductInventory(product.getId()).get(0).getQuantityReserved()).isEqualTo(0);

        CustomerResponse updatedCustomer = customerService.getCustomer(customer.getId());
        assertThat(updatedCustomer.getLifetimeSpend()).isEqualByComparingTo("400.00");
        assertThat(updatedCustomer.getLoyaltyPoints()).isEqualTo(400);
        assertThat(notificationService.getNotifications("ORDER", order.getOrderNumber())).hasSize(1);
    }

    @Test
    void placeOrderWithAutoCaptureCompletesOrderAndPaymentInOneFlow() {
        OrderResponse order = orderService.placeOrder(orderRequest(3, true, "TOK_AUTO"));

        assertThat(order.getStatus()).isEqualTo(OrderStatus.PAID);
        List<PaymentResponse> payments = paymentService.getPaymentsForOrder(order.getId());
        assertThat(payments).hasSize(1);
        assertThat(payments.get(0).getStatus()).isEqualTo(PaymentStatus.CAPTURED);
    }

    @Test
    void declinedPaymentMarksOrderFailedAndReleasesStockReservation() {
        OrderResponse order = orderService.placeOrder(orderRequest(2, false, null));
        assertThat(inventoryService.getTotalAvailableQuantity(product.getId())).isEqualTo(18);

        ProcessPaymentRequest payReq = new ProcessPaymentRequest();
        payReq.setOrderId(order.getId());
        payReq.setAmount(order.getGrandTotal());
        payReq.setMethod(PaymentMethod.CREDIT_CARD);
        payReq.setPaymentToken("DECLINE_INSUFFICIENT_FUNDS");

        PaymentResponse payment = paymentService.processPayment(payReq);

        assertThat(payment.getStatus()).isEqualTo(PaymentStatus.FAILED);
        assertThat(orderService.getOrder(order.getId()).getStatus()).isEqualTo(OrderStatus.PAYMENT_FAILED);
        assertThat(inventoryService.getTotalAvailableQuantity(product.getId())).isEqualTo(20);
    }

    @Test
    void rejectsPaymentWithMismatchedAmount() {
        OrderResponse order = orderService.placeOrder(orderRequest(1, false, null));

        ProcessPaymentRequest payReq = new ProcessPaymentRequest();
        payReq.setOrderId(order.getId());
        payReq.setAmount(new BigDecimal("50.00"));
        payReq.setMethod(PaymentMethod.CREDIT_CARD);

        assertThatThrownBy(() -> paymentService.processPayment(payReq))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("does not match");
    }

    @Test
    void rejectsPaymentForAlreadyPaidOrder() {
        OrderResponse order = orderService.placeOrder(orderRequest(1, true, "TOK_OK"));

        ProcessPaymentRequest duplicate = new ProcessPaymentRequest();
        duplicate.setOrderId(order.getId());
        duplicate.setAmount(order.getGrandTotal());
        duplicate.setMethod(PaymentMethod.CREDIT_CARD);

        assertThatThrownBy(() -> paymentService.processPayment(duplicate))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("not payable");
    }

    @Test
    void cancellingPendingOrderReleasesInventoryAndMarksCancelled() {
        OrderResponse order = orderService.placeOrder(orderRequest(4, false, null));
        assertThat(inventoryService.getTotalAvailableQuantity(product.getId())).isEqualTo(16);

        OrderResponse cancelled = orderService.cancelOrder(order.getId(), "Customer changed mind");

        assertThat(cancelled.getStatus()).isEqualTo(OrderStatus.CANCELLED);
        assertThat(inventoryService.getTotalAvailableQuantity(product.getId())).isEqualTo(20);
    }

    @Test
    void cancellingPaidOrderTriggersRefundAndMarksOrderRefunded() {
        OrderResponse order = orderService.placeOrder(orderRequest(2, true, "TOK_OK"));
        assertThat(order.getStatus()).isEqualTo(OrderStatus.PAID);

        OrderResponse cancelled = orderService.cancelOrder(order.getId(), "Out of spec");

        assertThat(cancelled.getStatus()).isEqualTo(OrderStatus.REFUNDED);
        List<PaymentResponse> payments = paymentService.getPaymentsForOrder(order.getId());
        assertThat(payments.get(0).getStatus()).isEqualTo(PaymentStatus.REFUNDED);
    }

    @Test
    void directPaymentRefundUpdatesOrderAndRejectsDoubleRefund() {
        OrderResponse order = orderService.placeOrder(orderRequest(1, true, "TOK_OK"));
        PaymentResponse payment = paymentService.getPaymentsForOrder(order.getId()).get(0);

        RefundResponse refund = paymentService.refundPayment(payment.getId(), "Damaged box");
        assertThat(refund.getAmount()).isEqualByComparingTo(order.getGrandTotal());
        assertThat(orderService.getOrder(order.getId()).getStatus()).isEqualTo(OrderStatus.REFUNDED);

        assertThatThrownBy(() -> paymentService.refundPayment(payment.getId(), "Duplicate refund"))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("Only CAPTURED");
    }

    @Test
    void rejectsCancellationOfFulfilledOrder() {
        OrderResponse order = orderService.placeOrder(orderRequest(1, true, "TOK_OK"));
        CreateShipmentRequest shipReq = new CreateShipmentRequest();
        shipReq.setOrderId(order.getId());
        shipReq.setCarrier(Carrier.FEDEX);
        shippingService.dispatchOrder(shipReq);

        assertThatThrownBy(() -> orderService.cancelOrder(order.getId(), "Too late"))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("already fulfilled");
    }

    private CreateOrderRequest orderRequest(int qty, boolean autoCapture, String token) {
        CreateOrderRequest req = new CreateOrderRequest();
        req.setCustomerId(customer.getId());
        req.setLines(Collections.singletonList(new OrderLineRequest(product.getId(), qty)));
        req.setRegionCode("US-OR");
        req.setAutoCapturePayment(autoCapture);
        req.setPaymentMethod(PaymentMethod.CREDIT_CARD);
        req.setPaymentToken(token);
        return req;
    }
}
