package com.codev.commerce.order;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface OrderRepository extends JpaRepository<Order, Long> {

    Optional<Order> findByOrderNumber(String orderNumber);

    List<Order> findByCustomerIdOrderByCreatedAtDesc(Long customerId);

    List<Order> findByStatus(OrderStatus status);

    @Query("SELECT COALESCE(SUM(round_currency(o.grandTotal, 2)), 0) FROM Order o WHERE o.id IN :ids")
    BigDecimal sumRoundedGrandTotalByIds(@Param("ids") Collection<Long> ids);
}
