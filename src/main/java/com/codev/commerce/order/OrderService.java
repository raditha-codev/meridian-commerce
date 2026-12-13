package com.codev.commerce.order;

import com.codev.commerce.catalog.CatalogService;
import com.codev.commerce.catalog.Product;
import com.codev.commerce.common.BusinessRuleException;
import com.codev.commerce.common.ResourceNotFoundException;
import com.codev.commerce.customer.Customer;
import com.codev.commerce.customer.CustomerService;
import com.codev.commerce.inventory.InventoryService;
import com.codev.commerce.notification.AuditTrailService;
import com.codev.commerce.notification.NotificationService;
import com.codev.commerce.order.dto.CreateOrderRequest;
import com.codev.commerce.order.dto.OrderLineRequest;
import com.codev.commerce.order.dto.OrderLineResponse;
import com.codev.commerce.order.dto.OrderResponse;
import com.codev.commerce.payment.PaymentService;
import com.codev.commerce.payment.dto.ProcessPaymentRequest;
import com.codev.commerce.pricing.DiscountService;
import com.codev.commerce.pricing.PricingService;
import com.codev.commerce.pricing.dto.PriceQuoteLineRequest;
import com.codev.commerce.pricing.dto.PriceQuoteRequest;
import com.codev.commerce.pricing.dto.PriceQuoteResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
public class OrderService {

    @Autowired
    private OrderRepository orderRepository;

    @Autowired
    private OrderStatusHistoryRepository statusHistoryRepository;

    @Autowired
    private CustomerService customerService;

    @Autowired
    private CatalogService catalogService;

    @Autowired
    private InventoryService inventoryService;

    @Autowired
    private PricingService pricingService;

    @Autowired
    private DiscountService discountService;

    @Autowired
    private PaymentService paymentService;

    @Autowired
    private NotificationService notificationService;

    @Autowired
    private AuditTrailService auditTrailService;

