package com.codev.commerce.pricing;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface DiscountCampaignRepository extends JpaRepository<DiscountCampaign, Long> {

    List<DiscountCampaign> findByActiveTrue();

    Optional<DiscountCampaign> findByCode(String code);
}
