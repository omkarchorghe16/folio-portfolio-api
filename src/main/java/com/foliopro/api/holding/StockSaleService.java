package com.foliopro.api.holding;

import com.foliopro.api.holding.StockSaleDtos.StockSaleChangeRequest;
import com.foliopro.api.holding.StockSaleDtos.StockSaleRequest;
import com.foliopro.api.holding.StockSaleDtos.StockSaleResponse;
import com.foliopro.api.watchlist.WatchlistMarket;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Optional;
import java.util.function.Supplier;

/** The shares each user sold. The holding and the sale always change together, so no share is counted twice. */
@Service
public class StockSaleService {
    private static final int COST_DECIMALS = 6;

    private final StockSaleRepository stockSaleRepository;
    private final UsaStockHoldingRepository usaStockHoldingRepository;
    private final IndiaStockHoldingRepository indiaStockHoldingRepository;

    public StockSaleService(StockSaleRepository stockSaleRepository,
                            UsaStockHoldingRepository usaStockHoldingRepository,
                            IndiaStockHoldingRepository indiaStockHoldingRepository) {
        this.stockSaleRepository = stockSaleRepository;
        this.usaStockHoldingRepository = usaStockHoldingRepository;
        this.indiaStockHoldingRepository = indiaStockHoldingRepository;
    }

    @Transactional(readOnly = true)
    public List<StockSaleResponse> listSales(Long userId, String market) {
        return stockSaleRepository.findByUserIdAndCountryOrderBySaleDateDescIdDesc(userId, WatchlistMarket.normalize(market)).stream()
                .map(StockSaleService::toResponse)
                .toList();
    }

    @Transactional
    public StockSaleResponse createSale(Long userId, String market, StockSaleRequest request) {
        requirePossibleDates(request.values());
        return WatchlistMarket.isUs(market)
                ? sell(usaStockHoldingRepository, userId, request)
                : sell(indiaStockHoldingRepository, userId, request);
    }

    @Transactional
    public StockSaleResponse updateSale(Long userId, String market, Long id, StockSaleChangeRequest request) {
        requirePossibleDates(request);
        StockSaleEntity sale = findSale(userId, market, id);
        BigDecimal more = request.quantity().subtract(sale.getQuantity());
        BigDecimal averageCost = sale.getAverageCost();
        if (more.signum() > 0) {
            BigDecimal costOfMore = WatchlistMarket.isUs(market)
                    ? takeMore(usaStockHoldingRepository, sale, more)
                    : takeMore(indiaStockHoldingRepository, sale, more);
            averageCost = averageOf(sale.getQuantity(), averageCost, more, costOfMore);
        } else if (more.signum() < 0) {
            putBack(market, sale, more.negate());
        }
        sale.change(request, averageCost);
        return toResponse(sale);
    }

    @Transactional
    public void deleteSale(Long userId, String market, Long id) {
        StockSaleEntity sale = findSale(userId, market, id);
        putBack(market, sale, sale.getQuantity());
        stockSaleRepository.delete(sale);
    }

    private <T extends StockHoldingEntity> StockSaleResponse sell(StockHoldingRepository<T> repository, Long userId,
                                                                  StockSaleRequest request) {
        T holding = repository.findForChangeByIdAndUserId(request.holdingId(), userId)
                .orElseThrow(() -> new NoSuchElementException("Stock holding not found"));
        StockSaleEntity sale = new StockSaleEntity(holding);
        sale.change(request.values(), holding.getAverageCost());
        takeShares(repository, holding, request.quantity());
        return toResponse(stockSaleRepository.save(sale));
    }

    /** Returns what each of these shares had cost. */
    private static <T extends StockHoldingEntity> BigDecimal takeMore(StockHoldingRepository<T> repository,
                                                                      StockSaleEntity sale, BigDecimal quantity) {
        T holding = repository.findForChangeByUserIdAndSymbol(sale.getUserId(), sale.getSymbol())
                .orElseThrow(() -> new IllegalArgumentException(
                        "You hold no more shares of " + sale.getSymbol() + " that could be sold"));
        BigDecimal averageCost = holding.getAverageCost();
        takeShares(repository, holding, quantity);
        return averageCost;
    }

