package com.foliopro.api.mutualfund;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

public interface MutualFundPurchaseRepository extends JpaRepository<MutualFundPurchaseEntity, Long> {
    /** Entries without a date come last. */
    @Query("SELECT p FROM MutualFundPurchaseEntity p WHERE p.userId = :userId ORDER BY p.purchaseDate DESC NULLS LAST, p.id DESC")
    List<MutualFundPurchaseEntity> findNewestFirst(Long userId);

    Optional<MutualFundPurchaseEntity> findByIdAndUserId(Long id, Long userId);
}
