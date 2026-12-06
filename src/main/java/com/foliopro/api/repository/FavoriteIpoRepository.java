package com.foliopro.api.repository;

import com.foliopro.api.model.FavoriteIpoEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface FavoriteIpoRepository extends JpaRepository<FavoriteIpoEntity, Long> {
    List<FavoriteIpoEntity> findByUserIdAndMarketOrderByIpoIdAsc(Long userId, String market);

    boolean existsByUserIdAndMarketAndIpoId(Long userId, String market, String ipoId);

    void deleteByUserIdAndMarketAndIpoId(Long userId, String market, String ipoId);
}
