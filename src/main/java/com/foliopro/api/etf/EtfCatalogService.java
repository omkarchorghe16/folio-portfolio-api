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
 * favorite ETFs and groups. The groups, ETFs and their order are shared by all users; favorites are per user.
 */
@Service
public class EtfCatalogService {
    private final EtfCategoryRepository categories;
    private final EtfRepository etfs;
    private final EtfMemberRepository members;
    private final FavoriteEtfRepository favorites;
    private final FavoriteEtfCategoryRepository categoryFavorites;
    private final EtfSharedCatalog sharedCatalog;

    public EtfCatalogService(EtfCategoryRepository categories, EtfRepository etfs, EtfMemberRepository members,
                             FavoriteEtfRepository favorites, FavoriteEtfCategoryRepository categoryFavorites,
                             EtfSharedCatalog sharedCatalog) {
        this.categories = categories;
        this.etfs = etfs;
        this.members = members;
        this.favorites = favorites;
        this.categoryFavorites = categoryFavorites;
        this.sharedCatalog = sharedCatalog;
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
        return toResponse(createCategory(m, kind, name, blankToNull(request.description())), List.of(), false);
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
            addToCategory(category(m, categoryId), etf);
        }
        return new EtfResponse(etf.getId(), etf.getSymbol(), etf.getName(), etf.getNotes(),
                favorites.existsByUserIdAndEtfId(userId, etf.getId()));
    }

    @CacheEvict(value = CacheConfig.ETF_CATALOG, allEntries = true)
    @Transactional
    public void addMembership(String market, long categoryId, long etfId) {
        String m = WatchlistMarket.normalize(market);
        addToCategory(category(m, categoryId), etf(m, etfId));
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

    // ---- CSV ----------------------------------------------------------------------------------------------

    /**
     * Column per ETF type: the first row holds the type names and each column lists that type's symbols in its order
     * (the layout of the owner's "ETFs by Type" files, and of the watchlist CSV). Only types are written.
     */
    @Transactional(readOnly = true)
    public String exportCsv(String market) {
        String m = WatchlistMarket.normalize(market);
        CatalogResponse catalog = catalog(m, 0);
        Map<Long, EtfResponse> byId = catalog.etfs().stream().collect(Collectors.toMap(EtfResponse::id, e -> e));
        List<CategoryResponse> types = catalog.categories().stream()
                .filter(group -> EtfCategoryEntity.TYPE.equals(group.kind())).toList();
        StringBuilder csv = new StringBuilder(row(types.stream().map(CategoryResponse::name).toArray(String[]::new)));
        int rows = types.stream().mapToInt(group -> group.etfIds().size()).max().orElse(0);
        for (int index = 0; index < rows; index++) {
            final int at = index;
            csv.append(row(types.stream()
                    .map(group -> at < group.etfIds().size() ? byId.get(group.etfIds().get(at)).symbol() : "")
                    .toArray(String[]::new)));
        }
        return csv.toString();
    }

    /**
     * Only adds: new types, new ETFs and ETFs in new types; nothing is removed or renamed. Reads the column layout of
     * {@link #exportCsv} (type names in the first row, symbols below) and also rows with the columns kind, group and
     * symbol (description, name and notes optional). Whatever cannot be read is counted as skipped.
     */
    @CacheEvict(value = CacheConfig.ETF_CATALOG, allEntries = true)
    @Transactional
    public EtfImportResponse importCsv(String market, String text) {
        String m = WatchlistMarket.normalize(market);
        List<List<String>> rows = parseCsv(text);
        if (rows.isEmpty()) {
            throw new IllegalArgumentException("The CSV file is empty.");
        }
        List<String> header = rows.get(0).stream().map(h -> h.trim().toLowerCase(Locale.ROOT)).toList();
        Import work = new Import(m);
        if (header.contains("kind") && header.contains("group") && header.contains("symbol")) {
            importRows(work, rows, header);
        } else if (header.stream().anyMatch(name -> !name.isEmpty())) {
            importColumns(work, rows);
        } else {
            throw new IllegalArgumentException("The first row must hold the ETF type names.");
        }
        return new EtfImportResponse(m, work.categoriesAdded, work.etfsAdded, work.membershipsAdded, work.skipped);
    }

    /** Counts of one import, and the groups of the market by kind and lower-case name. */
    private final class Import {
        final String market;
        final Map<String, EtfCategoryEntity> groups = new HashMap<>();
        int categoriesAdded, etfsAdded, membershipsAdded, skipped;

        Import(String market) {
            this.market = market;
            for (EtfCategoryEntity c : categories.findByMarketOrderByKindDescSortOrderAscNameAsc(market)) {
                groups.put(c.getKind() + "|" + c.getName().toLowerCase(Locale.ROOT), c);
            }
        }

        EtfCategoryEntity group(String kind, String name, String description) {
            String key = kind + "|" + name.toLowerCase(Locale.ROOT);
            EtfCategoryEntity group = groups.get(key);
            if (group == null) {
                group = createCategory(market, kind, name, description);
                groups.put(key, group);
                categoriesAdded++;
            }
            return group;
        }

        /** Puts the symbol (already upper case) in the group, creating the ETF when the market has none. */
        void place(EtfCategoryEntity group, String symbol, String name, String notes) {
            Optional<EtfEntity> existing = etfs.findByMarketAndSymbol(market, symbol);
            EtfEntity etf = existing.orElseGet(() -> etfs.save(new EtfEntity(market, symbol, limit(name, 200), limit(notes, 1000))));
            if (existing.isEmpty()) {
                etfsAdded++;
            }
            if (members.findByCategoryIdAndEtfId(group.getId(), etf.getId()).isEmpty()) {
                addToCategory(group, etf);
                membershipsAdded++;
            }
        }
    }

    private void importColumns(Import work, List<List<String>> rows) {
        List<String> header = rows.get(0);
        for (int column = 0; column < header.size(); column++) {
            String name = header.get(column).trim();
            boolean usable = !name.isEmpty() && name.length() <= 100;
            EtfCategoryEntity group = usable ? work.group(EtfCategoryEntity.TYPE, name, null) : null;
            for (List<String> row : rows.subList(1, rows.size())) {
                String symbol = cell(row, column).toUpperCase(Locale.ROOT);
                if (symbol.isEmpty()) {
                    continue;
                }
                if (group == null || !symbol.matches(SYMBOL_PATTERN)) {
                    work.skipped++;
                } else {
                    work.place(group, symbol, null, null);
                }
            }
        }
    }

    private void importRows(Import work, List<List<String>> rows, List<String> header) {
        int kindAt = header.indexOf("kind"), groupAt = header.indexOf("group"), symbolAt = header.indexOf("symbol");
        int descriptionAt = header.indexOf("description"), nameAt = header.indexOf("name"), notesAt = header.indexOf("notes");
        for (List<String> row : rows.subList(1, rows.size())) {
            if (row.stream().allMatch(String::isBlank)) {
                continue;
            }
            String kind = cell(row, kindAt).toUpperCase(Locale.ROOT);
            String group = cell(row, groupAt);
            String symbol = cell(row, symbolAt).toUpperCase(Locale.ROOT);
            boolean badSymbol = !symbol.isEmpty() && !symbol.matches(SYMBOL_PATTERN);
            if (!(kind.equals(EtfCategoryEntity.TYPE) || kind.equals(EtfCategoryEntity.SECTOR)) || group.isEmpty()
                    || group.length() > 100 || badSymbol) {
                work.skipped++;
                continue;
            }
            EtfCategoryEntity category = work.group(kind, group, blankToNull(cell(row, descriptionAt)));
            if (!symbol.isEmpty()) {
                work.place(category, symbol, blankToNull(cell(row, nameAt)), blankToNull(cell(row, notesAt)));
            }
        }
    }

    // ---- helpers ------------------------------------------------------------------------------------------

    private EtfCategoryEntity createCategory(String market, String kind, String name, String description) {
        return categories.save(new EtfCategoryEntity(market, kind, name, description,
                categories.findMaxSortOrder(market, kind) + 1));
    }

    private void addToCategory(EtfCategoryEntity category, EtfEntity etf) {
        if (members.findByCategoryIdAndEtfId(category.getId(), etf.getId()).isEmpty()) {
            members.save(new EtfMemberEntity(category.getId(), etf.getId(), members.findMaxSortOrder(category.getId()) + 1));
        }
    }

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

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    private static String limit(String value, int max) {
        return value == null || value.length() <= max ? value : value.substring(0, max);
    }

    private static String cell(List<String> row, int index) {
        return index < 0 || index >= row.size() ? "" : row.get(index).trim();
    }

    private static String row(String... cells) {
        return Arrays.stream(cells).map(EtfCatalogService::quote).collect(Collectors.joining(",")) + "\r\n";
    }

    private static String quote(String value) {
        if (value == null) {
            return "";
        }
        // A cell starting with = + - @ would run as a formula in a spreadsheet, so a space is put in front of it.
        String safe = !value.isEmpty() && "=+-@".indexOf(value.charAt(0)) >= 0 ? " " + value : value;
        return safe.contains(",") || safe.contains("\"") || safe.contains("\n") || safe.contains("\r")
                ? "\"" + safe.replace("\"", "\"\"") + "\"" : safe;
    }

    /** Reads comma separated text with "quoted, cells" and "" for a quote inside one. */
    static List<List<String>> parseCsv(String text) {
        List<List<String>> rows = new ArrayList<>();
        List<String> row = new ArrayList<>();
        StringBuilder cell = new StringBuilder();
        boolean quoted = false;
        String input = text.startsWith("﻿") ? text.substring(1) : text;
        for (int i = 0; i < input.length(); i++) {
            char c = input.charAt(i);
            if (quoted) {
                if (c == '"' && i + 1 < input.length() && input.charAt(i + 1) == '"') {
                    cell.append('"');
                    i++;
                } else if (c == '"') {
                    quoted = false;
                } else {
                    cell.append(c);
                }
            } else if (c == '"') {
                quoted = true;
            } else if (c == ',') {
                row.add(cell.toString());
                cell.setLength(0);
            } else if (c == '\n' || c == '\r') {
                if (c == '\r' && i + 1 < input.length() && input.charAt(i + 1) == '\n') {
                    i++;
                }
                row.add(cell.toString());
                cell.setLength(0);
                rows.add(row);
                row = new ArrayList<>();
            } else {
                cell.append(c);
            }
        }
        if (cell.length() > 0 || !row.isEmpty()) {
            row.add(cell.toString());
            rows.add(row);
        }
        return rows;
    }

    private static final String SYMBOL_PATTERN = com.foliopro.api.etf.EtfCatalogDtos.SYMBOL_PATTERN;
}
