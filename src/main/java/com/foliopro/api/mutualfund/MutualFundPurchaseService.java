package com.foliopro.api.mutualfund;

import com.foliopro.api.mutualfund.MutualFundPurchaseDtos.MutualFundPurchaseChangeRequest;
import com.foliopro.api.mutualfund.MutualFundPurchaseDtos.MutualFundPurchaseRequest;
import com.foliopro.api.mutualfund.MutualFundPurchaseDtos.MutualFundPurchaseResponse;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.NoSuchElementException;

/** What each user put into mutual funds: lump sums and SIPs. The funds, their NAV and a SIP's instalments are read elsewhere. */
@Service
public class MutualFundPurchaseService {
    private final MutualFundPurchaseRepository mutualFundPurchaseRepository;

    public MutualFundPurchaseService(MutualFundPurchaseRepository mutualFundPurchaseRepository) {
        this.mutualFundPurchaseRepository = mutualFundPurchaseRepository;
    }

    @Transactional(readOnly = true)
    public List<MutualFundPurchaseResponse> listPurchases(Long userId) {
        return mutualFundPurchaseRepository.findNewestFirst(userId).stream()
                .map(MutualFundPurchaseService::toResponse)
                .toList();
    }

    @Transactional
    public MutualFundPurchaseResponse createPurchase(Long userId, MutualFundPurchaseRequest request) {
        requireConsistent(request.values());
        MutualFundPurchaseEntity purchase =
                new MutualFundPurchaseEntity(userId, request.schemeCode(), request.fundName().trim());
        purchase.change(request.values());
        return toResponse(mutualFundPurchaseRepository.save(purchase));
    }

    @Transactional
    public MutualFundPurchaseResponse updatePurchase(Long userId, Long id, MutualFundPurchaseChangeRequest request) {
        requireConsistent(request);
        MutualFundPurchaseEntity purchase = findPurchase(userId, id);
        purchase.change(request);
        return toResponse(purchase);
    }

    @Transactional
    public void deletePurchase(Long userId, Long id) {
        mutualFundPurchaseRepository.delete(findPurchase(userId, id));
    }

    private MutualFundPurchaseEntity findPurchase(Long userId, Long id) {
        return mutualFundPurchaseRepository.findByIdAndUserId(id, userId)
                .orElseThrow(() -> new NoSuchElementException("Mutual fund purchase not found"));
    }

    private static void requireConsistent(MutualFundPurchaseChangeRequest values) {
        boolean isSip = values.investmentType() == MutualFundInvestmentType.SIP;
        boolean hasTotals = values.amount() != null || values.units() != null;
        requireNotInFuture(values.purchaseDate(), "The purchase date");
        requireNotInFuture(values.sipEndDate(), "The last SIP date");
        requireNotInFuture(values.totalsDate(), "The date of the totals");
        require(isSip || (values.sipAmount() == null && values.sipEndDate() == null && values.totalsDate() == null),
                "Only a SIP has a monthly amount, a last date and a date of its totals");
        require(values.amount() != null || (isSip && values.purchaseDate() != null && values.sipAmount() != null),
                "Give the amount invested, or a SIP's start date and monthly amount");
        require(!isSip || hasTotals == (values.totalsDate() != null),
                "The amount and units of a SIP need the date up to which they count");
        requireNotBefore(values.sipEndDate(), values.purchaseDate(), "The last SIP date");
        requireNotBefore(values.totalsDate(), values.purchaseDate(), "The date of the totals");
    }

    /** The user's day can be one ahead of the server's (UTC), so that one is allowed. */
    private static void requireNotInFuture(LocalDate date, String name) {
        require(date == null || !date.isAfter(LocalDate.now(ZoneOffset.UTC).plusDays(1)),
                name + " must not be in the future");
    }

    private static void requireNotBefore(LocalDate date, LocalDate start, String name) {
        require(date == null || start == null || !date.isBefore(start), name + " must not be before the start");
    }

    private static void require(boolean isValid, String message) {
        if (!isValid) {
            throw new IllegalArgumentException(message);
        }
    }

    private static MutualFundPurchaseResponse toResponse(MutualFundPurchaseEntity purchase) {
        return new MutualFundPurchaseResponse(purchase.getId(), purchase.getUserId(), purchase.getSchemeCode(),
                purchase.getFundName(), purchase.getPlanType(), purchase.getInvestmentType(), purchase.getPurchaseDate(),
                purchase.getAmount(), purchase.getUnits(), purchase.getSipAmount(), purchase.getSipEndDate(),
                purchase.getTotalsDate());
    }
}
