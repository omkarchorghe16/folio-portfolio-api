package com.foliopro.api.holding;

import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.util.List;

public final class StockHoldingDtos {
    private StockHoldingDtos() {}

    /** averageCost is per share; quantity (null when not known) and sector are optional. The symbol's format depends on the market and is checked by the service. */
    public record StockHoldingRequest(
            @NotBlank @Size(max = 24) String symbol,
            @NotBlank @Size(max = 160) String name,
            @NotNull StockHoldingAssetType assetType,
            @DecimalMin("0.00000001") @Digits(integer = 12, fraction = 8) BigDecimal quantity,
            @NotNull @DecimalMin("0") @Digits(integer = 12, fraction = 6) BigDecimal averageCost,
            @Size(max = 100) String sector) {}

    /** Replaces all of these values; without a quantity or sector the holding has none. */
    public record StockHoldingPositionRequest(
            @DecimalMin("0.00000001") @Digits(integer = 12, fraction = 8) BigDecimal quantity,
            @NotNull @DecimalMin("0") @Digits(integer = 12, fraction = 6) BigDecimal averageCost,
            @Size(max = 100) String sector) {}

    /**
     * A whole list that becomes the user's holdings in one market. replaceExisting must be true when there are holdings
     * already, because these are then deleted.
     */
    public record StockHoldingsReplaceRequest(
            @NotEmpty @Size(max = 1000) List<@NotNull @Valid StockHoldingRequest> holdings,
            boolean replaceExisting) {}

    /** Shares bought on top of a holding; price is what one of them cost, in the market's currency. */
    public record StockPurchaseRequest(
            @NotNull @DecimalMin("0.00000001") @Digits(integer = 12, fraction = 8) BigDecimal quantity,
            @NotNull @DecimalMin("0") @Digits(integer = 12, fraction = 6) BigDecimal price) {}

    /** exchange is present for India only. */
    public record StockHoldingResponse(Long id, Long userId, String country, String currency, String symbol,
            String exchange, String name, StockHoldingAssetType assetType, BigDecimal quantity,
            BigDecimal averageCost, String sector) {}
}
