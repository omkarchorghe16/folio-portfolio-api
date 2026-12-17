package com.foliopro.api.portfolio;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface PortfolioManualValueRepository extends JpaRepository<PortfolioManualValueEntity, Long> {
    List<PortfolioManualValueEntity> findByUserIdAndCountryOrderByAssetTypeAsc(Long userId, String country);

    boolean existsByUserIdAndCountryAndAssetType(Long userId, String country, String assetType);

    void deleteByUserIdAndCountryAndAssetType(Long userId, String country, String assetType);
}
