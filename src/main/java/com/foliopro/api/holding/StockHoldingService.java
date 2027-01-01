package com.foliopro.api.holding;

import com.foliopro.api.holding.StockHoldingDtos.StockHoldingPositionRequest;
import com.foliopro.api.holding.StockHoldingDtos.StockHoldingRequest;
import com.foliopro.api.holding.StockHoldingDtos.StockHoldingResponse;
import com.foliopro.api.holding.StockHoldingDtos.StockHoldingsReplaceRequest;
import com.foliopro.api.holding.StockHoldingDtos.StockPurchaseRequest;
import com.foliopro.api.watchlist.WatchlistMarket;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.TreeMap;
import java.util.function.Supplier;
import java.util.regex.Pattern;

/** Stocks and ETFs a user holds, kept in separate USA and India tables. Prices are read elsewhere. */
@Service
public class StockHoldingService {
    private static final String HOLDING_NOT_FOUND = "Stock holding not found";

    /** What folio-market-feed-svc accepts for FMP profiles; one other symbol would fail the whole request. */
    private static final Pattern USA_SYMBOL = Pattern.compile("[A-Z0-9][A-Z0-9.-]{0,19}");
    /** NSE symbols, e.g. RELIANCE, M&M, BAJAJ-AUTO. */
    private static final Pattern INDIA_SYMBOL = Pattern.compile("[A-Z0-9][A-Z0-9&._-]{0,19}");
    private static final Pattern INDIA_SUFFIX = Pattern.compile("\\.(NS|BO)$");

    private final UsaStockHoldingRepository usaStockHoldingRepository;
    private final IndiaStockHoldingRepository indiaStockHoldingRepository;

    public StockHoldingService(UsaStockHoldingRepository usaStockHoldingRepository,
                               IndiaStockHoldingRepository indiaStockHoldingRepository) {
        this.usaStockHoldingRepository = usaStockHoldingRepository;
        this.indiaStockHoldingRepository = indiaStockHoldingRepository;
    }

    @Transactional(readOnly = true)
    public List<StockHoldingResponse> listHoldings(Long userId, String market) {
        return repositoryOf(market).findByUserIdOrderBySymbolAsc(userId).stream()
                .map(StockHoldingService::toResponse)
                .toList();
    }

    /** Fails with 409 when the user already holds the symbol in this market. */
    @Transactional
    public StockHoldingResponse createHolding(Long userId, String market, StockHoldingRequest request) {
        String symbol = normalizeSymbol(request.symbol(), market);
        return WatchlistMarket.isUs(market)
                ? saveNewHolding(usaStockHoldingRepository, UsaStockHoldingEntity::new, userId, symbol, request)
                : saveNewHolding(indiaStockHoldingRepository, IndiaStockHoldingEntity::new, userId, symbol, request);
    }

    /**
     * The list becomes all of the user's holdings in the market; when one row is refused nothing changes. Sales stay.
     * Fails with 409 when holdings would be deleted and the request does not say that they may be.
     */
    @Transactional
    public List<StockHoldingResponse> replaceHoldings(Long userId, String market, StockHoldingsReplaceRequest request) {
        return WatchlistMarket.isUs(market)
                ? replaceAll(usaStockHoldingRepository, UsaStockHoldingEntity::new, userId, market, request)
                : replaceAll(indiaStockHoldingRepository, IndiaStockHoldingEntity::new, userId, market, request);
    }

    @Transactional
    public StockHoldingResponse updateHoldingPosition(Long userId, String market, Long id,
                                                      StockHoldingPositionRequest request) {
        StockHoldingEntity holding = findHolding(repositoryOf(market), userId, id);
        holding.setPosition(request.quantity(), request.averageCost());
        holding.setSector(normalizeSector(request.sector()));
        return toResponse(holding);
    }

    /** The row is locked, so that two purchases, or a purchase and a sale, at the same time both count. */
    @Transactional
    public StockHoldingResponse addPurchase(Long userId, String market, Long id, StockPurchaseRequest request) {
        StockHoldingEntity holding = repositoryOf(market).findForChangeByIdAndUserId(id, userId)
                .orElseThrow(() -> new NoSuchElementException(HOLDING_NOT_FOUND));
        if (holding.getQuantity() == null) {
            throw new IllegalArgumentException("Enter the quantity of " + holding.getSymbol() + " before you buy more");
        }
        holding.addShares(request.quantity(), request.price());
        return toResponse(holding);
    }

    @Transactional
    public void deleteHolding(Long userId, String market, Long id) {
        deleteOwnedHolding(repositoryOf(market), userId, id);
    }

