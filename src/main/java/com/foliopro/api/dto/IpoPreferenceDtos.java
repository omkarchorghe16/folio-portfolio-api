package com.foliopro.api.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.util.List;

public final class IpoPreferenceDtos {
    /** The ids of IPOs: what the IPO list of folio-market-feed-svc gives them. */
    public static final String IPO_ID_PATTERN = "[A-Za-z0-9._-]{1,150}";

    private IpoPreferenceDtos() {
    }

    public record FavoriteIpoRequest(@NotNull Boolean isFavorite) {
    }

    /** market is US or India; ipoIds are in ascending order. */
    public record FavoriteIposResponse(Long userId, String market, List<String> ipoIds) {
    }

    /** ipoIds from the top of the list down; an empty list removes the saved order. */
    public record IpoOrderRequest(
            @NotNull @Size(max = 1000) List<@NotNull @Pattern(regexp = IPO_ID_PATTERN) String> ipoIds) {
    }

    /** market is US or India; ipoIds are from the top of the list down, empty when no order is saved. */
    public record IpoOrderResponse(Long userId, String market, List<String> ipoIds) {
    }
}
