package com.foliopro.api.mutualfund;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface MutualFundPurchaseRepository extends JpaRepository<MutualFundPurchaseEntity, Long> {
    List<MutualFundPurchaseEntity> findByUserIdOrderByPurchaseDateDescIdDesc(Long userId);

    Optional<MutualFundPurchaseEntity> findByIdAndUserId(Long id, Long userId);
}
