package com.foliopro.api.mutualfund;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDate;

public final class MutualFundPurchaseDtos {
    private MutualFundPurchaseDtos() {
    }

    /** amount is in rupees; units (null when not known) are what the fund house allotted for it. */
    public record MutualFundPurchaseRequest(
            @NotBlank @Pattern(regexp = MutualFundPreferenceDtos.SCHEME_CODE_PATTERN) String schemeCode,
            @NotBlank @Size(max = 255) String fundName,
            @NotNull MutualFundPlanType planType,
            @NotNull LocalDate purchaseDate,
            @NotNull @DecimalMin("0.01") @Digits(integer = 12, fraction = 2) BigDecimal amount,
            @DecimalMin("0.0001") @Digits(integer = 12, fraction = 4) BigDecimal units) {
    }

    /** Replaces all of these values; without units the purchase has none. The fund itself cannot change. */
    public record MutualFundPurchaseChangeRequest(
            @NotNull MutualFundPlanType planType,
            @NotNull LocalDate purchaseDate,
            @NotNull @DecimalMin("0.01") @Digits(integer = 12, fraction = 2) BigDecimal amount,
            @DecimalMin("0.0001") @Digits(integer = 12, fraction = 4) BigDecimal units) {
    }

    public record MutualFundPurchaseResponse(Long id, Long userId, String schemeCode, String fundName,
            MutualFundPlanType planType, LocalDate purchaseDate, BigDecimal amount, BigDecimal units) {
    }
}
