package com.foliopro.api.etf;

import com.foliopro.api.common.config.CacheConfig;
import com.foliopro.api.etf.EtfCatalogDtos.CatalogResponse;
import com.foliopro.api.etf.EtfCatalogDtos.CategoryResponse;
import com.foliopro.api.etf.EtfCatalogDtos.EtfImportResponse;
import com.foliopro.api.etf.EtfCatalogDtos.EtfResponse;
import com.foliopro.api.watchlist.WatchlistMarket;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

/** The ETF page's CSV files: a column per ETF type, exported and imported. */
@Service
public class EtfCsvService {
    private static final String SYMBOL_PATTERN = EtfCatalogDtos.SYMBOL_PATTERN;

    private final EtfCatalogService catalogService;
    private final EtfCategoryRepository categories;
    private final EtfRepository etfs;
    private final EtfMemberRepository members;
    private final EtfCatalogWriter writer;

    public EtfCsvService(EtfCatalogService catalogService, EtfCategoryRepository categories, EtfRepository etfs,
            EtfMemberRepository members, EtfCatalogWriter writer) {
        this.catalogService = catalogService;
        this.categories = categories;
        this.etfs = etfs;
        this.members = members;
        this.writer = writer;
    }

    /**
     * Column per ETF type: the first row holds the type names and each column lists that type's symbols in its order
     * (the layout of the owner's "ETFs by Type" files, and of the watchlist CSV). Only types are written.
     */
    @Transactional(readOnly = true)
    public String exportCsv(String market) {
        String m = WatchlistMarket.normalize(market);
        CatalogResponse catalog = catalogService.catalog(m, 0);
        Map<Long, EtfResponse> byId = catalog.etfs().stream().collect(Collectors.toMap(EtfResponse::id, e -> e));
        List<CategoryResponse> types = catalog.categories().stream()
                .filter(group -> EtfCategoryEntity.TYPE.equals(group.kind())).toList();
        StringBuilder csv = new StringBuilder(EtfCsvText.row(types.stream().map(CategoryResponse::name).toArray(String[]::new)));
        int rows = types.stream().mapToInt(group -> group.etfIds().size()).max().orElse(0);
        for (int index = 0; index < rows; index++) {
            final int at = index;
            csv.append(EtfCsvText.row(types.stream()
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
        List<List<String>> rows = EtfCsvText.parseCsv(text);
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
                group = writer.createCategory(market, kind, name, description);
                groups.put(key, group);
                categoriesAdded++;
            }
            return group;
        }

        /** Puts the symbol (already upper case) in the group, creating the ETF when the market has none. */
        void place(EtfCategoryEntity group, String symbol, String name, String notes) {
            Optional<EtfEntity> existing = etfs.findByMarketAndSymbol(market, symbol);
            EtfEntity etf = existing.orElseGet(() -> etfs.save(new EtfEntity(market, symbol, EtfCsvText.limit(name, 200), EtfCsvText.limit(notes, 1000))));
            if (existing.isEmpty()) {
                etfsAdded++;
            }
            if (members.findByCategoryIdAndEtfId(group.getId(), etf.getId()).isEmpty()) {
                writer.addToCategory(group, etf);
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
                String symbol = EtfCsvText.cell(row, column).toUpperCase(Locale.ROOT);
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
            String kind = EtfCsvText.cell(row, kindAt).toUpperCase(Locale.ROOT);
            String group = EtfCsvText.cell(row, groupAt);
            String symbol = EtfCsvText.cell(row, symbolAt).toUpperCase(Locale.ROOT);
            boolean badSymbol = !symbol.isEmpty() && !symbol.matches(SYMBOL_PATTERN);
            if (!(kind.equals(EtfCategoryEntity.TYPE) || kind.equals(EtfCategoryEntity.SECTOR)) || group.isEmpty()
                    || group.length() > 100 || badSymbol) {
                work.skipped++;
                continue;
            }
            EtfCategoryEntity category = work.group(kind, group, EtfCatalogService.blankToNull(EtfCsvText.cell(row, descriptionAt)));
            if (!symbol.isEmpty()) {
                work.place(category, symbol, EtfCatalogService.blankToNull(EtfCsvText.cell(row, nameAt)), EtfCatalogService.blankToNull(EtfCsvText.cell(row, notesAt)));
            }
        }
    }
}