    @Transactional
    public OrderResponse placeOrder(CreateOrderRequest request) {
        Customer customer = customerService.getCustomerEntity(request.getCustomerId());

        PriceQuoteRequest quoteRequest = new PriceQuoteRequest();
        quoteRequest.setCustomerId(customer.getId());
        quoteRequest.setCouponCode(request.getCouponCode());
        quoteRequest.setRegionCode(request.getRegionCode());
        quoteRequest.setLines(request.getLines().stream()
                .map(l -> new PriceQuoteLineRequest(l.getProductId(), l.getQuantity()))
                .collect(Collectors.toList()));

        PriceQuoteResponse quote = pricingService.calculateQuote(quoteRequest);

        Order order = new Order();
        order.setOrderNumber("ORD-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase());
        order.setCustomer(customer);
        order.setStatus(OrderStatus.PENDING_PAYMENT);
        order.setSubtotal(quote.getSubtotal());
        order.setDiscountTotal(quote.getVolumeDiscount().add(quote.getDiscounts().getTotalDiscount()));
        order.setTaxTotal(quote.getTaxAmount());
        order.setShippingTotal(quote.getShippingEstimate());
        order.setGrandTotal(quote.getGrandTotal());
        order.setCouponCode(quote.getDiscounts().getAppliedCouponCode());
        order.setRegionCode(request.getRegionCode() != null && !request.getRegionCode().isBlank()
                ? request.getRegionCode()
                : customer.getRegionCode());

        for (OrderLineRequest lineReq : request.getLines()) {
            Product product = catalogService.getProductEntity(lineReq.getProductId());
            OrderLine line = new OrderLine();
            line.setProduct(product);
            line.setQuantity(lineReq.getQuantity());
            line.setUnitPrice(product.getBasePrice());
            line.setLineTotal(product.getBasePrice().multiply(BigDecimal.valueOf(lineReq.getQuantity())));
            order.addLine(line);
        }

        order = orderRepository.save(order);

        for (OrderLine line : order.getLines()) {
            inventoryService.reserveStock(order.getId(), line.getProduct().getId(), line.getQuantity());
        }

        if (order.getCouponCode() != null) {
            discountService.recordCouponRedemption(order.getCouponCode());
        }

        recordStatusChange(order.getId(), null, OrderStatus.PENDING_PAYMENT, "Order placed");
        auditTrailService.record("ORDER", order.getOrderNumber(), "PLACED", "Grand total=" + order.getGrandTotal());

        if (request.isAutoCapturePayment()) {
            ProcessPaymentRequest paymentRequest = new ProcessPaymentRequest();
            paymentRequest.setOrderId(order.getId());
            paymentRequest.setAmount(order.getGrandTotal());
            paymentRequest.setMethod(request.getPaymentMethod());
            paymentRequest.setPaymentToken(request.getPaymentToken());
            paymentService.processPayment(paymentRequest);
            order = getOrderEntity(order.getId());
        }

        return toResponse(order);
    }

    @Transactional
    public OrderResponse cancelOrder(Long orderId, String reason) {
        Order order = getOrderEntity(orderId);
        if (order.getStatus() == OrderStatus.FULFILLED) {
            throw new BusinessRuleException("Cannot cancel an already fulfilled order");
        }
        if (order.getStatus() == OrderStatus.CANCELLED || order.getStatus() == OrderStatus.REFUNDED) {
            throw new BusinessRuleException("Order is already closed: " + order.getStatus());
        }

        OrderStatus previous = order.getStatus();
        if (previous == OrderStatus.PAID) {
            paymentService.refundOrderPayments(order.getId(), reason);
            order = getOrderEntity(orderId);
        } else {
            inventoryService.releaseReservations(order.getId());
            order.setStatus(OrderStatus.CANCELLED);
            order = orderRepository.save(order);
            recordStatusChange(order.getId(), previous, OrderStatus.CANCELLED, reason);
            auditTrailService.record("ORDER", order.getOrderNumber(), "CANCELLED", reason);
        }

        notificationService.sendEmail(
                order.getCustomer().getEmail(),
                "Order " + order.getOrderNumber() + " updated",
                "Your order status is now " + order.getStatus() + ". Reason: " + reason,
                "ORDER",
                order.getOrderNumber());

        return toResponse(order);
    }

    @Transactional
    public void markOrderPaid(Long orderId, String paymentReference) {
        Order order = getOrderEntity(orderId);
        OrderStatus previous = order.getStatus();
        order.setStatus(OrderStatus.PAID);
        orderRepository.save(order);

        inventoryService.commitReservations(orderId);
        customerService.recordPurchaseSpend(order.getCustomer().getId(), order.getGrandTotal(), order.getOrderNumber());
        recordStatusChange(orderId, previous, OrderStatus.PAID, "Payment captured: " + paymentReference);
        auditTrailService.record("ORDER", order.getOrderNumber(), "PAID", "Payment=" + paymentReference);
        notificationService.sendEmail(
                order.getCustomer().getEmail(),
                "Payment confirmed for " + order.getOrderNumber(),
                "Payment " + paymentReference + " captured for " + order.getGrandTotal(),
                "ORDER",
                order.getOrderNumber());
    }

    @Transactional
    public void markOrderPaymentFailed(Long orderId, String reason) {
        Order order = getOrderEntity(orderId);
        OrderStatus previous = order.getStatus();
        order.setStatus(OrderStatus.PAYMENT_FAILED);
        orderRepository.save(order);

        inventoryService.releaseReservations(orderId);
        recordStatusChange(orderId, previous, OrderStatus.PAYMENT_FAILED, reason);
        auditTrailService.record("ORDER", order.getOrderNumber(), "PAYMENT_FAILED", reason);
    }

    @Transactional
    public void markOrderRefunded(Long orderId, String refundReference) {
        Order order = getOrderEntity(orderId);
        OrderStatus previous = order.getStatus();
        order.setStatus(OrderStatus.REFUNDED);
        orderRepository.save(order);

        recordStatusChange(orderId, previous, OrderStatus.REFUNDED, "Refund issued: " + refundReference);
        auditTrailService.record("ORDER", order.getOrderNumber(), "REFUNDED", "Refund=" + refundReference);
    }

    @Transactional
    public void markOrderFulfilled(Long orderId, String trackingNumber) {
        Order order = getOrderEntity(orderId);
        if (order.getStatus() != OrderStatus.PAID) {
            throw new BusinessRuleException("Only PAID orders can be fulfilled; current status: " + order.getStatus());
        }
        OrderStatus previous = order.getStatus();
        order.setStatus(OrderStatus.FULFILLED);
        orderRepository.save(order);

        recordStatusChange(orderId, previous, OrderStatus.FULFILLED, "Shipped with tracking " + trackingNumber);
        auditTrailService.record("ORDER", order.getOrderNumber(), "FULFILLED", "Tracking=" + trackingNumber);
    }

    @Transactional(readOnly = true)
    public Order getOrderEntity(Long orderId) {
        return orderRepository.findById(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Order", orderId));
    }

    @Transactional(readOnly = true)
    public OrderResponse getOrder(Long orderId) {
        return toResponse(getOrderEntity(orderId));
    }

    @Transactional(readOnly = true)
    public List<OrderResponse> getOrdersForCustomer(Long customerId) {
        return orderRepository.findByCustomerIdOrderByCreatedAtDesc(customerId).stream()
                .map(this::toResponse)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public List<OrderStatusHistory> getStatusHistory(Long orderId) {
        return statusHistoryRepository.findByOrderIdOrderByCreatedAtAsc(orderId);
    }

    private void recordStatusChange(Long orderId, OrderStatus from, OrderStatus to, String note) {
        OrderStatusHistory history = new OrderStatusHistory();
        history.setOrderId(orderId);
        history.setFromStatus(from);
        history.setToStatus(to);
        history.setNote(note);
        statusHistoryRepository.save(history);
    }

    private OrderResponse toResponse(Order order) {
        List<OrderLineResponse> lines = order.getLines().stream()
                .map(l -> new OrderLineResponse(
                        l.getProduct().getId(),
                        l.getProduct().getSku(),
                        l.getProduct().getName(),
                        l.getQuantity(),
                        l.getUnitPrice(),
                        l.getLineTotal()))
                .collect(Collectors.toList());
        return new OrderResponse(
                order.getId(),
                order.getOrderNumber(),
                order.getCustomer().getId(),
                order.getStatus(),
                order.getSubtotal(),
                order.getDiscountTotal(),
                order.getTaxTotal(),
                order.getShippingTotal(),
                order.getGrandTotal(),
                lines);
    }
}
