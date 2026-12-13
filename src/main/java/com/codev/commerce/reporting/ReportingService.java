package com.codev.commerce.reporting;

import com.codev.commerce.order.Order;
import com.codev.commerce.order.OrderRepository;
import com.codev.commerce.order.OrderStatus;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.persistence.EntityManager;
import javax.persistence.PersistenceContext;
import javax.persistence.criteria.CriteriaBuilder;
import javax.persistence.criteria.CriteriaQuery;
import javax.persistence.criteria.Root;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class ReportingService {

    private final OrderRepository orderRepository;

    @PersistenceContext
    private EntityManager entityManager;

    ReportingService() {
        this(null);
    }

    @Autowired
    public ReportingService(OrderRepository orderRepository) {
        this.orderRepository = orderRepository;
    }

    @Transactional(readOnly = true)
    public RevenueReportResponse buildRevenueSummary() {
        CriteriaBuilder cb = entityManager.getCriteriaBuilder();
        CriteriaQuery<Order> query = cb.createQuery(Order.class);
        Root<Order> root = query.from(Order.class);
        query.select(root);

        List<Order> allOrders = entityManager.createQuery(query).getResultList();

        long paid = 0;
        long fulfilled = 0;
        long refunded = 0;
        BigDecimal totalDiscounts = BigDecimal.ZERO;
        List<Long> revenueOrderIds = new ArrayList<>();
        Map<String, Long> byStatus = new LinkedHashMap<>();

        for (OrderStatus status : OrderStatus.values()) {
            byStatus.put(status.name(), 0L);
        }

        for (Order order : allOrders) {
            byStatus.merge(order.getStatus().name(), 1L, Long::sum);
            if (order.getStatus() == OrderStatus.PAID) {
                paid++;
                revenueOrderIds.add(order.getId());
                totalDiscounts = totalDiscounts.add(order.getDiscountTotal());
            } else if (order.getStatus() == OrderStatus.FULFILLED) {
                fulfilled++;
                revenueOrderIds.add(order.getId());
                totalDiscounts = totalDiscounts.add(order.getDiscountTotal());
            } else if (order.getStatus() == OrderStatus.REFUNDED) {
                refunded++;
            }
        }

        BigDecimal grossRevenue = revenueOrderIds.isEmpty()
                ? BigDecimal.ZERO
                : orderRepository.sumRoundedGrandTotalByIds(revenueOrderIds);

        return new RevenueReportResponse(
                allOrders.size(),
                paid,
                fulfilled,
                refunded,
                grossRevenue.setScale(2, RoundingMode.HALF_UP),
                totalDiscounts.setScale(2, RoundingMode.HALF_UP),
                byStatus);
    }

    @Transactional(readOnly = true)
    @SuppressWarnings("unchecked")
    public List<RegionalTaxSummaryResponse> buildRegionalTaxSummary(int minOrders) {
        String jpql = "SELECT COALESCE(o.regionCode, 'UNSPECIFIED'), COUNT(o), "
                + "COALESCE(SUM(o.subtotal - o.discountTotal), 0), "
                + "COALESCE(SUM(o.taxTotal), 0), "
                + "COALESCE(SUM(o.grandTotal), 0) "
                + "FROM Order o "
                + "WHERE o.status IN (:statuses) "
                + "GROUP BY o.regionCode "
                + "ORDER BY o.regionCode ASC";

        List<Object[]> rows = entityManager.createQuery(jpql)
                .setParameter("statuses", Arrays.asList(OrderStatus.PAID, OrderStatus.FULFILLED))
                .getResultList();

        return mapRegionalRows(rows, minOrders);
    }

    List<RegionalTaxSummaryResponse> mapRegionalRows(List<Object[]> rows, int minOrders) {
        return rows.stream()
                .map(this::mapRegionalRow)
                .filter(summary -> summary.getOrderCount() >= minOrders)
                .collect(Collectors.toList());
    }

    RegionalTaxSummaryResponse mapRegionalRow(Object[] row) {
        String regionCode = row[0] != null ? row[0].toString() : "UNSPECIFIED";
        long orderCount = ((Number) row[1]).longValue();
        BigDecimal taxableSubtotal = toScaledAmount((Number) row[2]);
        BigDecimal taxCollected = toScaledAmount((Number) row[3]);
        BigDecimal grossTotal = toScaledAmount((Number) row[4]);
        BigDecimal effectiveTaxRate = computeEffectiveTaxRate(taxCollected, taxableSubtotal);

        return new RegionalTaxSummaryResponse(
                regionCode,
                orderCount,
                taxableSubtotal,
                taxCollected,
                grossTotal,
                effectiveTaxRate);
    }

    BigDecimal computeEffectiveTaxRate(BigDecimal taxCollected, BigDecimal taxableSubtotal) {
        if (taxableSubtotal == null || taxableSubtotal.compareTo(BigDecimal.ZERO) <= 0) {
            return BigDecimal.ZERO.setScale(4, RoundingMode.HALF_UP);
        }
        return taxCollected.divide(taxableSubtotal, 4, RoundingMode.HALF_UP);
    }

    private BigDecimal toScaledAmount(Number value) {
        if (value == null) {
            return BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        }
        BigDecimal amount = value instanceof BigDecimal
                ? (BigDecimal) value
                : BigDecimal.valueOf(value.doubleValue());
        return amount.setScale(2, RoundingMode.HALF_UP);
    }
}
