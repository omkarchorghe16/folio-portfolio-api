package com.foliopro.api.sector;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.util.List;

public final class SectorOrderDtos {
    private SectorOrderDtos() {
    }

    /** sectorIds from the top of the list down; an empty list removes the saved order. */
    public record SectorOrderRequest(@NotNull @Size(max = 1000) List<@NotNull @Positive Integer> sectorIds) {
    }

    /** market is US or India; sectorIds are from the top of the list down, empty when no order is saved. */
    public record SectorOrderResponse(Long userId, String market, List<Integer> sectorIds) {
    }
}
