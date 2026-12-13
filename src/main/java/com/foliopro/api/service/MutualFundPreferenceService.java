package com.foliopro.api.service;

import com.foliopro.api.dto.MutualFundPreferenceDtos.MutualFundPreferencesResponse;
import com.foliopro.api.model.MutualFundFavoriteEntity;
import com.foliopro.api.model.MutualFundOrderEntity;
import com.foliopro.api.repository.MutualFundFavoriteRepository;
import com.foliopro.api.repository.MutualFundOrderRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.IntStream;

/**
 * Each user's favorite mutual funds and categories, and own order of them. The funds belong to folio-market-feed-svc,
 * so keys are stored as given.
 */
@Service
public class MutualFundPreferenceService {
    private final MutualFundFavoriteRepository favoriteRepository;
    private final MutualFundOrderRepository orderRepository;

    public MutualFundPreferenceService(MutualFundFavoriteRepository favoriteRepository,
                                       MutualFundOrderRepository orderRepository) {
        this.favoriteRepository = favoriteRepository;
        this.orderRepository = orderRepository;
    }

    @Transactional(readOnly = true)
    public MutualFundPreferencesResponse getPreferences(Long userId) {
        List<String> funds = new ArrayList<>();
        List<String> categories = new ArrayList<>();
        for (MutualFundFavoriteEntity favorite : favoriteRepository.findByUserIdOrderByItemKeyAsc(userId)) {
            (MutualFundFavoriteEntity.FUND.equals(favorite.getItemKind()) ? funds : categories).add(favorite.getItemKey());
        }
        List<String> categoryOrder = new ArrayList<>();
        Map<String, List<String>> fundOrders = new LinkedHashMap<>();
        for (MutualFundOrderEntity entry : orderRepository.findByUserIdOrderByScopeAscSortOrderAsc(userId)) {
            if (MutualFundOrderEntity.CATEGORIES.equals(entry.getScope())) {
                categoryOrder.add(entry.getItemKey());
            } else {
                fundOrders.computeIfAbsent(entry.getScope(), scope -> new ArrayList<>()).add(entry.getItemKey());
            }
        }
        return new MutualFundPreferencesResponse(userId, funds, categories, categoryOrder, fundOrders);
    }

    /** Repeating a request changes nothing. */
    @Transactional
    public void setFavorite(Long userId, String itemKind, String itemKey, boolean isFavorite) {
        if (!isFavorite) {
            favoriteRepository.deleteByUserIdAndItemKindAndItemKey(userId, itemKind, itemKey);
        } else if (!favoriteRepository.existsByUserIdAndItemKindAndItemKey(userId, itemKind, itemKey)) {
            favoriteRepository.save(new MutualFundFavoriteEntity(userId, itemKind, itemKey));
        }
    }

    /** Replaces the order of the categories. */
    @Transactional
    public MutualFundPreferencesResponse replaceCategoryOrder(Long userId, List<String> categoryKeys) {
        replaceOrder(userId, MutualFundOrderEntity.CATEGORIES, categoryKeys);
        return getPreferences(userId);
    }

    /** Replaces the order of the funds in one category. */
    @Transactional
    public MutualFundPreferencesResponse replaceFundOrder(Long userId, String categoryKey, List<String> schemeCodes) {
        replaceOrder(userId, categoryKey, schemeCodes);
        return getPreferences(userId);
    }

    private void replaceOrder(Long userId, String scope, List<String> keys) {
        if (new HashSet<>(keys).size() != keys.size()) {
            throw new IllegalArgumentException("The order must not repeat an item");
        }
        orderRepository.deleteAllByUserIdAndScope(userId, scope);
        orderRepository.saveAll(IntStream.range(0, keys.size())
                .mapToObj(index -> new MutualFundOrderEntity(userId, scope, keys.get(index), index + 1))
                .toList());
    }
}
