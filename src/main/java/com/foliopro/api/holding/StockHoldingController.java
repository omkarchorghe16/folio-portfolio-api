package com.foliopro.api.holding;

import com.foliopro.api.holding.StockHoldingDtos.StockHoldingPositionRequest;
import com.foliopro.api.holding.StockHoldingDtos.StockHoldingRequest;
import com.foliopro.api.holding.StockHoldingDtos.StockHoldingResponse;
import com.foliopro.api.holding.StockHoldingDtos.StockHoldingsReplaceRequest;
import com.foliopro.api.holding.StockHoldingDtos.StockPurchaseRequest;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import org.springframework.http.HttpStatus;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/users/{userId}/stock-holdings/{market}")
@Validated
@Tag(name = "Stock holdings",
        description = "Stocks and ETFs a user holds, without prices (market: US, USA or India)")
public class StockHoldingController {
    private final StockHoldingService stockHoldingService;

    public StockHoldingController(StockHoldingService stockHoldingService) {
        this.stockHoldingService = stockHoldingService;
    }

    @Operation(summary = "List stock holdings", description = "All of the user's holdings in the market, by symbol.")
    @GetMapping
    public List<StockHoldingResponse> listHoldings(@PathVariable @Positive Long userId, @PathVariable String market) {
        return stockHoldingService.listHoldings(userId, market);
    }

    @Operation(summary = "Add a stock holding",
            description = "India symbols are NSE symbols; a .NS or .BO suffix is removed. Quantity is optional. "
                    + "409 if already held.")
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public StockHoldingResponse createHolding(@PathVariable @Positive Long userId, @PathVariable String market,
                                              @Valid @RequestBody StockHoldingRequest request) {
        return stockHoldingService.createHolding(userId, market, request);
    }

    @Operation(summary = "Replace all stock holdings of a market",
            description = "For an import: deletes the user's holdings in the market and saves the given list, all or nothing. "
                    + "409 when there are holdings and replaceExisting is not true. Sales are kept. A holding without a sector "
                    + "keeps the one its symbol had.")
    @PutMapping
    public List<StockHoldingResponse> replaceHoldings(@PathVariable @Positive Long userId, @PathVariable String market,
                                                      @Valid @RequestBody StockHoldingsReplaceRequest request) {
        return stockHoldingService.replaceHoldings(userId, market, request);
    }

    @Operation(summary = "Change a holding's quantity, average cost and sector",
            description = "Replaces all three; without a quantity or sector the holding has none.")
    @PutMapping("/{id}")
    public StockHoldingResponse updateHoldingPosition(@PathVariable @Positive Long userId,
                                                      @PathVariable String market, @PathVariable @Positive Long id,
                                                      @Valid @RequestBody StockHoldingPositionRequest request) {
        return stockHoldingService.updateHoldingPosition(userId, market, id, request);
    }

    @Operation(summary = "Buy more of a holding",
            description = "Adds the shares to the holding, whose average cost becomes the average of all its shares. 400 for a "
                    + "holding without a quantity; 404 for one that is not the user's.")
    @PostMapping("/{id}/purchases")
    public StockHoldingResponse addPurchase(@PathVariable @Positive Long userId, @PathVariable String market,
                                            @PathVariable @Positive Long id,
                                            @Valid @RequestBody StockPurchaseRequest request) {
        return stockHoldingService.addPurchase(userId, market, id, request);
    }

    @Operation(summary = "Remove a stock holding",
            description = "Deletes the holding without recording a sale; use the stock sales endpoint for shares "
                    + "that were sold. 404 for an ID that is not the user's.")
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteHolding(@PathVariable @Positive Long userId, @PathVariable String market,
                              @PathVariable @Positive Long id) {
        stockHoldingService.deleteHolding(userId, market, id);
    }
}
