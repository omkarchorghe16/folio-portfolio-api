package com.foliopro.api.controller;

import com.foliopro.api.dto.FavoriteSectorDtos.FavoriteSectorRequest;
import com.foliopro.api.dto.FavoriteSectorDtos.FavoriteSectorsResponse;
import com.foliopro.api.service.FavoriteSectorService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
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
@RequestMapping("/api/v1/users/{userId}/favorite-sectors/{market}")
@Validated
@Tag(name = "Favorite sectors", description = "Research sectors a user marked as favorite (market: US, USA or India)")
public class FavoriteSectorController {
    private final FavoriteSectorService favoriteSectorService;

    public FavoriteSectorController(FavoriteSectorService favoriteSectorService) {
        this.favoriteSectorService = favoriteSectorService;
    }

    @Operation(summary = "List favorite sectors", description = "The IDs of the user's favorite sectors in the market.")
    @GetMapping
    public FavoriteSectorsResponse listFavoriteSectors(@PathVariable @Positive Long userId,
                                                       @PathVariable String market) {
        return favoriteSectorService.listFavoriteSectors(userId, market);
    }

    @Operation(summary = "Mark or unmark a sector as favorite",
            description = "sectorId is a research sector ID of folio-market-feed-svc; it is not checked here.")
    @PutMapping("/{sectorId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void setSectorFavorite(@PathVariable @Positive Long userId, @PathVariable String market,
                                  @PathVariable @Positive Integer sectorId,
                                  @Valid @RequestBody FavoriteSectorRequest request) {
        favoriteSectorService.setSectorFavorite(userId, market, sectorId, request.isFavorite());
    }
}
