package com.codev.commerce.pricing;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface TaxRateRepository extends JpaRepository<TaxRate, Long> {

    Optional<TaxRate> findByRegionCodeAndActiveTrue(String regionCode);
}
