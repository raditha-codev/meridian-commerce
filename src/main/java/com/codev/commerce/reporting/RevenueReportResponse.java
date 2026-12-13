package com.codev.commerce.reporting;

import java.math.BigDecimal;
import java.util.Map;

public class RevenueReportResponse {

    private long totalOrders;
    private long paidOrders;
    private long fulfilledOrders;
    private long refundedOrders;
    private BigDecimal grossRevenue;
    private BigDecimal totalDiscounts;
    private Map<String, Long> ordersByStatus;

    public RevenueReportResponse(long totalOrders, long paidOrders, long fulfilledOrders, long refundedOrders,
                                 BigDecimal grossRevenue, BigDecimal totalDiscounts, Map<String, Long> ordersByStatus) {
        this.totalOrders = totalOrders;
        this.paidOrders = paidOrders;
        this.fulfilledOrders = fulfilledOrders;
        this.refundedOrders = refundedOrders;
        this.grossRevenue = grossRevenue;
        this.totalDiscounts = totalDiscounts;
        this.ordersByStatus = ordersByStatus;
    }

    public long getTotalOrders() {
        return totalOrders;
    }

    public long getPaidOrders() {
        return paidOrders;
    }

    public long getFulfilledOrders() {
        return fulfilledOrders;
    }

    public long getRefundedOrders() {
        return refundedOrders;
    }

    public BigDecimal getGrossRevenue() {
        return grossRevenue;
    }

    public BigDecimal getTotalDiscounts() {
        return totalDiscounts;
    }

    public Map<String, Long> getOrdersByStatus() {
        return ordersByStatus;
    }
}
