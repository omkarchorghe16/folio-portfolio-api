package com.foliopro.api.service;

import com.foliopro.api.dto.CryptoCatalogDtos.*;
import com.foliopro.api.model.CryptoCategoryEntity;
import com.foliopro.api.model.CryptoCoinEntity;
import com.foliopro.api.model.CryptoMemberEntity;
import com.foliopro.api.repository.CryptoCategoryRepository;
import com.foliopro.api.repository.CryptoCoinRepository;
import com.foliopro.api.repository.CryptoMemberRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.*;
import java.util.stream.Collectors;

/**
 * The Crypto page (US only): the user's groups of coins (Layer 1, DeFi…), the coins in them in the user's order, and
 * favorite groups and coins. Everything belongs to one user; another user's ids are reported as not found.
 */
@Service
public class CryptoCatalogService {
    private final CryptoCategoryRepository categories;
    private final CryptoCoinRepository coins;
    private final CryptoMemberRepository members;

    public CryptoCatalogService(CryptoCategoryRepository categories, CryptoCoinRepository coins,
                                CryptoMemberRepository members) {
        this.categories = categories;
        this.coins = coins;
        this.members = members;
    }

    @Transactional(readOnly = true)
    public CatalogResponse catalog(long userId) {
        List<CryptoCategoryEntity> groups = categories.findByUserIdOrderBySortOrderAscNameAsc(userId);
        Map<Long, List<Long>> idsByCategory = new HashMap<>();
        if (!groups.isEmpty()) {
            members.findByCategoryIdInOrderBySortOrderAsc(groups.stream().map(CryptoCategoryEntity::getId).toList())
                    .forEach(member -> idsByCategory.computeIfAbsent(member.getCategoryId(), k -> new ArrayList<>())
                            .add(member.getCoinId()));
        }
        return new CatalogResponse(
                groups.stream().map(g -> toResponse(g, idsByCategory.getOrDefault(g.getId(), List.of()))).toList(),
                coins.findByUserIdOrderBySymbolAsc(userId).stream().map(CryptoCatalogService::toResponse).toList());
    }

