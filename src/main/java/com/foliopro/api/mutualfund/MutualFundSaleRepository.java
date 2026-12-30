package com.foliopro.api.mutualfund;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface MutualFundSaleRepository extends JpaRepository<MutualFundSaleEntity, Long> {
    List<MutualFundSaleEntity> findByUserIdOrderBySaleDateDescIdDesc(Long userId);

    Optional<MutualFundSaleEntity> findByIdAndUserId(Long id, Long userId);
}
