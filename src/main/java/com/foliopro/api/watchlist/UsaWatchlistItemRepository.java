package com.foliopro.api.watchlist;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface UsaWatchlistItemRepository extends JpaRepository<UsaWatchlistItemEntity, Long> {
    List<UsaWatchlistItemEntity> findByWatchlistIdInOrderByIdAsc(Collection<Long> watchlistIds);

    Optional<UsaWatchlistItemEntity> findByWatchlistIdAndSymbol(Long watchlistId, String symbol);

    List<UsaWatchlistItemEntity> findByWatchlistId(Long watchlistId);

    /** The symbol in every watchlist of one user. */
    List<UsaWatchlistItemEntity> findByWatchlistUserIdAndSymbol(Long userId, String symbol);

    /** The user's starred stocks and ETFs, once per watchlist that holds them. */
    List<UsaWatchlistItemEntity> findByWatchlistUserIdAndFavoriteTrue(Long userId);

    void deleteByWatchlistId(Long watchlistId);
}
