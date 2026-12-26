package com.foliopro.api.etf;

import com.foliopro.api.common.config.CacheConfig;
import com.foliopro.api.watchlist.WatchlistMarket;
import com.foliopro.api.etf.EtfCatalogDtos.*;
import org.springframework.http.HttpStatus;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.*;
import java.util.stream.Collectors;

/**
 * The ETF page: groups (types such as Large cap, and sectors) per market, the ETFs in them in the user's order, and
 * favorite ETFs and groups (its CSV files: EtfCsvService). The groups, ETFs and their order are shared by all users; favorites are per user.
 */
@Service
public class EtfCatalogService {
    private final EtfCategoryRepository categories;
    private final EtfRepository etfs;
    private final EtfMemberRepository members;
    private final FavoriteEtfRepository favorites;
    private final FavoriteEtfCategoryRepository categoryFavorites;
    private final EtfSharedCatalog sharedCatalog;
    private final EtfCatalogWriter writer;

    public EtfCatalogService(EtfCategoryRepository categories, EtfRepository etfs, EtfMemberRepository members,
                             FavoriteEtfRepository favorites, FavoriteEtfCategoryRepository categoryFavorites,
                             EtfSharedCatalog sharedCatalog, EtfCatalogWriter writer) {
        this.categories = categories;
        this.etfs = etfs;
        this.members = members;
        this.favorites = favorites;
        this.categoryFavorites = categoryFavorites;
        this.sharedCatalog = sharedCatalog;
        this.writer = writer;
    }

    /** The shared catalog (cached, see EtfSharedCatalog) with this user's favorites marked. */
    @Transactional(readOnly = true)
    public CatalogResponse catalog(String market, long userId) {
        String m = WatchlistMarket.normalize(market);
        EtfSharedCatalog.Snapshot shared = sharedCatalog.load(m);
        Set<Long> favoriteIds = new HashSet<>(favorites.findEtfIdsByUserIdAndMarket(userId, m));
        Set<Long> favoriteCategoryIds = new HashSet<>(categoryFavorites.findCategoryIdsByUserIdAndMarket(userId, m));
        return new CatalogResponse(m,
                shared.groups().stream().map(g -> new CategoryResponse(g.id(), g.kind(), g.name(), g.description(),
                        g.sortOrder(), g.etfIds(), favoriteCategoryIds.contains(g.id()))).toList(),
                shared.etfs().stream().map(e -> new EtfResponse(e.id(), e.symbol(), e.name(), e.notes(),
                        favoriteIds.contains(e.id()))).toList());
    }

