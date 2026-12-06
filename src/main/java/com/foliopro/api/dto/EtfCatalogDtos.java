package com.foliopro.api.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.util.List;

/** Requests and responses of the ETF page (market: US, USA or India). */
public final class EtfCatalogDtos {
    /** Same characters as stock symbols: letters, digits, '.', '-', '&' and '$'. */
    public static final String SYMBOL_PATTERN = "[A-Za-z0-9.&$-]{1,30}";
    public static final String KIND_PATTERN = "(?i)TYPE|SECTOR";

    private EtfCatalogDtos() {
    }

    public record CategoryRequest(@NotNull @Pattern(regexp = KIND_PATTERN) String kind,
                                  @NotBlank @Size(max = 100) String name,
                                  @Size(max = 500) String description) {
    }

    /** The ETF is created when the market has no ETF with this symbol yet; categoryIds are the groups to put it in. */
    public record EtfRequest(@NotBlank @Pattern(regexp = SYMBOL_PATTERN) String symbol,
                             @Size(max = 200) String name,
                             @Size(max = 1000) String notes,
                             @NotNull @Size(max = 50) List<@NotNull Long> categoryIds) {
    }

    public record MembershipRequest(@NotNull Long etfId) {
    }

    /** kind is TYPE or SECTOR; categoryIds are from the top of that kind's list down. */
    public record CategoryOrderRequest(@NotNull @Pattern(regexp = KIND_PATTERN) String kind,
                                       @NotNull @Size(max = 500) List<@NotNull Long> categoryIds) {
    }

    public record EtfOrderRequest(@NotNull @Size(max = 2000) List<@NotNull Long> etfIds) {
    }

    public record FavoriteEtfRequest(@NotNull Boolean isFavorite) {
    }

    /** etfIds are in the group's order; favorite is the requesting user's. */
    public record CategoryResponse(Long id, String kind, String name, String description, int sortOrder,
                                   List<Long> etfIds, boolean favorite) {
    }

    public record EtfResponse(Long id, String symbol, String name, String notes, boolean favorite) {
    }

    /** Types come before sectors, each in its own order. */
    public record CatalogResponse(String market, List<CategoryResponse> categories, List<EtfResponse> etfs) {
    }

    /** What an import did: only ever adds. */
    public record EtfImportResponse(String market, int categoriesAdded, int etfsAdded, int membershipsAdded,
                                    int rowsSkipped) {
    }
}
