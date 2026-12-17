package com.foliopro.api.portfolio;

import jakarta.validation.constraints.NotNull;

import java.util.List;

public final class PortfolioValueSourceDtos {
    private PortfolioValueSourceDtos() {}

    /** Asset types that show the typed amount; every other one with holdings shows the holdings' value. */
    public record PortfolioValueSourcesResponse(Long userId, String country, List<String> manualAssetTypes) {}

    public record PortfolioValueSourceRequest(@NotNull Boolean manual) {}
}