    private static <T extends StockHoldingEntity> void takeShares(StockHoldingRepository<T> repository, T holding,
                                                                  BigDecimal quantity) {
        if (holding.getQuantity() == null) {
            throw new IllegalArgumentException("Enter the quantity of " + holding.getSymbol() + " before you sell it");
        }
        BigDecimal left = holding.getQuantity().subtract(quantity);
        if (left.signum() < 0) {
            throw new IllegalArgumentException("You hold " + holding.getQuantity().stripTrailingZeros().toPlainString()
                    + " shares of " + holding.getSymbol() + ", fewer than that");
        }
        if (left.signum() == 0) {
            repository.delete(holding);
        } else {
            holding.setPosition(left, holding.getAverageCost());
        }
    }

    private void putBack(String market, StockSaleEntity sale, BigDecimal quantity) {
        if (WatchlistMarket.isUs(market)) {
            putBack(usaStockHoldingRepository, UsaStockHoldingEntity::new, sale, quantity);
        } else {
            putBack(indiaStockHoldingRepository, IndiaStockHoldingEntity::new, sale, quantity);
        }
    }

    /** A holding whose quantity is not known stays that way: adding to an unknown number would make a wrong one. */
    private static <T extends StockHoldingEntity> void putBack(StockHoldingRepository<T> repository,
                                                               Supplier<T> newHolding, StockSaleEntity sale,
                                                               BigDecimal quantity) {
        Optional<T> held = repository.findForChangeByUserIdAndSymbol(sale.getUserId(), sale.getSymbol());
        if (held.isEmpty()) {
            T holding = newHolding.get();
            holding.setUserId(sale.getUserId());
            holding.setSymbol(sale.getSymbol());
            holding.setName(sale.getName());
            holding.setAssetType(sale.getAssetType());
            holding.setSector(sale.getSector());
            holding.setPosition(quantity, sale.getAverageCost());
            repository.save(holding);
        } else if (held.get().getQuantity() != null) {
            T holding = held.get();
            holding.setPosition(holding.getQuantity().add(quantity),
                    averageOf(holding.getQuantity(), holding.getAverageCost(), quantity, sale.getAverageCost()));
        }
    }

    private static BigDecimal averageOf(BigDecimal firstQuantity, BigDecimal firstCost,
                                        BigDecimal secondQuantity, BigDecimal secondCost) {
        if (firstCost.compareTo(secondCost) == 0) {
            return firstCost;
        }
        return firstQuantity.multiply(firstCost).add(secondQuantity.multiply(secondCost))
                .divide(firstQuantity.add(secondQuantity), COST_DECIMALS, RoundingMode.HALF_UP);
    }

    private StockSaleEntity findSale(Long userId, String market, Long id) {
        return stockSaleRepository.findByIdAndUserIdAndCountry(id, userId, WatchlistMarket.normalize(market))
                .orElseThrow(() -> new NoSuchElementException("Stock sale not found"));
    }

    /** The user's day can be one ahead of the server's (UTC), so that one is allowed. */
    private static void requirePossibleDates(StockSaleChangeRequest request) {
        if (request.saleDate().isAfter(LocalDate.now(ZoneOffset.UTC).plusDays(1))) {
            throw new IllegalArgumentException("The sale date must not be in the future");
        }
        if (request.boughtDate() != null && request.boughtDate().isAfter(request.saleDate())) {
            throw new IllegalArgumentException("The shares must be bought before they are sold");
        }
    }

    private static StockSaleResponse toResponse(StockSaleEntity sale) {
        return new StockSaleResponse(sale.getId(), sale.getUserId(), sale.getCountry(), sale.getSymbol(),
                sale.getName(), sale.getAssetType(), sale.getSector(), sale.getSaleDate(), sale.getBoughtDate(),
                sale.getQuantity(), sale.getAverageCost(), sale.getAmount());
    }
}