    @CacheEvict(value = CacheConfig.ETF_CATALOG, allEntries = true)
    @Transactional
    public CategoryResponse addCategory(String market, CategoryRequest request) {
        String m = WatchlistMarket.normalize(market);
        String kind = request.kind().toUpperCase(Locale.ROOT);
        String name = request.name().trim();
        boolean exists = categories.findByMarketOrderByKindDescSortOrderAscNameAsc(m).stream()
                .anyMatch(c -> c.getKind().equals(kind) && c.getName().equalsIgnoreCase(name));
        if (exists) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "There is already a group called " + name + ".");
        }
        return toResponse(writer.createCategory(m, kind, name, blankToNull(request.description())), List.of(), false);
    }

    @CacheEvict(value = CacheConfig.ETF_CATALOG, allEntries = true)
    @Transactional
    public void deleteCategory(String market, long categoryId) {
        // The database removes the group's places with it (ON DELETE CASCADE); the ETFs themselves stay.
        categories.delete(category(market, categoryId));
    }

    @CacheEvict(value = CacheConfig.ETF_CATALOG, allEntries = true)
    @Transactional
    public void replaceCategoryOrder(String market, CategoryOrderRequest request) {
        String m = WatchlistMarket.normalize(market);
        String kind = request.kind().toUpperCase(Locale.ROOT);
        List<EtfCategoryEntity> current = categories.findByMarketOrderByKindDescSortOrderAscNameAsc(m).stream()
                .filter(c -> c.getKind().equals(kind)).toList();
        requireSameIds(current.stream().map(EtfCategoryEntity::getId).toList(), request.categoryIds(), "groups");
        Map<Long, EtfCategoryEntity> byId = current.stream().collect(Collectors.toMap(EtfCategoryEntity::getId, c -> c));
        int place = 1;
        List<EtfCategoryEntity> reordered = new ArrayList<>();
        for (Long id : request.categoryIds()) {
            EtfCategoryEntity group = byId.get(id);
            group.setSortOrder(place++);
            reordered.add(group);
        }
        categories.saveAll(reordered);
    }

    @CacheEvict(value = CacheConfig.ETF_CATALOG, allEntries = true)
    @Transactional
    public EtfResponse addEtf(String market, EtfRequest request, long userId) {
        String m = WatchlistMarket.normalize(market);
        String symbol = request.symbol().trim().toUpperCase(Locale.ROOT);
        EtfEntity etf = etfs.findByMarketAndSymbol(m, symbol).orElseGet(
                () -> etfs.save(new EtfEntity(m, symbol, blankToNull(request.name()), blankToNull(request.notes()))));
        if (etf.getName() == null && blankToNull(request.name()) != null) {
            etf.setName(request.name().trim());
        }
        for (Long categoryId : new LinkedHashSet<>(request.categoryIds())) {
            writer.addToCategory(category(m, categoryId), etf);
        }
        return new EtfResponse(etf.getId(), etf.getSymbol(), etf.getName(), etf.getNotes(),
                favorites.existsByUserIdAndEtfId(userId, etf.getId()));
    }

    @CacheEvict(value = CacheConfig.ETF_CATALOG, allEntries = true)
    @Transactional
    public void addMembership(String market, long categoryId, long etfId) {
        String m = WatchlistMarket.normalize(market);
        writer.addToCategory(category(m, categoryId), etf(m, etfId));
    }

    @CacheEvict(value = CacheConfig.ETF_CATALOG, allEntries = true)
    @Transactional
    public void removeMembership(String market, long categoryId, long etfId) {
        String m = WatchlistMarket.normalize(market);
        category(m, categoryId);
        members.findByCategoryIdAndEtfId(categoryId, etfId).ifPresent(member -> {
            members.delete(member);
            members.flush();
            renumber(categoryId, null);
        });
    }

    @CacheEvict(value = CacheConfig.ETF_CATALOG, allEntries = true)
    @Transactional
    public void deleteEtf(String market, long etfId) {
        etfs.delete(etf(WatchlistMarket.normalize(market), etfId));
    }

    @CacheEvict(value = CacheConfig.ETF_CATALOG, allEntries = true)
    @Transactional
    public void replaceEtfOrder(String market, long categoryId, List<Long> etfIds) {
        category(market, categoryId);
        List<EtfMemberEntity> current = members.findByCategoryIdOrderBySortOrderAsc(categoryId);
        requireSameIds(current.stream().map(EtfMemberEntity::getEtfId).toList(), etfIds, "ETFs");
        renumber(categoryId, etfIds);
    }

    @Transactional
    public void setFavorite(long userId, String market, long etfId, boolean favorite) {
        etf(WatchlistMarket.normalize(market), etfId);
        boolean present = favorites.existsByUserIdAndEtfId(userId, etfId);
        if (favorite && !present) {
            favorites.save(new FavoriteEtfEntity(userId, etfId));
        } else if (!favorite && present) {
            favorites.deleteByUserIdAndEtfId(userId, etfId);
        }
    }

    @Transactional
    public void setCategoryFavorite(long userId, String market, long categoryId, boolean favorite) {
        category(market, categoryId);
        boolean present = categoryFavorites.existsByUserIdAndCategoryId(userId, categoryId);
        if (favorite && !present) {
            categoryFavorites.save(new FavoriteEtfCategoryEntity(userId, categoryId));
        } else if (!favorite && present) {
            categoryFavorites.deleteByUserIdAndCategoryId(userId, categoryId);
        }
    }

    // ---- helpers ------------------------------------------------------------------------------------------

    /** Numbers a group's ETFs 1, 2, 3…, in the given order or, when null, in their current order. */
    private void renumber(long categoryId, List<Long> order) {
        List<EtfMemberEntity> current = members.findByCategoryIdOrderBySortOrderAsc(categoryId);
        if (order != null) {
            Map<Long, EtfMemberEntity> byEtf = current.stream().collect(Collectors.toMap(EtfMemberEntity::getEtfId, x -> x));
            current = order.stream().map(byEtf::get).toList();
        }
        int place = 1;
        for (EtfMemberEntity member : current) {
            member.setSortOrder(place++);
        }
        members.saveAll(current);
    }

    private EtfCategoryEntity category(String market, long id) {
        String m = WatchlistMarket.normalize(market);
        return categories.findById(id).filter(c -> c.getMarket().equals(m))
                .orElseThrow(() -> new NoSuchElementException("Group " + id + " was not found in " + m + "."));
    }

    private EtfEntity etf(String market, long id) {
        return etfs.findById(id).filter(e -> e.getMarket().equals(market))
                .orElseThrow(() -> new NoSuchElementException("ETF " + id + " was not found in " + market + "."));
    }

    private static void requireSameIds(List<Long> current, List<Long> requested, String what) {
        if (requested.size() != new HashSet<>(requested).size() || !new HashSet<>(current).equals(new HashSet<>(requested))) {
            throw new IllegalArgumentException("The new order must list each of the " + current.size() + " " + what
                    + " once. Reload the page and try again.");
        }
    }

    private static CategoryResponse toResponse(EtfCategoryEntity c, List<Long> etfIds, boolean favorite) {
        return new CategoryResponse(c.getId(), c.getKind(), c.getName(), c.getDescription(), c.getSortOrder(), etfIds,
                favorite);
    }

    static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
