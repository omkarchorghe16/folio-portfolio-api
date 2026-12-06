package com.foliopro.api.controller;

import com.foliopro.api.dto.IpoPreferenceDtos;
import com.foliopro.api.dto.IpoPreferenceDtos.FavoriteIpoRequest;
import com.foliopro.api.dto.IpoPreferenceDtos.FavoriteIposResponse;
import com.foliopro.api.dto.IpoPreferenceDtos.IpoOrderRequest;
import com.foliopro.api.dto.IpoPreferenceDtos.IpoOrderResponse;
import com.foliopro.api.service.IpoPreferenceService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import org.springframework.http.HttpStatus;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/users/{userId}")
@Validated
@Tag(name = "IPO favorites and order",
        description = "A user's favorite IPOs and own order of the IPO list (market: US, USA or India)")
public class IpoPreferenceController {
    private final IpoPreferenceService ipoPreferenceService;

    public IpoPreferenceController(IpoPreferenceService ipoPreferenceService) {
        this.ipoPreferenceService = ipoPreferenceService;
    }

    @Operation(summary = "List favorite IPOs", description = "The ids of the user's favorite IPOs in the market.")
    @GetMapping("/favorite-ipos/{market}")
    public FavoriteIposResponse listFavoriteIpos(@PathVariable @Positive Long userId, @PathVariable String market) {
        return ipoPreferenceService.listFavoriteIpos(userId, market);
    }

    @Operation(summary = "Mark or unmark an IPO as favorite",
            description = "ipoId is the id of an entry of the IPO list of folio-market-feed-svc; it is not checked here.")
    @PutMapping("/favorite-ipos/{market}/{ipoId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void setIpoFavorite(@PathVariable @Positive Long userId, @PathVariable String market,
                               @PathVariable @Pattern(regexp = IpoPreferenceDtos.IPO_ID_PATTERN) String ipoId,
                               @Valid @RequestBody FavoriteIpoRequest request) {
        ipoPreferenceService.setIpoFavorite(userId, market, ipoId, request.isFavorite());
    }

    @Operation(summary = "Get the IPO order",
            description = "The IPO ids from the top of the list down; empty when the user has saved no order.")
    @GetMapping("/ipo-order/{market}")
    public IpoOrderResponse getIpoOrder(@PathVariable @Positive Long userId, @PathVariable String market) {
        return ipoPreferenceService.getIpoOrder(userId, market);
    }

    @Operation(summary = "Replace the IPO order",
            description = "Saves the whole order; an empty list removes it. The ids are those of the IPO list of "
                    + "folio-market-feed-svc and are not checked here.")
    @PutMapping("/ipo-order/{market}")
    public IpoOrderResponse replaceIpoOrder(@PathVariable @Positive Long userId, @PathVariable String market,
                                            @Valid @RequestBody IpoOrderRequest request) {
        return ipoPreferenceService.replaceIpoOrder(userId, market, request.ipoIds());
    }
}
