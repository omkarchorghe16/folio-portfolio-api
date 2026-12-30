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

    /**
     * One investment in a fund. Amounts are in rupees. Either amount is given, or it is a SIP with purchaseDate (its first
     * instalment) and sipAmount (per month), whose totals the clients work out. For a SIP amount and units are the totals up
     * to totalsDate. A SIP without sipEndDate is still running.
     */
    public record MutualFundPurchaseRequest(
            @NotBlank @Pattern(regexp = MutualFundPreferenceDtos.SCHEME_CODE_PATTERN) String schemeCode,
            @NotBlank @Size(max = 255) String fundName,
            @NotNull MutualFundPlanType planType,
            MutualFundInvestmentType investmentType,
            LocalDate purchaseDate,
            @DecimalMin("0.01") @Digits(integer = 12, fraction = 2) BigDecimal amount,
            @DecimalMin("0.0001") @Digits(integer = 12, fraction = 4) BigDecimal units,
            @DecimalMin("0.01") @Digits(integer = 12, fraction = 2) BigDecimal sipAmount,
            LocalDate sipEndDate,
            LocalDate totalsDate) {
        MutualFundPurchaseChangeRequest values() {
            return new MutualFundPurchaseChangeRequest(planType, investmentType, purchaseDate, amount, units, sipAmount,
                    sipEndDate, totalsDate);
        }
    }

    /** Replaces all of these values; one that is left out is cleared. The fund itself cannot change. */
    public record MutualFundPurchaseChangeRequest(
            @NotNull MutualFundPlanType planType,
            MutualFundInvestmentType investmentType,
            LocalDate purchaseDate,
            @DecimalMin("0.01") @Digits(integer = 12, fraction = 2) BigDecimal amount,
            @DecimalMin("0.0001") @Digits(integer = 12, fraction = 4) BigDecimal units,
            @DecimalMin("0.01") @Digits(integer = 12, fraction = 2) BigDecimal sipAmount,
            LocalDate sipEndDate,
            LocalDate totalsDate) {
    }

    public record MutualFundPurchaseResponse(Long id, Long userId, String schemeCode, String fundName,
            MutualFundPlanType planType, MutualFundInvestmentType investmentType, LocalDate purchaseDate,
            BigDecimal amount, BigDecimal units, BigDecimal sipAmount, LocalDate sipEndDate, LocalDate totalsDate) {
    }
}
