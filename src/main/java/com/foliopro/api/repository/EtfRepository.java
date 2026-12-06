package com.foliopro.api.repository;

import com.foliopro.api.model.EtfEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface EtfRepository extends JpaRepository<EtfEntity, Long> {
    List<EtfEntity> findByMarketOrderBySymbolAsc(String market);

    Optional<EtfEntity> findByMarketAndSymbol(String market, String symbol);
}
