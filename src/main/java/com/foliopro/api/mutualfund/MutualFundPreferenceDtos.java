package com.foliopro.api.mutualfund;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.util.List;
import java.util.Map;

public final class MutualFundPreferenceDtos {
    /** A scheme code, as folio-market-feed-svc gives it. */
    public static final String SCHEME_CODE_PATTERN = "[0-9A-Za-z]{1,20}";
    /** A category key such as equity-flexi-cap, as folio-market-feed-svc gives it. */
    public static final String CATEGORY_KEY_PATTERN = "[a-z0-9-]{1,120}";

    private MutualFundPreferenceDtos() {
    }

    public record FavoriteRequest(@NotNull Boolean isFavorite) {
    }

    /**
     * Everything the page needs at once.
     *
     * @param favoriteFunds      scheme codes, ascending
     * @param favoriteCategories category keys, ascending
     * @param categoryOrder      category keys from the top down; empty when no order is saved
     * @param fundOrders         per category key, scheme codes from the top down; only categories with a saved order
     */
    public record MutualFundPreferencesResponse(Long userId, List<String> favoriteFunds,
            List<String> favoriteCategories, List<String> categoryOrder, Map<String, List<String>> fundOrders) {
    }

    /** Category keys from the top down; an empty list removes the saved order. */
    public record CategoryOrderRequest(
            @NotNull @Size(max = 200) List<@NotNull @Pattern(regexp = CATEGORY_KEY_PATTERN) String> categoryKeys) {
    }

    /** Scheme codes from the top down; an empty list removes the saved order. */
    public record FundOrderRequest(
            @NotNull @Size(max = 2000) List<@NotNull @Pattern(regexp = SCHEME_CODE_PATTERN) String> schemeCodes) {
    }
}
