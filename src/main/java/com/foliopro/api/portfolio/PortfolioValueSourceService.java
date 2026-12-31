package com.foliopro.api.portfolio;

import com.foliopro.api.portfolio.PortfolioValueSourceDtos.PortfolioValueSourcesResponse;
import com.foliopro.api.watchlist.WatchlistMarket;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Set;

/** Whether a user's Stocks, ETFs and Mutual funds amounts come from their holdings (the default) or from what they typed. */
@Service
public class PortfolioValueSourceService {
    private static final Set<String> HELD_ASSET_TYPES = Set.of("STOCKS", "ETFS", "MUTUAL_FUNDS");

    private final PortfolioManualValueRepository manualValueRepository;

    public PortfolioValueSourceService(PortfolioManualValueRepository manualValueRepository) {
        this.manualValueRepository = manualValueRepository;
    }

    @Transactional(readOnly = true)
    public PortfolioValueSourcesResponse listManualAssetTypes(Long userId, String market) {
        String country = WatchlistMarket.normalize(market);
        List<String> assetTypes = manualValueRepository.findByUserIdAndCountryOrderByAssetTypeAsc(userId, country)
                .stream()
                .map(PortfolioManualValueEntity::getAssetType)
                .toList();
        return new PortfolioValueSourcesResponse(userId, country, assetTypes);
    }

    /** Repeating a request changes nothing. */
    @Transactional
    public PortfolioValueSourcesResponse setManual(Long userId, String market, String assetType, boolean isManual) {
        String country = WatchlistMarket.normalize(market);
        if (!HELD_ASSET_TYPES.contains(assetType)) {
            throw new IllegalArgumentException("Only STOCKS, ETFS and MUTUAL_FUNDS can be valued from holdings");
        }
        if (!isManual) {
            manualValueRepository.deleteByUserIdAndCountryAndAssetType(userId, country, assetType);
        } else if (!manualValueRepository.existsByUserIdAndCountryAndAssetType(userId, country, assetType)) {
            manualValueRepository.save(new PortfolioManualValueEntity(userId, country, assetType));
        }
        return listManualAssetTypes(userId, market);
    }
}
