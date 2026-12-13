package com.codev.commerce.inventory;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface InventoryRepository extends JpaRepository<InventoryItem, Long> {

    List<InventoryItem> findByProductId(Long productId);

    Optional<InventoryItem> findByProductIdAndWarehouseId(Long productId, Long warehouseId);
}
