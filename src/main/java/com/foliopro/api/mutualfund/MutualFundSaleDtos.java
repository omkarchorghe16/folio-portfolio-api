package com.foliopro.api.mutualfund;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDate;

public final class MutualFundSaleDtos {
    private MutualFundSaleDtos() {
    }

    /** Units of one plan of a fund that were sold. amount is what was received, in rupees. */
    public record MutualFundSaleRequest(
            @NotBlank @Pattern(regexp = MutualFundPreferenceDtos.SCHEME_CODE_PATTERN) String schemeCode,
            @NotBlank @Size(max = 255) String fundName,
            @NotNull MutualFundPlanType planType,
            @NotNull LocalDate saleDate,
            @NotNull @DecimalMin("0.0001") @Digits(integer = 12, fraction = 4) BigDecimal units,
            @NotNull @DecimalMin("0.01") @Digits(integer = 12, fraction = 2) BigDecimal amount) {
        MutualFundSaleChangeRequest values() {
            return new MutualFundSaleChangeRequest(saleDate, units, amount);
        }
    }

    /** The fund and its plan cannot change. */
    public record MutualFundSaleChangeRequest(
            @NotNull LocalDate saleDate,
            @NotNull @DecimalMin("0.0001") @Digits(integer = 12, fraction = 4) BigDecimal units,
            @NotNull @DecimalMin("0.01") @Digits(integer = 12, fraction = 2) BigDecimal amount) {
    }

    public record MutualFundSaleResponse(Long id, Long userId, String schemeCode, String fundName,
            MutualFundPlanType planType, LocalDate saleDate, BigDecimal units, BigDecimal amount) {
    }
}
