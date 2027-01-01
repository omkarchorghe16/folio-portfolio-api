package com.foliopro.api.crypto;

import com.foliopro.api.crypto.CryptoCatalogDtos.*;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import org.springframework.http.HttpStatus;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/crypto-catalog")
@Validated
@Tag(name = "Crypto page", description = "The user's groups of coins (US only), the coins in them, their order and favorites")
public class CryptoCatalogController {
    private final CryptoCatalogService service;

    public CryptoCatalogController(CryptoCatalogService service) {
        this.service = service;
    }

    @Operation(summary = "The user's groups, coins and favorites",
            description = "Everything the Crypto page shows: the groups in order, the coins of each, and which are "
                    + "favorites. The first call of an account with an empty list gives it a starting list, "
                    + "once.")
    @GetMapping
    public CatalogResponse catalog(@RequestParam(defaultValue = "1") @Positive long userId) {
        return service.catalog(userId);
    }

    @Operation(summary = "Add a group of coins", description = "Goes to the bottom of the list. 409 if the user has it.")
    @PostMapping("/categories")
    @ResponseStatus(HttpStatus.CREATED)
    public CategoryResponse addCategory(@RequestParam(defaultValue = "1") @Positive long userId,
                                        @Valid @RequestBody CategoryRequest request) {
        return service.addCategory(userId, request);
    }

    @Operation(summary = "Delete a group", description = "Its coins stay in the user's coins and in their other groups.")
    @DeleteMapping("/categories/{categoryId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteCategory(@RequestParam(defaultValue = "1") @Positive long userId,
                               @PathVariable @Positive long categoryId) {
        service.deleteCategory(userId, categoryId);
    }

    @Operation(summary = "Replace the order of the groups", description = "categoryIds must be every group, once each.")
    @PutMapping("/category-order")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void replaceCategoryOrder(@RequestParam(defaultValue = "1") @Positive long userId,
                                     @Valid @RequestBody CategoryOrderRequest request) {
        service.replaceCategoryOrder(userId, request.categoryIds());
    }

    @Operation(summary = "Add a coin", description = "Reuses the coin when the symbol exists, and puts it in categoryIds (at least one).")
    @PostMapping("/coins")
    @ResponseStatus(HttpStatus.CREATED)
    public CoinResponse addCoin(@RequestParam(defaultValue = "1") @Positive long userId,
                                @Valid @RequestBody CoinRequest request) {
        return service.addCoin(userId, request);
    }

    @Operation(summary = "Delete a coin", description = "It leaves every group.")
    @DeleteMapping("/coins/{coinId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteCoin(@RequestParam(defaultValue = "1") @Positive long userId,
                           @PathVariable @Positive long coinId) {
        service.deleteCoin(userId, coinId);
    }

    @Operation(summary = "Put an existing coin in a group",
            description = "The coin stays in its other groups as well. 404 for a group or coin that is not the "
                    + "user's.")
    @PostMapping("/categories/{categoryId}/coins")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void addMembership(@RequestParam(defaultValue = "1") @Positive long userId,
                              @PathVariable @Positive long categoryId, @Valid @RequestBody MembershipRequest request) {
        service.addMembership(userId, categoryId, request.coinId());
    }

    @Operation(summary = "Take a coin out of a group", description = "It stays in the user's coins and in its other groups.")
    @DeleteMapping("/categories/{categoryId}/coins/{coinId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void removeMembership(@RequestParam(defaultValue = "1") @Positive long userId,
                                 @PathVariable @Positive long categoryId, @PathVariable @Positive long coinId) {
        service.removeMembership(userId, categoryId, coinId);
    }

    @Operation(summary = "Replace the order of the coins in a group", description = "coinIds must be every coin in it, once each.")
    @PutMapping("/categories/{categoryId}/coin-order")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void replaceCoinOrder(@RequestParam(defaultValue = "1") @Positive long userId,
                                 @PathVariable @Positive long categoryId, @Valid @RequestBody CoinOrderRequest request) {
        service.replaceCoinOrder(userId, categoryId, request.coinIds());
    }

    @Operation(summary = "Mark or unmark a coin as the user's favorite",
            description = "Favorite coins are marked with a star on the Crypto page.")
    @PutMapping("/coin-favorites/{coinId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void setCoinFavorite(@RequestParam(defaultValue = "1") @Positive long userId,
                                @PathVariable @Positive long coinId, @Valid @RequestBody FavoriteRequest request) {
        service.setCoinFavorite(userId, coinId, request.isFavorite());
    }

    @Operation(summary = "Mark or unmark a group as the user's favorite",
            description = "Favorite groups are pinned at the top of the Crypto page.")
    @PutMapping("/category-favorites/{categoryId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void setCategoryFavorite(@RequestParam(defaultValue = "1") @Positive long userId,
                                    @PathVariable @Positive long categoryId, @Valid @RequestBody FavoriteRequest request) {
        service.setCategoryFavorite(userId, categoryId, request.isFavorite());
    }
}
