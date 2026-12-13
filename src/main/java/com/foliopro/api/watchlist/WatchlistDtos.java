package com.foliopro.api.watchlist;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.util.List;

public final class WatchlistDtos {
    private WatchlistDtos() {}
    public record WatchlistRequest(@NotBlank @Size(max=40) String name, @NotBlank @Pattern(regexp=WatchlistMarket.ACCEPTED_VALUES_PATTERN) String market,
      @Positive Long userId) {}
    /** Symbols may contain . - & (NSE: M&M, BAJAJ-AUTO) and $ (US preferred shares: ABR$D). */
    public record WatchlistItemRequest(@NotBlank @Pattern(regexp=WatchlistItemRequest.SYMBOL_PATTERN) String symbol,
      @Size(max=160) String name, Boolean isFavorite) {
        public static final String SYMBOL_PATTERN = "[A-Za-z0-9.&$-]{1,15}";
    }
    public record BulkItemsRequest(@NotEmpty @Size(max=100) @Valid List<WatchlistItemRequest> items) {}
    public record WatchlistItemResponse(Long id, String symbol, String name, boolean isFavorite) {}
    public record WatchlistResponse(Long id, String name, String market, String currency, Long userId,
      boolean isFavorite, List<WatchlistItemResponse> items) {}
    public record WatchlistFavoriteRequest(@NotNull Boolean isFavorite) {}
    /** watchlistIds from the top of the dropdown down: every watchlist of the user in the market, once each. */
    public record WatchlistOrderRequest(@NotNull @Size(max=1000) List<@NotNull @Positive Long> watchlistIds) {}
    /**
     * itemsCreated counts newly added stocks. itemsSkipped counts repeats: a symbol listed twice in the file or
     * already in that watchlist. itemsInvalid counts cells that are not a valid symbol.
     */
    public record WatchlistImportResponse(int watchlistsCreated, int watchlistsUpdated, int itemsCreated,
      int itemsSkipped, int itemsInvalid, List<String> watchlistNames) {}
}
