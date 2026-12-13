package com.codev.commerce.customer;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface LoyaltyLedgerRepository extends JpaRepository<LoyaltyLedger, Long> {

    List<LoyaltyLedger> findByCustomerIdOrderByCreatedAtDesc(Long customerId);
}
