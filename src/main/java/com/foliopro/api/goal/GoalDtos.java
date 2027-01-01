package com.foliopro.api.goal;

import com.foliopro.api.watchlist.WatchlistMarket;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public final class GoalDtos {
    private GoalDtos() {}

    /** reference: the symbol of a stock or ETF, or the scheme code of a mutual fund (India only). */
    public record GoalLink(@NotNull GoalLinkKind kind, @NotBlank @Size(max = 40) String reference) {}

    /** Replaces all values and links of the goal. The country of a saved goal cannot change. */
    public record GoalRequest(
            @NotNull @Pattern(regexp = WatchlistMarket.ACCEPTED_VALUES_PATTERN) String country,
            @NotBlank @Size(max = 80) String name,
            @NotNull @DecimalMin("1") @Digits(integer = 15, fraction = 2) BigDecimal targetAmount,
            @NotNull LocalDate targetDate,
            @NotNull @Size(max = 500) List<@NotNull @Valid GoalLink> links) {}

    public record GoalResponse(Long id, String country, String name, BigDecimal targetAmount, LocalDate targetDate,
                               List<GoalLink> links) {}
}
