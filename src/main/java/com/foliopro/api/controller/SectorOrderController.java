package com.foliopro.api.controller;

import com.foliopro.api.dto.SectorOrderDtos.SectorOrderRequest;
import com.foliopro.api.dto.SectorOrderDtos.SectorOrderResponse;
import com.foliopro.api.service.SectorOrderService;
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
@RequestMapping("/api/v1/users/{userId}/sector-order/{market}")
@Validated
@Tag(name = "Sector order", description = "A user's own order of the research sector list (market: US, USA or India)")
public class SectorOrderController {
    private final SectorOrderService sectorOrderService;

    public SectorOrderController(SectorOrderService sectorOrderService) {
        this.sectorOrderService = sectorOrderService;
    }

    @Operation(summary = "Get the sector order",
            description = "The sector IDs from the top of the list down; empty when the user has saved no order.")
    @GetMapping
    public SectorOrderResponse getSectorOrder(@PathVariable @Positive Long userId, @PathVariable String market) {
        return sectorOrderService.getSectorOrder(userId, market);
    }

    @Operation(summary = "Replace the sector order",
            description = "Saves the whole order; an empty list removes it. The IDs are research sector IDs of "
                    + "folio-market-feed-svc and are not checked here.")
    @PutMapping
    public SectorOrderResponse replaceSectorOrder(@PathVariable @Positive Long userId, @PathVariable String market,
                                                  @Valid @RequestBody SectorOrderRequest request) {
        return sectorOrderService.replaceSectorOrder(userId, market, request.sectorIds());
    }
}
