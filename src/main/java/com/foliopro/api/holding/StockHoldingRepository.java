package com.foliopro.api.holding;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.repository.NoRepositoryBean;

import java.util.List;
import java.util.Optional;

/** Queries shared by the USA and India holding tables; each table has its own repository. */
@NoRepositoryBean
public interface StockHoldingRepository<T extends StockHoldingEntity> extends JpaRepository<T, Long> {
    List<T> findByUserIdOrderBySymbolAsc(Long userId);

    Optional<T> findByIdAndUserId(Long id, Long userId);

    /** Locked until the end of the transaction, so that two sales at the same time cannot use the same shares. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<T> findForChangeByIdAndUserId(Long id, Long userId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<T> findForChangeByUserIdAndSymbol(Long userId, String symbol);

    boolean existsByUserIdAndSymbol(Long userId, String symbol);
}
