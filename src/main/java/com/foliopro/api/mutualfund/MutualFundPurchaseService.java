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

/** What each user put into mutual funds, purchase by purchase. The funds and their NAV are read elsewhere. */
@Service
public class MutualFundPurchaseService {
    private final MutualFundPurchaseRepository mutualFundPurchaseRepository;

    public MutualFundPurchaseService(MutualFundPurchaseRepository mutualFundPurchaseRepository) {
        this.mutualFundPurchaseRepository = mutualFundPurchaseRepository;
    }

    @Transactional(readOnly = true)
    public List<MutualFundPurchaseResponse> listPurchases(Long userId) {
        return mutualFundPurchaseRepository.findByUserIdOrderByPurchaseDateDescIdDesc(userId).stream()
                .map(MutualFundPurchaseService::toResponse)
                .toList();
    }

    @Transactional
    public MutualFundPurchaseResponse createPurchase(Long userId, MutualFundPurchaseRequest request) {
        requireNotInFuture(request.purchaseDate());
        MutualFundPurchaseEntity purchase =
                new MutualFundPurchaseEntity(userId, request.schemeCode(), request.fundName().trim());
        purchase.change(request.planType(), request.purchaseDate(), request.amount(), request.units());
        return toResponse(mutualFundPurchaseRepository.save(purchase));
    }

    @Transactional
    public MutualFundPurchaseResponse updatePurchase(Long userId, Long id, MutualFundPurchaseChangeRequest request) {
        requireNotInFuture(request.purchaseDate());
        MutualFundPurchaseEntity purchase = findPurchase(userId, id);
        purchase.change(request.planType(), request.purchaseDate(), request.amount(), request.units());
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

    /** The user's day can be one ahead of the server's (UTC), so that one is allowed. */
    private static void requireNotInFuture(LocalDate purchaseDate) {
        if (purchaseDate.isAfter(LocalDate.now(ZoneOffset.UTC).plusDays(1))) {
            throw new IllegalArgumentException("The purchase date must not be in the future");
        }
    }

    private static MutualFundPurchaseResponse toResponse(MutualFundPurchaseEntity purchase) {
        return new MutualFundPurchaseResponse(purchase.getId(), purchase.getUserId(), purchase.getSchemeCode(),
                purchase.getFundName(), purchase.getPlanType(), purchase.getPurchaseDate(), purchase.getAmount(),
                purchase.getUnits());
    }
}
