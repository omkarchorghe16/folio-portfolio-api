package com.foliopro.api.holding;

import com.foliopro.api.holding.StockSaleDtos.StockSaleChangeRequest;
import com.foliopro.api.holding.StockSaleDtos.StockSaleRequest;
import com.foliopro.api.holding.StockSaleDtos.StockSaleResponse;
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
@RequestMapping("/api/v1/users/{userId}/stock-sales/{market}")
@Validated
@Tag(name = "Stock sales",
        description = "Stocks and ETFs a user sold (market: US, USA or India). A sale takes its shares off the holding, "
                + "and removing it puts them back.")
public class StockSaleController {
    private final StockSaleService stockSaleService;

    public StockSaleController(StockSaleService stockSaleService) {
        this.stockSaleService = stockSaleService;
    }

    @Operation(summary = "List stock sales", description = "All of the user's sales in the market, newest first.")
    @GetMapping
    public List<StockSaleResponse> listSales(@PathVariable @Positive Long userId, @PathVariable String market) {
        return stockSaleService.listSales(userId, market);
    }

    @Operation(summary = "Sell shares of a holding",
            description = "amount is what was received for all of them; boughtDate is optional. The holding keeps its "
                    + "average cost and is deleted when everything is sold. 400 for more shares than held, a holding "
                    + "without a quantity or a date in the future; 404 for a holding that is not the user's.")
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public StockSaleResponse createSale(@PathVariable @Positive Long userId, @PathVariable String market,
                                        @Valid @RequestBody StockSaleRequest request) {
        return stockSaleService.createSale(userId, market, request);
    }

    @Operation(summary = "Change a stock sale",
            description = "Replaces the dates, quantity and amount. The holding changes by the difference in quantity.")
    @PutMapping("/{id}")
    public StockSaleResponse updateSale(@PathVariable @Positive Long userId, @PathVariable String market,
                                        @PathVariable @Positive Long id,
                                        @Valid @RequestBody StockSaleChangeRequest request) {
        return stockSaleService.updateSale(userId, market, id, request);
    }

    @Operation(summary = "Remove a stock sale",
            description = "Puts its shares back into the holding, which is made again when it is gone.")
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteSale(@PathVariable @Positive Long userId, @PathVariable String market,
                           @PathVariable @Positive Long id) {
        stockSaleService.deleteSale(userId, market, id);
    }
}
