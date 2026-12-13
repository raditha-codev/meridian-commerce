package com.codev.commerce;

import com.codev.commerce.catalog.CatalogService;
import com.codev.commerce.catalog.dto.ProductRequest;
import com.codev.commerce.catalog.dto.ProductResponse;
import com.codev.commerce.common.BusinessRuleException;
import com.codev.commerce.customer.CustomerService;
import com.codev.commerce.customer.dto.CreateCustomerRequest;
import com.codev.commerce.customer.dto.CustomerResponse;
import com.codev.commerce.inventory.InventoryService;
import com.codev.commerce.notification.AuditLog;
import com.codev.commerce.notification.AuditTrailService;
import com.codev.commerce.order.OrderService;
import com.codev.commerce.order.OrderStatus;
import com.codev.commerce.order.dto.CreateOrderRequest;
import com.codev.commerce.order.dto.OrderLineRequest;
import com.codev.commerce.order.dto.OrderResponse;
import com.codev.commerce.payment.PaymentMethod;
import com.codev.commerce.reporting.ReportingService;
import com.codev.commerce.reporting.RevenueReportResponse;
import com.codev.commerce.shipping.Carrier;
import com.codev.commerce.shipping.ShipmentStatus;
import com.codev.commerce.shipping.ShippingService;
import com.codev.commerce.shipping.dto.CreateShipmentRequest;
import com.codev.commerce.shipping.dto.ShipmentResponse;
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
class ShippingAndReportingIntegrationTest {

    @Autowired
    private CatalogService catalogService;

    @Autowired
    private InventoryService inventoryService;

    @Autowired
    private CustomerService customerService;

    @Autowired
    private OrderService orderService;

    @Autowired
    private ShippingService shippingService;

    @Autowired
    private ReportingService reportingService;

    @Autowired
    private AuditTrailService auditTrailService;

    private ProductResponse product;
    private CustomerResponse customer;

    @BeforeEach
    void setUp() {
        ProductRequest prod = new ProductRequest();
        prod.setSku("SHIP-ITEM-1");
        prod.setName("Docking Station");
        prod.setBasePrice(new BigDecimal("180.00"));
        prod.setWeightKg(new BigDecimal("2.0"));
        product = catalogService.createProduct(prod);

        inventoryService.createWarehouse("WH-SHIP", "Ship Hub", "US-OR");
        inventoryService.addStock(product.getId(), "WH-SHIP", 30);

        CreateCustomerRequest cust = new CreateCustomerRequest();
        cust.setFullName("Dilshan Jayasuriya");
        cust.setEmail("dilshan@example.com");
        cust.setRegionCode("US-OR");
        customer = customerService.createCustomer(cust);
    }

    @Test
    void dispatchesPaidOrderCreatesTrackingAndMarksFulfilled() {
        OrderResponse order = placeOrder(1, true);

        CreateShipmentRequest shipReq = new CreateShipmentRequest();
        shipReq.setOrderId(order.getId());
        shipReq.setCarrier(Carrier.DHL);

        ShipmentResponse shipment = shippingService.dispatchOrder(shipReq);

        assertThat(shipment.getStatus()).isEqualTo(ShipmentStatus.IN_TRANSIT);
        assertThat(shipment.getTrackingNumber()).startsWith("DHL-");
        assertThat(shipment.getShippingCost()).isEqualByComparingTo("21.00");
        assertThat(orderService.getOrder(order.getId()).getStatus()).isEqualTo(OrderStatus.FULFILLED);
    }

    @Test
    void rejectsDispatchForUnpaidOrder() {
        OrderResponse unpaid = placeOrder(1, false);
        CreateShipmentRequest shipReq = new CreateShipmentRequest();
        shipReq.setOrderId(unpaid.getId());
        shipReq.setCarrier(Carrier.UPS);

        assertThatThrownBy(() -> shippingService.dispatchOrder(shipReq))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("must be PAID");
    }

    @Test
    void marksShipmentDeliveredWithTimestamp() {
        OrderResponse order = placeOrder(1, true);
        CreateShipmentRequest shipReq = new CreateShipmentRequest();
        shipReq.setOrderId(order.getId());
        shipReq.setCarrier(Carrier.UPS);
        ShipmentResponse shipment = shippingService.dispatchOrder(shipReq);

        ShipmentResponse delivered = shippingService.markDelivered(shipment.getId());
        assertThat(delivered.getStatus()).isEqualTo(ShipmentStatus.DELIVERED);
        assertThat(delivered.getDeliveredAt()).isNotNull();
    }

    @Test
    void revenueReportAggregatesPaidFulfilledAndRefundedOrders() {
        OrderResponse paid = placeOrder(1, true);
        OrderResponse fulfilled = placeOrder(2, true);
        CreateShipmentRequest shipReq = new CreateShipmentRequest();
        shipReq.setOrderId(fulfilled.getId());
        shipReq.setCarrier(Carrier.LOCAL_COURIER);
        shippingService.dispatchOrder(shipReq);

        OrderResponse refunded = placeOrder(1, true);
        orderService.cancelOrder(refunded.getId(), "Refund test");

        RevenueReportResponse report = reportingService.buildRevenueSummary();
        assertThat(report.getPaidOrders()).isGreaterThanOrEqualTo(1);
        assertThat(report.getFulfilledOrders()).isGreaterThanOrEqualTo(1);
        assertThat(report.getRefundedOrders()).isGreaterThanOrEqualTo(1);
        assertThat(report.getGrossRevenue()).isGreaterThanOrEqualTo(paid.getGrandTotal().add(fulfilled.getGrandTotal()));
    }

    @Test
    void auditTrailRecordsOrderLifecycleEvents() {
        OrderResponse order = placeOrder(1, true);
        CreateShipmentRequest shipReq = new CreateShipmentRequest();
        shipReq.setOrderId(order.getId());
        shipReq.setCarrier(Carrier.FEDEX);
        shippingService.dispatchOrder(shipReq);

        List<AuditLog> logs = auditTrailService.getHistory("ORDER", order.getOrderNumber());
        assertThat(logs).extracting(AuditLog::getAction)
                .containsExactly("PLACED", "PAID", "FULFILLED");
    }

    private OrderResponse placeOrder(int qty, boolean autoCapture) {
        CreateOrderRequest req = new CreateOrderRequest();
        req.setCustomerId(customer.getId());
        req.setLines(Collections.singletonList(new OrderLineRequest(product.getId(), qty)));
        req.setRegionCode("US-OR");
        req.setAutoCapturePayment(autoCapture);
        req.setPaymentMethod(PaymentMethod.CREDIT_CARD);
        req.setPaymentToken("TOK_SHIP_OK");
        return orderService.placeOrder(req);
    }
}
