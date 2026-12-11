package com.foliopro.api.repository;

import com.foliopro.api.model.CryptoCoinEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface CryptoCoinRepository extends JpaRepository<CryptoCoinEntity, Long> {
    List<CryptoCoinEntity> findByUserIdOrderBySymbolAsc(Long userId);

    Optional<CryptoCoinEntity> findByIdAndUserId(Long id, Long userId);

    Optional<CryptoCoinEntity> findByUserIdAndSymbol(Long userId, String symbol);
}
