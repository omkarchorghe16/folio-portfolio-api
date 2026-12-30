package com.foliopro.api.mutualfund;

import com.foliopro.api.mutualfund.MutualFundSaleDtos.MutualFundSaleChangeRequest;
import com.foliopro.api.mutualfund.MutualFundSaleDtos.MutualFundSaleRequest;
import com.foliopro.api.mutualfund.MutualFundSaleDtos.MutualFundSaleResponse;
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
@RequestMapping("/api/v1/users/{userId}/mutual-fund-sales")
@Validated
@Tag(name = "Mutual fund sales",
        description = "Mutual fund units a user sold (India, rupees). A sale never changes the purchases; its cost and "
                + "profit are worked out by the clients, oldest units first.")
public class MutualFundSaleController {
    private final MutualFundSaleService mutualFundSaleService;

    public MutualFundSaleController(MutualFundSaleService mutualFundSaleService) {
        this.mutualFundSaleService = mutualFundSaleService;
    }

    @Operation(summary = "List mutual fund sales", description = "All of the user's sales, newest first.")
    @GetMapping
    public List<MutualFundSaleResponse> listSales(@PathVariable @Positive Long userId) {
        return mutualFundSaleService.listSales(userId);
    }

    @Operation(summary = "Add a mutual fund sale",
            description = "units is what was sold and amount the rupees received. Whether the user held that many units "
                    + "is not checked. 400 for a missing or zero value or a date in the future.")
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public MutualFundSaleResponse createSale(@PathVariable @Positive Long userId,
                                             @Valid @RequestBody MutualFundSaleRequest request) {
        return mutualFundSaleService.createSale(userId, request);
    }

    @Operation(summary = "Change a mutual fund sale",
            description = "Replaces the date, units and amount; the fund stays. 404 for a sale that is not the user's.")
    @PutMapping("/{id}")
    public MutualFundSaleResponse updateSale(@PathVariable @Positive Long userId, @PathVariable @Positive Long id,
                                             @Valid @RequestBody MutualFundSaleChangeRequest request) {
        return mutualFundSaleService.updateSale(userId, id, request);
    }

    @Operation(summary = "Undo a mutual fund sale",
            description = "Removes the sale, so its units are held again. 404 for a sale that is not the user's.")
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteSale(@PathVariable @Positive Long userId, @PathVariable @Positive Long id) {
        mutualFundSaleService.deleteSale(userId, id);
    }
}
