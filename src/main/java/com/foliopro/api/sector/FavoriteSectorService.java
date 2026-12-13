package com.foliopro.api.sector;

import com.foliopro.api.watchlist.WatchlistMarket;
import com.foliopro.api.sector.FavoriteSectorDtos.FavoriteSectorsResponse;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Each user's favorite research sectors. The sectors themselves belong to folio-market-feed-svc, so an ID is stored
 * as given.
 */
@Service
public class FavoriteSectorService {
    private final UsaFavoriteSectorRepository usaFavoriteSectorRepository;
    private final IndiaFavoriteSectorRepository indiaFavoriteSectorRepository;

    public FavoriteSectorService(UsaFavoriteSectorRepository usaFavoriteSectorRepository,
                                 IndiaFavoriteSectorRepository indiaFavoriteSectorRepository) {
        this.usaFavoriteSectorRepository = usaFavoriteSectorRepository;
        this.indiaFavoriteSectorRepository = indiaFavoriteSectorRepository;
    }

    @Transactional(readOnly = true)
    public FavoriteSectorsResponse listFavoriteSectors(Long userId, String market) {
        String normalized = WatchlistMarket.normalize(market);
        List<? extends FavoriteSectorEntity> favorites = WatchlistMarket.US.equals(normalized)
                ? usaFavoriteSectorRepository.findByUserIdOrderBySectorIdAsc(userId)
                : indiaFavoriteSectorRepository.findByUserIdOrderBySectorIdAsc(userId);
        return new FavoriteSectorsResponse(userId, normalized,
                favorites.stream().map(FavoriteSectorEntity::getSectorId).toList());
    }

    /** Repeating a request changes nothing. */
    @Transactional
    public void setSectorFavorite(Long userId, String market, Integer sectorId, boolean isFavorite) {
        if (WatchlistMarket.isUs(market)) {
            if (!isFavorite) {
                usaFavoriteSectorRepository.deleteByUserIdAndSectorId(userId, sectorId);
            } else if (!usaFavoriteSectorRepository.existsByUserIdAndSectorId(userId, sectorId)) {
                usaFavoriteSectorRepository.save(new UsaFavoriteSectorEntity(userId, sectorId));
            }
        } else if (!isFavorite) {
            indiaFavoriteSectorRepository.deleteByUserIdAndSectorId(userId, sectorId);
        } else if (!indiaFavoriteSectorRepository.existsByUserIdAndSectorId(userId, sectorId)) {
            indiaFavoriteSectorRepository.save(new IndiaFavoriteSectorEntity(userId, sectorId));
        }
    }
}
