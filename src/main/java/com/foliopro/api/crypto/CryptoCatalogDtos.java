package com.foliopro.api.crypto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.util.List;

/** Requests and responses of the Crypto page (US only; everything belongs to the user in the userId parameter). */
public final class CryptoCatalogDtos {
    /** Letters and digits, such as BTC or 1INCH. */
    public static final String SYMBOL_PATTERN = "[A-Za-z0-9]{1,30}";

    private CryptoCatalogDtos() {
    }

    public record CategoryRequest(@NotBlank @Size(max = 100) String name, @Size(max = 500) String description) {
    }

    /** The coin is created when the user has none with this symbol yet; categoryIds are the groups to put it in. */
    public record CoinRequest(@NotBlank @Pattern(regexp = SYMBOL_PATTERN) String symbol,
                              @Size(max = 200) String name,
                              @Size(max = 1000) String notes,
                              @NotEmpty @Size(max = 50) List<@NotNull Long> categoryIds) {
    }

    public record MembershipRequest(@NotNull Long coinId) {
    }

    /** categoryIds are from the top of the list down and must be every group of the user. */
    public record CategoryOrderRequest(@NotNull @Size(max = 500) List<@NotNull Long> categoryIds) {
    }

    public record CoinOrderRequest(@NotNull @Size(max = 2000) List<@NotNull Long> coinIds) {
    }

    public record FavoriteRequest(@NotNull Boolean isFavorite) {
    }

    /** coinIds are in the group's order. */
    public record CategoryResponse(Long id, String name, String description, int sortOrder, List<Long> coinIds,
                                   boolean favorite) {
    }

    public record CoinResponse(Long id, String symbol, String name, String notes, boolean favorite) {
    }

    public record CatalogResponse(List<CategoryResponse> categories, List<CoinResponse> coins) {
    }
}
