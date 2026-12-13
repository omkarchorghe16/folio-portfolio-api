package com.foliopro.api.sector;

import com.foliopro.api.watchlist.WatchlistMarket;
import com.foliopro.api.sector.SectorOrderDtos.SectorOrderResponse;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashSet;
import java.util.List;
import java.util.stream.IntStream;

/**
 * Each user's own order of the research sector list. The sectors themselves belong to folio-market-feed-svc, so an ID is
 * stored as given.
 */
@Service
public class SectorOrderService {
    private final UsaSectorOrderRepository usaSectorOrderRepository;
    private final IndiaSectorOrderRepository indiaSectorOrderRepository;

    public SectorOrderService(UsaSectorOrderRepository usaSectorOrderRepository,
                              IndiaSectorOrderRepository indiaSectorOrderRepository) {
        this.usaSectorOrderRepository = usaSectorOrderRepository;
        this.indiaSectorOrderRepository = indiaSectorOrderRepository;
    }

    @Transactional(readOnly = true)
    public SectorOrderResponse getSectorOrder(Long userId, String market) {
        String normalized = WatchlistMarket.normalize(market);
        List<? extends SectorOrderEntity> entries = WatchlistMarket.US.equals(normalized)
                ? usaSectorOrderRepository.findByUserIdOrderBySortOrderAsc(userId)
                : indiaSectorOrderRepository.findByUserIdOrderBySortOrderAsc(userId);
        return new SectorOrderResponse(userId, normalized,
                entries.stream().map(SectorOrderEntity::getSectorId).toList());
    }

    /** Replaces the user's whole order for the market. */
    @Transactional
    public SectorOrderResponse replaceSectorOrder(Long userId, String market, List<Integer> sectorIds) {
        String normalized = WatchlistMarket.normalize(market);
        if (new HashSet<>(sectorIds).size() != sectorIds.size()) {
            throw new IllegalArgumentException("sectorIds must not repeat a sector");
        }
        if (WatchlistMarket.US.equals(normalized)) {
            usaSectorOrderRepository.deleteAllByUserId(userId);
            usaSectorOrderRepository.saveAll(IntStream.range(0, sectorIds.size())
                    .mapToObj(index -> new UsaSectorOrderEntity(userId, sectorIds.get(index), index + 1))
                    .toList());
        } else {
            indiaSectorOrderRepository.deleteAllByUserId(userId);
            indiaSectorOrderRepository.saveAll(IntStream.range(0, sectorIds.size())
                    .mapToObj(index -> new IndiaSectorOrderEntity(userId, sectorIds.get(index), index + 1))
                    .toList());
        }
        return new SectorOrderResponse(userId, normalized, List.copyOf(sectorIds));
    }
}
