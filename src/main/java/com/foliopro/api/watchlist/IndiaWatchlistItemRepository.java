package com.foliopro.api.watchlist;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface IndiaWatchlistItemRepository extends JpaRepository<IndiaWatchlistItemEntity, Long> {
    List<IndiaWatchlistItemEntity> findByWatchlistIdInOrderByIdAsc(Collection<Long> watchlistIds);

    Optional<IndiaWatchlistItemEntity> findByWatchlistIdAndSymbol(Long watchlistId, String symbol);

    List<IndiaWatchlistItemEntity> findByWatchlistId(Long watchlistId);

    /** The symbol in every watchlist of one user. */
    List<IndiaWatchlistItemEntity> findByWatchlistUserIdAndSymbol(Long userId, String symbol);

    /** The user's starred stocks and ETFs, once per watchlist that holds them. */
    List<IndiaWatchlistItemEntity> findByWatchlistUserIdAndFavoriteTrue(Long userId);

    void deleteByWatchlistId(Long watchlistId);
}
