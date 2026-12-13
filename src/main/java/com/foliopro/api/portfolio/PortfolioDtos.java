package com.foliopro.api.portfolio;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.util.List;
import java.math.BigDecimal;

public final class PortfolioDtos {
    private PortfolioDtos() {}
    public record HoldingRequest(@NotBlank @Size(max=20) String symbol, @NotBlank @Size(max=160) String instrument,
      @NotNull @DecimalMin(value="0.00000001") BigDecimal quantity, @NotNull @DecimalMin("0") BigDecimal averageCost,
      @DecimalMin("0") BigDecimal marketValue, @NotBlank @Pattern(regexp="USD|INR") String currency) {}
    public record PortfolioRequest(@NotBlank @Size(max=100) String name, @NotBlank @Size(max=40) String country,
      @NotBlank @Pattern(regexp="USD|INR") String currency, @Size(max=160) String assetType,
      @Valid List<HoldingRequest> holdings) {}
    public record HoldingResponse(String symbol, String instrument, BigDecimal quantity, BigDecimal averageCost, BigDecimal marketValue, String currency) {}
    public record PortfolioResponse(Long id, String name, String country, String currency, String assetType, List<HoldingResponse> holdings, boolean sampleData) {}
    public record PageResponse<T>(List<T> content, int page, int size, long totalElements, int totalPages) {}
}
