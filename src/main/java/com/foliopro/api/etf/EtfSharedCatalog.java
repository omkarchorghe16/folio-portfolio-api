package com.foliopro.api.etf;

import com.foliopro.api.common.config.CacheConfig;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * The part of the ETF catalog that is the same for every user: the types, the ETFs and the places of ETFs in types.
 * It is read for every opening of the ETF page and changes only when someone edits the catalog, so it is cached per
 * market; {@code EtfCatalogService} drops it in every method that writes these tables. Favorites differ per user and
 * are never cached here. Lives in its own bean because Spring caches calls that come from another bean.
 */
@Component
class EtfSharedCatalog {

    /** One ETF type with its ETFs in order. */
    record Group(Long id, String kind, String name, String description, int sortOrder, List<Long> etfIds) {
    }

    /** One ETF. */
    record Etf(Long id, String symbol, String name, String notes) {
    }

    record Snapshot(List<Group> groups, List<Etf> etfs) {
    }

    private final EtfCategoryRepository categories;
    private final EtfRepository etfs;
    private final EtfMemberRepository members;

    EtfSharedCatalog(EtfCategoryRepository categories, EtfRepository etfs, EtfMemberRepository members) {
        this.categories = categories;
        this.etfs = etfs;
        this.members = members;
    }

    /** The catalog of a normalized market (US or INDIA). */
    @Cacheable(value = CacheConfig.ETF_CATALOG, key = "#market")
    @Transactional(readOnly = true)
    Snapshot load(String market) {
        List<EtfCategoryEntity> groups = categories.findByMarketOrderByKindDescSortOrderAscNameAsc(market);
        Map<Long, List<Long>> idsByCategory = new HashMap<>();
        if (!groups.isEmpty()) {
            members.findByCategoryIdInOrderBySortOrderAsc(groups.stream().map(EtfCategoryEntity::getId).toList())
                    .forEach(member -> idsByCategory.computeIfAbsent(member.getCategoryId(), k -> new ArrayList<>())
                            .add(member.getEtfId()));
        }
        return new Snapshot(
                groups.stream().map(g -> new Group(g.getId(), g.getKind(), g.getName(), g.getDescription(),
                        g.getSortOrder(), List.copyOf(idsByCategory.getOrDefault(g.getId(), List.of())))).toList(),
                etfs.findByMarketOrderBySymbolAsc(market).stream()
                        .map(e -> new Etf(e.getId(), e.getSymbol(), e.getName(), e.getNotes())).toList());
    }
}
