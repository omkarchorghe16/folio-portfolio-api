package com.foliopro.api.sector;

import jakarta.validation.constraints.NotNull;

import java.util.List;

public final class FavoriteSectorDtos {
    private FavoriteSectorDtos() {
    }

    public record FavoriteSectorRequest(@NotNull Boolean isFavorite) {
    }

    /** market is US or India; sectorIds are in ascending order. */
    public record FavoriteSectorsResponse(Long userId, String market, List<Integer> sectorIds) {
    }
}
