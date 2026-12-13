package com.foliopro.api.controller;

import com.foliopro.api.dto.MutualFundPreferenceDtos;
import com.foliopro.api.dto.MutualFundPreferenceDtos.CategoryOrderRequest;
import com.foliopro.api.dto.MutualFundPreferenceDtos.FavoriteRequest;
import com.foliopro.api.dto.MutualFundPreferenceDtos.FundOrderRequest;
import com.foliopro.api.dto.MutualFundPreferenceDtos.MutualFundPreferencesResponse;
import com.foliopro.api.model.MutualFundFavoriteEntity;
import com.foliopro.api.service.MutualFundPreferenceService;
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
@Tag(name = "Mutual fund favorites and order",
        description = "A user's favorite mutual funds and categories, and own order of them. Scheme codes and category "
                + "keys come from folio-market-feed-svc and are not checked here.")
public class MutualFundPreferenceController {
    private final MutualFundPreferenceService preferenceService;

    public MutualFundPreferenceController(MutualFundPreferenceService preferenceService) {
        this.preferenceService = preferenceService;
    }

    @Operation(summary = "Get the favorites and orders")
    @GetMapping("/mutual-fund-preferences")
    public MutualFundPreferencesResponse getPreferences(@PathVariable @Positive Long userId) {
        return preferenceService.getPreferences(userId);
    }

    @Operation(summary = "Mark or unmark a fund as favorite")
    @PutMapping("/favorite-mutual-funds/{schemeCode}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void setFundFavorite(@PathVariable @Positive Long userId,
            @PathVariable @Pattern(regexp = MutualFundPreferenceDtos.SCHEME_CODE_PATTERN) String schemeCode,
            @Valid @RequestBody FavoriteRequest request) {
        preferenceService.setFavorite(userId, MutualFundFavoriteEntity.FUND, schemeCode, request.isFavorite());
    }

    @Operation(summary = "Mark or unmark a category as favorite")
    @PutMapping("/favorite-mutual-fund-categories/{categoryKey}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void setCategoryFavorite(@PathVariable @Positive Long userId,
            @PathVariable @Pattern(regexp = MutualFundPreferenceDtos.CATEGORY_KEY_PATTERN) String categoryKey,
            @Valid @RequestBody FavoriteRequest request) {
        preferenceService.setFavorite(userId, MutualFundFavoriteEntity.CATEGORY, categoryKey, request.isFavorite());
    }

    @Operation(summary = "Replace the order of the categories", description = "An empty list removes it.")
    @PutMapping("/mutual-fund-order/categories")
    public MutualFundPreferencesResponse replaceCategoryOrder(@PathVariable @Positive Long userId,
            @Valid @RequestBody CategoryOrderRequest request) {
        return preferenceService.replaceCategoryOrder(userId, request.categoryKeys());
    }

    @Operation(summary = "Replace the order of the funds in a category", description = "An empty list removes it.")
    @PutMapping("/mutual-fund-order/categories/{categoryKey}")
    public MutualFundPreferencesResponse replaceFundOrder(@PathVariable @Positive Long userId,
            @PathVariable @Pattern(regexp = MutualFundPreferenceDtos.CATEGORY_KEY_PATTERN) String categoryKey,
            @Valid @RequestBody FundOrderRequest request) {
        return preferenceService.replaceFundOrder(userId, categoryKey, request.schemeCodes());
    }
}
