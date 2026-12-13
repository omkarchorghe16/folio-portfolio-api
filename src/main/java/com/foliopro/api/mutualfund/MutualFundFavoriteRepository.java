package com.foliopro.api.mutualfund;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface MutualFundFavoriteRepository extends JpaRepository<MutualFundFavoriteEntity, Long> {
    List<MutualFundFavoriteEntity> findByUserIdOrderByItemKeyAsc(Long userId);

    boolean existsByUserIdAndItemKindAndItemKey(Long userId, String itemKind, String itemKey);

    void deleteByUserIdAndItemKindAndItemKey(Long userId, String itemKind, String itemKey);
}
