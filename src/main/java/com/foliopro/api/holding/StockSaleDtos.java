package com.foliopro.api.holding;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.math.BigDecimal;
import java.time.LocalDate;

public final class StockSaleDtos {
    private StockSaleDtos() {}

    /** Shares of one holding that were sold. amount is what was received for all of them, in the market's currency. */
    public record StockSaleRequest(
            @NotNull @Positive Long holdingId,
            @NotNull LocalDate saleDate,
            LocalDate boughtDate,
            @NotNull @DecimalMin("0.00000001") @Digits(integer = 12, fraction = 8) BigDecimal quantity,
            @NotNull @DecimalMin("0.01") @Digits(integer = 12, fraction = 2) BigDecimal amount) {
        StockSaleChangeRequest values() {
            return new StockSaleChangeRequest(saleDate, boughtDate, quantity, amount);
        }
    }

    /** Replaces all of these values; what was sold cannot change. */
    public record StockSaleChangeRequest(
            @NotNull LocalDate saleDate,
            LocalDate boughtDate,
            @NotNull @DecimalMin("0.00000001") @Digits(integer = 12, fraction = 8) BigDecimal quantity,
            @NotNull @DecimalMin("0.01") @Digits(integer = 12, fraction = 2) BigDecimal amount) {}

    /** averageCost is what one of the sold shares had cost; boughtDate is null when the user did not give it. */
    public record StockSaleResponse(Long id, Long userId, String country, String symbol, String name,
            StockHoldingAssetType assetType, String sector, LocalDate saleDate, LocalDate boughtDate,
            BigDecimal quantity, BigDecimal averageCost, BigDecimal amount) {}
}
