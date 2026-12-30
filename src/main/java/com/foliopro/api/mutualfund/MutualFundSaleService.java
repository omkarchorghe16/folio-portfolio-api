package com.foliopro.api.mutualfund;

import com.foliopro.api.mutualfund.MutualFundSaleDtos.MutualFundSaleChangeRequest;
import com.foliopro.api.mutualfund.MutualFundSaleDtos.MutualFundSaleRequest;
import com.foliopro.api.mutualfund.MutualFundSaleDtos.MutualFundSaleResponse;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.NoSuchElementException;

/**
 * The mutual fund units each user sold. Whether the user held that many units is not checked here: the units of a SIP come
 * from past NAVs, which only folio-market-feed-svc knows. The purchases are never changed by a sale.
 */
@Service
public class MutualFundSaleService {
    private final MutualFundSaleRepository mutualFundSaleRepository;

    public MutualFundSaleService(MutualFundSaleRepository mutualFundSaleRepository) {
        this.mutualFundSaleRepository = mutualFundSaleRepository;
    }

    @Transactional(readOnly = true)
    public List<MutualFundSaleResponse> listSales(Long userId) {
        return mutualFundSaleRepository.findByUserIdOrderBySaleDateDescIdDesc(userId).stream()
                .map(MutualFundSaleService::toResponse)
                .toList();
    }

    @Transactional
    public MutualFundSaleResponse createSale(Long userId, MutualFundSaleRequest request) {
        requireNotInFuture(request.saleDate());
        MutualFundSaleEntity sale = new MutualFundSaleEntity(userId, request.schemeCode(), request.fundName().trim(),
                request.planType());
        sale.change(request.values());
        return toResponse(mutualFundSaleRepository.save(sale));
    }

    @Transactional
    public MutualFundSaleResponse updateSale(Long userId, Long id, MutualFundSaleChangeRequest request) {
        requireNotInFuture(request.saleDate());
        MutualFundSaleEntity sale = findSale(userId, id);
        sale.change(request);
        return toResponse(sale);
    }

    @Transactional
    public void deleteSale(Long userId, Long id) {
        mutualFundSaleRepository.delete(findSale(userId, id));
    }

    private MutualFundSaleEntity findSale(Long userId, Long id) {
        return mutualFundSaleRepository.findByIdAndUserId(id, userId)
                .orElseThrow(() -> new NoSuchElementException("Mutual fund sale not found"));
    }

    /** The user's day can be one ahead of the server's (UTC), so that one is allowed. */
    private static void requireNotInFuture(LocalDate saleDate) {
        if (saleDate.isAfter(LocalDate.now(ZoneOffset.UTC).plusDays(1))) {
            throw new IllegalArgumentException("The sale date must not be in the future");
        }
    }

    private static MutualFundSaleResponse toResponse(MutualFundSaleEntity sale) {
        return new MutualFundSaleResponse(sale.getId(), sale.getUserId(), sale.getSchemeCode(), sale.getFundName(),
                sale.getPlanType(), sale.getSaleDate(), sale.getUnits(), sale.getAmount());
    }
}
