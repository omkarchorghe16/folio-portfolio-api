package com.foliopro.api.mutualfund;

import com.foliopro.api.mutualfund.MutualFundPurchaseDtos.MutualFundPurchaseChangeRequest;
import com.foliopro.api.mutualfund.MutualFundPurchaseDtos.MutualFundPurchaseRequest;
import com.foliopro.api.mutualfund.MutualFundPurchaseDtos.MutualFundPurchaseResponse;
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
@RequestMapping("/api/v1/users/{userId}/mutual-fund-purchases")
@Validated
@Tag(name = "Mutual fund purchases",
        description = "What a user put into mutual funds (India, rupees), one entry per purchase, without NAV or value. "
                + "Scheme codes come from folio-market-feed-svc and are not checked here.")
public class MutualFundPurchaseController {
    private final MutualFundPurchaseService mutualFundPurchaseService;

    public MutualFundPurchaseController(MutualFundPurchaseService mutualFundPurchaseService) {
        this.mutualFundPurchaseService = mutualFundPurchaseService;
    }

    @Operation(summary = "List mutual fund purchases", description = "All of the user's purchases, newest first.")
    @GetMapping
    public List<MutualFundPurchaseResponse> listPurchases(@PathVariable @Positive Long userId) {
        return mutualFundPurchaseService.listPurchases(userId);
    }

    @Operation(summary = "Add a mutual fund purchase",
            description = "The same fund can be bought any number of times. Units are optional; without them the "
                    + "purchase has no current value. 400 for a date in the future.")
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public MutualFundPurchaseResponse createPurchase(@PathVariable @Positive Long userId,
                                                     @Valid @RequestBody MutualFundPurchaseRequest request) {
        return mutualFundPurchaseService.createPurchase(userId, request);
    }

    @Operation(summary = "Change a mutual fund purchase's plan, date, amount and units",
            description = "Replaces all four; without units the purchase has none. 404 for a purchase that is not the "
                    + "user's.")
    @PutMapping("/{id}")
    public MutualFundPurchaseResponse updatePurchase(@PathVariable @Positive Long userId,
                                                     @PathVariable @Positive Long id,
                                                     @Valid @RequestBody MutualFundPurchaseChangeRequest request) {
        return mutualFundPurchaseService.updatePurchase(userId, id, request);
    }

    @Operation(summary = "Remove a mutual fund purchase", description = "404 for a purchase that is not the user's.")
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deletePurchase(@PathVariable @Positive Long userId, @PathVariable @Positive Long id) {
        mutualFundPurchaseService.deletePurchase(userId, id);
    }
}
