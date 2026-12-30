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
        description = "What a user put into mutual funds (India, rupees), one entry per lump sum or SIP, without NAV or "
                + "value. "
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
            description = "A fund can have any number of entries. investmentType (LUMP_SUM or SIP), dates and units are "
                    + "optional. Needed is amount, or for a SIP purchaseDate (first instalment) and sipAmount (per "
                    + "month). For a SIP amount and units are the totals up to totalsDate, and without sipEndDate it "
                    + "is still running. 400 for a date in the future or values that do not fit together.")
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public MutualFundPurchaseResponse createPurchase(@PathVariable @Positive Long userId,
                                                     @Valid @RequestBody MutualFundPurchaseRequest request) {
        return mutualFundPurchaseService.createPurchase(userId, request);
    }

    @Operation(summary = "Change a mutual fund purchase",
            description = "Replaces every value but the fund; one that is left out is cleared. 404 for a purchase that is "
                    + "not the user's.")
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
