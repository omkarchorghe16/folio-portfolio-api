package com.foliopro.api.service;

import com.foliopro.api.dto.IpoPreferenceDtos.FavoriteIposResponse;
import com.foliopro.api.dto.IpoPreferenceDtos.IpoOrderResponse;
import com.foliopro.api.model.FavoriteIpoEntity;
import com.foliopro.api.model.IpoOrderEntity;
import com.foliopro.api.model.WatchlistMarket;
import com.foliopro.api.repository.FavoriteIpoRepository;
import com.foliopro.api.repository.IpoOrderRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashSet;
import java.util.List;
import java.util.stream.IntStream;

/**
 * Each user's favorite IPOs and own order of the IPO list. The IPOs belong to folio-market-feed-svc (and its data
 * providers), so an id is stored as given.
 */
@Service
public class IpoPreferenceService {
    private final FavoriteIpoRepository favoriteIpoRepository;
    private final IpoOrderRepository ipoOrderRepository;

    public IpoPreferenceService(FavoriteIpoRepository favoriteIpoRepository, IpoOrderRepository ipoOrderRepository) {
        this.favoriteIpoRepository = favoriteIpoRepository;
        this.ipoOrderRepository = ipoOrderRepository;
    }

    @Transactional(readOnly = true)
    public FavoriteIposResponse listFavoriteIpos(Long userId, String market) {
        String normalized = WatchlistMarket.normalize(market);
        return new FavoriteIposResponse(userId, normalized,
                favoriteIpoRepository.findByUserIdAndMarketOrderByIpoIdAsc(userId, normalized).stream()
                        .map(FavoriteIpoEntity::getIpoId).toList());
    }

    /** Repeating a request changes nothing. */
    @Transactional
    public void setIpoFavorite(Long userId, String market, String ipoId, boolean isFavorite) {
        String normalized = WatchlistMarket.normalize(market);
        if (!isFavorite) {
            favoriteIpoRepository.deleteByUserIdAndMarketAndIpoId(userId, normalized, ipoId);
        } else if (!favoriteIpoRepository.existsByUserIdAndMarketAndIpoId(userId, normalized, ipoId)) {
            favoriteIpoRepository.save(new FavoriteIpoEntity(userId, normalized, ipoId));
        }
    }

    @Transactional(readOnly = true)
    public IpoOrderResponse getIpoOrder(Long userId, String market) {
        String normalized = WatchlistMarket.normalize(market);
        return new IpoOrderResponse(userId, normalized,
                ipoOrderRepository.findByUserIdAndMarketOrderBySortOrderAsc(userId, normalized).stream()
                        .map(IpoOrderEntity::getIpoId).toList());
    }

    /** Replaces the user's whole order for the market. */
    @Transactional
    public IpoOrderResponse replaceIpoOrder(Long userId, String market, List<String> ipoIds) {
        String normalized = WatchlistMarket.normalize(market);
        if (new HashSet<>(ipoIds).size() != ipoIds.size()) {
            throw new IllegalArgumentException("ipoIds must not repeat an IPO");
        }
        ipoOrderRepository.deleteAllByUserIdAndMarket(userId, normalized);
        ipoOrderRepository.saveAll(IntStream.range(0, ipoIds.size())
                .mapToObj(index -> new IpoOrderEntity(userId, normalized, ipoIds.get(index), index + 1))
                .toList());
        return new IpoOrderResponse(userId, normalized, List.copyOf(ipoIds));
    }
}
