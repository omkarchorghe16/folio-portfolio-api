package com.foliopro.api.holding;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;

import java.util.List;
import java.util.Optional;

public interface StockSaleRepository extends JpaRepository<StockSaleEntity, Long> {
    List<StockSaleEntity> findByUserIdAndCountryOrderBySaleDateDescIdDesc(Long userId, String country);

    /** Locked, so that removing a sale twice at the same time puts its shares back once. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<StockSaleEntity> findByIdAndUserIdAndCountry(Long id, Long userId, String country);
}
