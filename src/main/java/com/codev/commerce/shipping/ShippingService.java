package com.codev.commerce.shipping;

import com.codev.commerce.common.BusinessRuleException;
import com.codev.commerce.common.ResourceNotFoundException;
import com.codev.commerce.order.Order;
import com.codev.commerce.order.OrderLine;
import com.codev.commerce.order.OrderService;
import com.codev.commerce.order.OrderStatus;
import com.codev.commerce.shipping.dto.CreateShipmentRequest;
import com.codev.commerce.shipping.dto.ShipmentResponse;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
public class ShippingService {

    private final ShipmentRepository shipmentRepository;
    private final OrderService orderService;

    public ShippingService(ShipmentRepository shipmentRepository, OrderService orderService) {
        this.shipmentRepository = shipmentRepository;
        this.orderService = orderService;
    }

    @Transactional
    public ShipmentResponse dispatchOrder(CreateShipmentRequest request) {
        Order order = orderService.getOrderEntity(request.getOrderId());
        if (order.getStatus() != OrderStatus.PAID) {
            throw new BusinessRuleException("Order must be PAID before dispatch; current status: " + order.getStatus());
        }

        BigDecimal totalWeightKg = BigDecimal.ZERO;
        for (OrderLine line : order.getLines()) {
            totalWeightKg = totalWeightKg.add(
                    line.getProduct().getWeightKg().multiply(BigDecimal.valueOf(line.getQuantity())));
        }

        BigDecimal cost = calculateCarrierCost(request.getCarrier(), totalWeightKg);

        Shipment shipment = new Shipment();
        shipment.setOrderId(order.getId());
        shipment.setCarrier(request.getCarrier());
        shipment.setTrackingNumber(request.getCarrier().name().substring(0, 3) + "-"
                + UUID.randomUUID().toString().substring(0, 10).toUpperCase());
        shipment.setStatus(ShipmentStatus.IN_TRANSIT);
        shipment.setShippingCost(cost);
        shipment.setDispatchedAt(LocalDateTime.now());
        shipment = shipmentRepository.save(shipment);

        orderService.markOrderFulfilled(order.getId(), shipment.getTrackingNumber());

        return toResponse(shipment);
    }

    @Transactional
    public ShipmentResponse markDelivered(Long shipmentId) {
        Shipment shipment = shipmentRepository.findById(shipmentId)
                .orElseThrow(() -> new ResourceNotFoundException("Shipment", shipmentId));
        if (shipment.getStatus() != ShipmentStatus.IN_TRANSIT) {
            throw new BusinessRuleException("Only IN_TRANSIT shipments can be marked delivered");
        }
        shipment.setStatus(ShipmentStatus.DELIVERED);
        shipment.setDeliveredAt(LocalDateTime.now());
        return toResponse(shipmentRepository.save(shipment));
    }

    @Transactional(readOnly = true)
    public List<ShipmentResponse> getShipmentsForOrder(Long orderId) {
        return shipmentRepository.findByOrderId(orderId).stream()
                .map(this::toResponse)
                .collect(Collectors.toList());
    }

    public BigDecimal calculateCarrierCost(Carrier carrier, BigDecimal weightKg) {
        BigDecimal safeWeight = weightKg == null ? BigDecimal.ONE : weightKg.max(new BigDecimal("0.5"));
        BigDecimal base;
        BigDecimal perKg;
        switch (carrier) {
            case DHL:
                base = new BigDecimal("14.00");
                perKg = new BigDecimal("3.50");
                break;
            case FEDEX:
                base = new BigDecimal("11.00");
                perKg = new BigDecimal("2.75");
                break;
            case UPS:
                base = new BigDecimal("10.00");
                perKg = new BigDecimal("2.50");
                break;
            default:
                base = new BigDecimal("6.50");
                perKg = new BigDecimal("1.25");
                break;
        }
        return base.add(safeWeight.multiply(perKg)).setScale(2, RoundingMode.HALF_UP);
    }

    private ShipmentResponse toResponse(Shipment s) {
        return new ShipmentResponse(
                s.getId(), s.getOrderId(), s.getTrackingNumber(), s.getCarrier(),
                s.getStatus(), s.getShippingCost(), s.getDispatchedAt(), s.getDeliveredAt());
    }
}
