package com.foliopro.api.portfolio;

import com.foliopro.api.portfolio.PortfolioValueSourceDtos.PortfolioValueSourceRequest;
import com.foliopro.api.portfolio.PortfolioValueSourceDtos.PortfolioValueSourcesResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/users/{userId}/portfolio-value-sources/{market}")
@Validated
@Tag(name = "Portfolio value sources",
        description = "Whether STOCKS, ETFS and MUTUAL_FUNDS show the value of the holdings or the typed amount "
                + "(market: US, USA or India)")
public class PortfolioValueSourceController {
    private final PortfolioValueSourceService valueSourceService;

    public PortfolioValueSourceController(PortfolioValueSourceService valueSourceService) {
        this.valueSourceService = valueSourceService;
    }

    @Operation(summary = "List the asset types that show the typed amount",
            description = "Every other asset type that has holdings shows the value of the holdings on the "
                    + "Dashboard and the Portfolio page.")
    @GetMapping
    public PortfolioValueSourcesResponse listManualAssetTypes(@PathVariable @Positive Long userId,
                                                              @PathVariable String market) {
        return valueSourceService.listManualAssetTypes(userId, market);
    }

    @Operation(summary = "Choose the typed amount or the holdings for STOCKS, ETFS or MUTUAL_FUNDS",
            description = "Decides which amount the Dashboard and the Portfolio page show for the asset type. No "
                    + "amount is changed or deleted.")
    @PutMapping("/{assetType}")
    public PortfolioValueSourcesResponse setManual(@PathVariable @Positive Long userId, @PathVariable String market,
                                                   @PathVariable String assetType,
                                                   @Valid @RequestBody PortfolioValueSourceRequest request) {
        return valueSourceService.setManual(userId, market, assetType, request.manual());
    }
}