    private <T extends StockHoldingEntity> List<StockHoldingResponse> replaceAll(
            StockHoldingRepository<T> repository, Supplier<T> newHolding, Long userId, String market,
            StockHoldingsReplaceRequest request) {
        List<T> existing = repository.findByUserIdOrderBySymbolAsc(userId);
        if (!existing.isEmpty() && !request.replaceExisting()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "You already have holdings here. Confirm that they may be replaced");
        }
        Map<String, String> sectors = new HashMap<>();
        existing.forEach(holding -> sectors.put(holding.getSymbol(), holding.getSector()));
        Map<String, T> replacements = new TreeMap<>();
        for (StockHoldingRequest row : request.holdings()) {
            String symbol = normalizeSymbol(row.symbol(), market);
            T holding = fill(newHolding.get(), userId, symbol, row);
            if (holding.getSector() == null) {
                holding.setSector(sectors.get(symbol));
            }
            if (replacements.put(symbol, holding) != null) {
                throw new IllegalArgumentException(symbol + " is in the list more than once");
            }
        }
        // At once, so that a symbol in both lists does not meet its old row.
        repository.deleteAllInBatch(existing);
        try {
            return repository.saveAllAndFlush(replacements.values()).stream().map(StockHoldingService::toResponse).toList();
        } catch (DataIntegrityViolationException exception) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Your holdings changed at the same time. Try again");
        }
    }

    private static <T extends StockHoldingEntity> T fill(T holding, Long userId, String symbol, StockHoldingRequest request) {
        holding.setUserId(userId);
        holding.setSymbol(symbol);
        holding.setName(request.name().trim());
        holding.setAssetType(request.assetType());
        holding.setPosition(request.quantity(), request.averageCost());
        holding.setSector(normalizeSector(request.sector()));
        return holding;
    }

    private <T extends StockHoldingEntity> StockHoldingResponse saveNewHolding(
            StockHoldingRepository<T> repository, Supplier<T> newHolding, Long userId, String symbol,
            StockHoldingRequest request) {
        if (repository.existsByUserIdAndSymbol(userId, symbol)) {
            throw alreadyHeld(symbol);
        }
        T holding = fill(newHolding.get(), userId, symbol, request);
        try {
            return toResponse(repository.saveAndFlush(holding));
        } catch (DataIntegrityViolationException exception) {
            // Two requests added the same symbol at the same time; the unique constraint stopped the second.
            throw alreadyHeld(symbol);
        }
    }

    private static <T extends StockHoldingEntity> void deleteOwnedHolding(StockHoldingRepository<T> repository,
                                                                          Long userId, Long id) {
        repository.delete(findHolding(repository, userId, id));
    }

    private static <T extends StockHoldingEntity> T findHolding(StockHoldingRepository<T> repository,
                                                                Long userId, Long id) {
        return repository.findByIdAndUserId(id, userId)
                .orElseThrow(() -> new NoSuchElementException(HOLDING_NOT_FOUND));
    }

    private StockHoldingRepository<? extends StockHoldingEntity> repositoryOf(String market) {
        return WatchlistMarket.isUs(market) ? usaStockHoldingRepository : indiaStockHoldingRepository;
    }

    private static String normalizeSymbol(String rawSymbol, String market) {
        String symbol = rawSymbol.trim().toUpperCase(Locale.ROOT);
        boolean isUs = WatchlistMarket.isUs(market);
        if (!isUs) {
            symbol = INDIA_SUFFIX.matcher(symbol).replaceFirst("");
        }
        if (!(isUs ? USA_SYMBOL : INDIA_SYMBOL).matcher(symbol).matches()) {
            throw new IllegalArgumentException("Symbol is not a valid "
                    + (isUs ? "US" : "NSE") + " symbol that can be priced");
        }
        return symbol;
    }

    /** Null when the sector is missing or blank. */
    private static String normalizeSector(String sector) {
        return sector == null || sector.isBlank() ? null : sector.trim();
    }

    private static ResponseStatusException alreadyHeld(String symbol) {
        return new ResponseStatusException(HttpStatus.CONFLICT, symbol + " is already in your holdings");
    }

    private static StockHoldingResponse toResponse(StockHoldingEntity holding) {
        return new StockHoldingResponse(holding.getId(), holding.getUserId(), holding.getCountry(),
                holding.getCurrency(), holding.getSymbol(), holding.getExchange(), holding.getName(),
                holding.getAssetType(), holding.getQuantity(), holding.getAverageCost(), holding.getSector());
    }
}