    @Transactional
    public CategoryResponse addCategory(long userId, CategoryRequest request) {
        String name = request.name().trim();
        boolean exists = categories.findByUserIdOrderBySortOrderAscNameAsc(userId).stream()
                .anyMatch(c -> c.getName().equalsIgnoreCase(name));
        if (exists) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "There is already a group called " + name + ".");
        }
        CryptoCategoryEntity saved = categories.save(new CryptoCategoryEntity(userId, name,
                blankToNull(request.description()), categories.findMaxSortOrder(userId) + 1));
        return toResponse(saved, List.of());
    }

    @Transactional
    public void deleteCategory(long userId, long categoryId) {
        // The database removes the group's places with it (ON DELETE CASCADE); the coins themselves stay.
        categories.delete(category(userId, categoryId));
    }

    @Transactional
    public void replaceCategoryOrder(long userId, List<Long> categoryIds) {
        List<CryptoCategoryEntity> current = categories.findByUserIdOrderBySortOrderAscNameAsc(userId);
        requireSameIds(current.stream().map(CryptoCategoryEntity::getId).toList(), categoryIds, "groups");
        Map<Long, CryptoCategoryEntity> byId = current.stream().collect(Collectors.toMap(CryptoCategoryEntity::getId, c -> c));
        int place = 1;
        List<CryptoCategoryEntity> reordered = new ArrayList<>();
        for (Long id : categoryIds) {
            CryptoCategoryEntity group = byId.get(id);
            group.setSortOrder(place++);
            reordered.add(group);
        }
        categories.saveAll(reordered);
    }

    @Transactional
    public CoinResponse addCoin(long userId, CoinRequest request) {
        String symbol = request.symbol().trim().toUpperCase(Locale.ROOT);
        Set<Long> categoryIds = new LinkedHashSet<>(request.categoryIds());
        List<CryptoCategoryEntity> groups = categoryIds.stream().map(id -> category(userId, id)).toList();
        CryptoCoinEntity coin = coins.findByUserIdAndSymbol(userId, symbol).orElseGet(() -> coins.save(
                new CryptoCoinEntity(userId, symbol, blankToNull(request.name()), blankToNull(request.notes()))));
        if (coin.getName() == null && blankToNull(request.name()) != null) {
            coin.setName(request.name().trim());
        }
        groups.forEach(group -> addToCategory(group, coin));
        return toResponse(coin);
    }

    @Transactional
    public void deleteCoin(long userId, long coinId) {
        coins.delete(coin(userId, coinId));
    }

    @Transactional
    public void addMembership(long userId, long categoryId, long coinId) {
        addToCategory(category(userId, categoryId), coin(userId, coinId));
    }

    @Transactional
    public void removeMembership(long userId, long categoryId, long coinId) {
        category(userId, categoryId);
        members.findByCategoryIdAndCoinId(categoryId, coinId).ifPresent(member -> {
            members.delete(member);
            members.flush();
            renumber(categoryId, null);
        });
    }

    @Transactional
    public void replaceCoinOrder(long userId, long categoryId, List<Long> coinIds) {
        category(userId, categoryId);
        List<CryptoMemberEntity> current = members.findByCategoryIdOrderBySortOrderAsc(categoryId);
        requireSameIds(current.stream().map(CryptoMemberEntity::getCoinId).toList(), coinIds, "coins");
        renumber(categoryId, coinIds);
    }

    @Transactional
    public void setCoinFavorite(long userId, long coinId, boolean favorite) {
        coin(userId, coinId).setFavorite(favorite);
    }

    @Transactional
    public void setCategoryFavorite(long userId, long categoryId, boolean favorite) {
        category(userId, categoryId).setFavorite(favorite);
    }

    private void addToCategory(CryptoCategoryEntity group, CryptoCoinEntity coin) {
        if (members.findByCategoryIdAndCoinId(group.getId(), coin.getId()).isEmpty()) {
            members.save(new CryptoMemberEntity(group.getId(), coin.getId(), members.findMaxSortOrder(group.getId()) + 1));
        }
    }

    /** Numbers a group's coins 1, 2, 3…, in the given order or, when null, in their current order. */
    private void renumber(long categoryId, List<Long> order) {
        List<CryptoMemberEntity> current = members.findByCategoryIdOrderBySortOrderAsc(categoryId);
        if (order != null) {
            Map<Long, CryptoMemberEntity> byCoin = current.stream().collect(Collectors.toMap(CryptoMemberEntity::getCoinId, x -> x));
            current = order.stream().map(byCoin::get).toList();
        }
        int place = 1;
        for (CryptoMemberEntity member : current) {
            member.setSortOrder(place++);
        }
        members.saveAll(current);
    }

    private CryptoCategoryEntity category(long userId, long id) {
        return categories.findByIdAndUserId(id, userId)
                .orElseThrow(() -> new NoSuchElementException("Group " + id + " was not found."));
    }

    private CryptoCoinEntity coin(long userId, long id) {
        return coins.findByIdAndUserId(id, userId)
                .orElseThrow(() -> new NoSuchElementException("Coin " + id + " was not found."));
    }

    private static void requireSameIds(List<Long> current, List<Long> requested, String what) {
        if (requested.size() != new HashSet<>(requested).size() || !new HashSet<>(current).equals(new HashSet<>(requested))) {
            throw new IllegalArgumentException("The new order must list each of the " + current.size() + " " + what
                    + " once. Reload the page and try again.");
        }
    }

    private static CategoryResponse toResponse(CryptoCategoryEntity c, List<Long> coinIds) {
        return new CategoryResponse(c.getId(), c.getName(), c.getDescription(), c.getSortOrder(), coinIds, c.isFavorite());
    }

    private static CoinResponse toResponse(CryptoCoinEntity c) {
        return new CoinResponse(c.getId(), c.getSymbol(), c.getName(), c.getNotes(), c.isFavorite());
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
