package com.codev.commerce.inventory;

import com.codev.commerce.catalog.CatalogService;
import com.codev.commerce.catalog.Product;
import com.codev.commerce.common.InsufficientStockException;
import com.codev.commerce.common.ResourceNotFoundException;
import com.codev.commerce.inventory.dto.InventoryStatusResponse;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Service
public class InventoryService {

    private final InventoryRepository inventoryRepository;
    private final WarehouseRepository warehouseRepository;
    private final StockReservationRepository reservationRepository;
    private final CatalogService catalogService;

    public InventoryService(
            InventoryRepository inventoryRepository,
            WarehouseRepository warehouseRepository,
            StockReservationRepository reservationRepository,
            CatalogService catalogService) {
        this.inventoryRepository = inventoryRepository;
        this.warehouseRepository = warehouseRepository;
        this.reservationRepository = reservationRepository;
        this.catalogService = catalogService;
    }

    @Transactional
    public Warehouse createWarehouse(String code, String name, String regionCode) {
        Warehouse warehouse = new Warehouse();
        warehouse.setCode(code);
        warehouse.setName(name);
        warehouse.setRegionCode(regionCode);
        warehouse.setActive(true);
        return warehouseRepository.save(warehouse);
    }

    @Transactional
    public InventoryStatusResponse addStock(Long productId, String warehouseCode, int quantity) {
        Product product = catalogService.getProductEntity(productId);
        Warehouse warehouse = warehouseRepository.findByCode(warehouseCode)
                .orElseThrow(() -> new ResourceNotFoundException("Warehouse", warehouseCode));

        InventoryItem item = inventoryRepository.findByProductIdAndWarehouseId(productId, warehouse.getId())
                .orElseGet(() -> {
                    InventoryItem created = new InventoryItem();
                    created.setProduct(product);
                    created.setWarehouse(warehouse);
                    created.setQuantityOnHand(0);
                    created.setQuantityReserved(0);
                    return created;
                });

        item.setQuantityOnHand(item.getQuantityOnHand() + quantity);
        return toResponse(inventoryRepository.save(item));
    }

    @Transactional(readOnly = true)
    public int getTotalAvailableQuantity(Long productId) {
        return inventoryRepository.findByProductId(productId).stream()
                .mapToInt(InventoryItem::getAvailableQuantity)
                .sum();
    }

    @Transactional(readOnly = true)
    public List<InventoryStatusResponse> getProductInventory(Long productId) {
        return inventoryRepository.findByProductId(productId).stream()
                .map(this::toResponse)
                .collect(Collectors.toList());
    }

    @Transactional
    public void reserveStock(Long orderId, Long productId, int quantity) {
        List<InventoryItem> items = inventoryRepository.findByProductId(productId);
        int totalAvailable = items.stream().mapToInt(InventoryItem::getAvailableQuantity).sum();
        if (totalAvailable < quantity) {
            throw new InsufficientStockException(productId, quantity, totalAvailable);
        }

        int remaining = quantity;
        for (InventoryItem item : items) {
            if (remaining <= 0) {
                break;
            }
            int available = item.getAvailableQuantity();
            if (available > 0) {
                int toReserve = Math.min(available, remaining);
                item.setQuantityReserved(item.getQuantityReserved() + toReserve);
                inventoryRepository.save(item);

                StockReservation reservation = new StockReservation();
                reservation.setOrderId(orderId);
                reservation.setInventoryItem(item);
                reservation.setQuantity(toReserve);
                reservation.setStatus(ReservationStatus.RESERVED);
                reservationRepository.save(reservation);

                remaining -= toReserve;
            }
        }
    }

    @Transactional
    public void commitReservations(Long orderId) {
        List<StockReservation> reservations = reservationRepository.findByOrderId(orderId);
        for (StockReservation reservation : reservations) {
            if (reservation.getStatus() == ReservationStatus.RESERVED) {
                InventoryItem item = reservation.getInventoryItem();
                item.setQuantityOnHand(Math.max(0, item.getQuantityOnHand() - reservation.getQuantity()));
                item.setQuantityReserved(Math.max(0, item.getQuantityReserved() - reservation.getQuantity()));
                inventoryRepository.save(item);

                reservation.setStatus(ReservationStatus.COMMITTED);
                reservationRepository.save(reservation);
            }
        }
    }

    @Transactional
    public void releaseReservations(Long orderId) {
        List<StockReservation> reservations = reservationRepository.findByOrderId(orderId);
        for (StockReservation reservation : reservations) {
            if (reservation.getStatus() == ReservationStatus.RESERVED) {
                InventoryItem item = reservation.getInventoryItem();
                item.setQuantityReserved(Math.max(0, item.getQuantityReserved() - reservation.getQuantity()));
                inventoryRepository.save(item);

                reservation.setStatus(ReservationStatus.RELEASED);
                reservationRepository.save(reservation);
            }
        }
    }

    private InventoryStatusResponse toResponse(InventoryItem item) {
        return new InventoryStatusResponse(
                item.getProduct().getId(),
                item.getProduct().getSku(),
                item.getWarehouse().getCode(),
                item.getQuantityOnHand(),
                item.getQuantityReserved(),
                item.getAvailableQuantity(),
                item.isBelowReorderThreshold());
    }
}
