package com.foliopro.api.dto;

import com.foliopro.api.model.WatchlistMarket;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.util.List;

public final class ApiDtos {
    private ApiDtos() {}
    public record HoldingRequest(@NotBlank @Size(max=20) String symbol, @NotBlank @Size(max=160) String instrument,
      @NotNull @DecimalMin(value="0.00000001") BigDecimal quantity, @NotNull @DecimalMin("0") BigDecimal averageCost,
      @DecimalMin("0") BigDecimal marketValue, @NotBlank @Pattern(regexp="USD|INR") String currency) {}
    public record PortfolioRequest(@NotBlank @Size(max=100) String name, @NotBlank @Size(max=40) String country,
      @NotBlank @Pattern(regexp="USD|INR") String currency, @Size(max=160) String assetType,
      @Valid List<HoldingRequest> holdings) {}
    public record HoldingResponse(String symbol, String instrument, BigDecimal quantity, BigDecimal averageCost, BigDecimal marketValue, String currency) {}
    public record PortfolioResponse(Long id, String name, String country, String currency, String assetType, List<HoldingResponse> holdings, boolean sampleData) {}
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
    public record PageResponse<T>(List<T> content, int page, int size, long totalElements, int totalPages) {}
}
