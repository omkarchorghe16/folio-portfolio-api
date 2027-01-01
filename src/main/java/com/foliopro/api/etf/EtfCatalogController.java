package com.foliopro.api.etf;

import com.foliopro.api.auth.CurrentUser;
import com.foliopro.api.watchlist.WatchlistMarket;
import com.foliopro.api.etf.EtfCatalogDtos.*;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

@RestController
@RequestMapping("/api/v1/etf-catalog/{market}")
@Validated
@Tag(name = "ETF page", description = "ETF groups (types and sectors), the ETFs in them, their order, favorites and CSV")
public class EtfCatalogController {
    private static final long MAX_IMPORT_BYTES = 5L * 1024 * 1024;

    private final EtfCatalogService service;
    private final EtfCsvService csvService;
    private final CurrentUser currentUser;

    public EtfCatalogController(EtfCatalogService service, EtfCsvService csvService, CurrentUser currentUser) {
        this.csvService = csvService;
        this.service = service;
        this.currentUser = currentUser;
    }

    @Operation(summary = "The groups, the ETFs and the user's favorites of a market",
            description = "Everything the ETFs page shows. Groups and ETFs are shared by all users; the favorite "
                    + "marks are the user's own.")
    @GetMapping
    public CatalogResponse catalog(@PathVariable @Pattern(regexp = WatchlistMarket.ACCEPTED_VALUES_PATTERN) String market,
                                   @RequestParam(defaultValue = "1") @Positive long userId) {
        return service.catalog(market, userId);
    }

    @Operation(summary = "Add a group (an ETF type such as Large cap, or a sector)", description = "Admin only (403 for another signed-in person). 409 if it exists.")
    @PostMapping("/categories")
    @ResponseStatus(HttpStatus.CREATED)
    public CategoryResponse addCategory(@PathVariable String market, @Valid @RequestBody CategoryRequest request) {
        currentUser.requireAdmin();
        return service.addCategory(market, request);
    }

    @Operation(summary = "Delete a group", description = "Admin only. Its ETFs stay in the market and in their other groups.")
    @DeleteMapping("/categories/{categoryId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteCategory(@PathVariable String market, @PathVariable @Positive long categoryId) {
        currentUser.requireAdmin();
        service.deleteCategory(market, categoryId);
    }

    @Operation(summary = "Replace the order of the types or of the sectors",
            description = "categoryIds must be every group of that kind, once each.")
    @PutMapping("/category-order")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void replaceCategoryOrder(@PathVariable String market, @Valid @RequestBody CategoryOrderRequest request) {
        service.replaceCategoryOrder(market, request);
    }

    @Operation(summary = "Add an ETF", description = "Admin only. Reuses the ETF when the symbol exists, and puts it in categoryIds.")
    @PostMapping("/etfs")
    @ResponseStatus(HttpStatus.CREATED)
    public EtfResponse addEtf(@PathVariable String market, @Valid @RequestBody EtfRequest request,
                              @RequestParam(defaultValue = "1") @Positive long userId) {
        currentUser.requireAdmin();
        return service.addEtf(market, request, userId);
    }

    @Operation(summary = "Delete an ETF from the market", description = "Admin only. It leaves every group and every favorites list.")
    @DeleteMapping("/etfs/{etfId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteEtf(@PathVariable String market, @PathVariable @Positive long etfId) {
        currentUser.requireAdmin();
        service.deleteEtf(market, etfId);
    }

    @Operation(summary = "Put an existing ETF in a group", description = "Admin only.")
    @PostMapping("/categories/{categoryId}/etfs")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void addMembership(@PathVariable String market, @PathVariable @Positive long categoryId,
                              @Valid @RequestBody MembershipRequest request) {
        currentUser.requireAdmin();
        service.addMembership(market, categoryId, request.etfId());
    }

    @Operation(summary = "Take an ETF out of a group", description = "Admin only. It stays in the market and in its other groups.")
    @DeleteMapping("/categories/{categoryId}/etfs/{etfId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void removeMembership(@PathVariable String market, @PathVariable @Positive long categoryId,
                                 @PathVariable @Positive long etfId) {
        currentUser.requireAdmin();
        service.removeMembership(market, categoryId, etfId);
    }

    @Operation(summary = "Replace the order of the ETFs in a group", description = "etfIds must be every ETF in it, once each.")
    @PutMapping("/categories/{categoryId}/etf-order")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void replaceEtfOrder(@PathVariable String market, @PathVariable @Positive long categoryId,
                                @Valid @RequestBody EtfOrderRequest request) {
        service.replaceEtfOrder(market, categoryId, request.etfIds());
    }

    @Operation(summary = "Mark or unmark an ETF as the user's favorite",
            description = "Only this user's mark changes, not the shared catalog.")
    @PutMapping("/favorites/{etfId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void setFavorite(@PathVariable String market, @PathVariable @Positive long etfId,
                            @RequestParam(defaultValue = "1") @Positive long userId,
                            @Valid @RequestBody FavoriteEtfRequest request) {
        service.setFavorite(userId, market, etfId, request.isFavorite());
    }

    @Operation(summary = "Mark or unmark an ETF group (type) as the user's favorite",
            description = "Favorite types are pinned at the top of the ETFs page. Only this user's marks change.")
    @PutMapping("/category-favorites/{categoryId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void setCategoryFavorite(@PathVariable String market, @PathVariable @Positive long categoryId,
                                    @RequestParam(defaultValue = "1") @Positive long userId,
                                    @Valid @RequestBody FavoriteEtfRequest request) {
        service.setCategoryFavorite(userId, market, categoryId, request.isFavorite());
    }

    @Operation(summary = "Export the market's groups and ETFs as CSV",
            description = "Columns kind, group, description, symbol, name, notes; the same file POST import reads.")
    @GetMapping(value = "/export", produces = "text/csv")
    public ResponseEntity<String> exportCsv(@PathVariable String market) {
        String m = WatchlistMarket.normalize(market);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment()
                        .filename(m.toLowerCase() + "-etfs.csv").build().toString())
                .contentType(new MediaType("text", "csv", StandardCharsets.UTF_8))
                .body(csvService.exportCsv(m));
    }

    @Operation(summary = "Import groups and ETFs from CSV", description = """
            Admin only (403 for another signed-in person). Only adds: new groups, new ETFs and ETFs in new groups; nothing is removed or renamed. Rows with a kind
            other than TYPE or SECTOR, a missing group or a symbol that is not valid are skipped and counted.""")
    @PostMapping(value = "/import", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public EtfImportResponse importCsv(@PathVariable String market, @RequestParam("file") MultipartFile file) {
        currentUser.requireAdmin();
        if (file.isEmpty()) {
            throw new IllegalArgumentException("The CSV file is empty.");
        }
        if (file.getSize() > MAX_IMPORT_BYTES) {
            throw new ResponseStatusException(HttpStatus.PAYLOAD_TOO_LARGE, "CSV files must be 5 MB or smaller.");
        }
        try {
            return csvService.importCsv(market, new String(file.getBytes(), StandardCharsets.UTF_8));
        } catch (IOException exception) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "The CSV file could not be read.");
        }
    }
}
