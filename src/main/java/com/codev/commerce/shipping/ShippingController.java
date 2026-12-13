package com.codev.commerce.shipping;

import com.codev.commerce.shipping.dto.CreateShipmentRequest;
import com.codev.commerce.shipping.dto.ShipmentResponse;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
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
@RequestMapping("/api/shipments")
@Api(tags = "Shipping")
public class ShippingController {

    private final ShippingService shippingService;

    public ShippingController(ShippingService shippingService) {
        this.shippingService = shippingService;
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'STAFF')")
    @ApiOperation("Dispatch a paid order and create shipment tracking")
    public ResponseEntity<ShipmentResponse> dispatch(@Valid @RequestBody CreateShipmentRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(shippingService.dispatchOrder(request));
    }

    @PostMapping("/{id}/deliver")
    @PreAuthorize("hasAnyRole('ADMIN', 'STAFF')")
    @ApiOperation("Mark an in-transit shipment as delivered")
    public ShipmentResponse markDelivered(@PathVariable Long id) {
        return shippingService.markDelivered(id);
    }

    @GetMapping
    @ApiOperation("List shipments for an order")
    public List<ShipmentResponse> listShipments(@RequestParam Long orderId) {
        return shippingService.getShipmentsForOrder(orderId);
    }
}
