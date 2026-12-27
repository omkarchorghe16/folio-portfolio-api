package com.foliopro.api.watchlist;

import com.foliopro.api.watchlist.WatchlistDtos.WatchlistImportResponse;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.stream.Collectors;

/**
 * Imports column-oriented watchlist CSV files. Imports only ever add: a column whose name matches one
 * of the user's existing watchlists in the same market (ignoring case and surrounding spaces) adds its
 * new symbols to that watchlist, and any other column creates a new watchlist. Existing watchlists and
 * stocks are never removed or renamed.
 *
 * <p>The same stock may appear in different watchlists, but not twice in one: a symbol already in that
 * watchlist (or listed earlier in its column) is skipped. Symbols that are not valid are skipped too. Neither
 * stops the import: every other symbol in the file is still saved, and the response counts what was skipped.
 */
@Service
public class WatchlistImportService {
    private static final int MAX_WATCHLIST_NAME_LENGTH = 40;
    private static final int MAX_SYMBOL_LENGTH = 15;
    /** Same rule as items added through the API: '.', '-', '&' (M&M) and '$' (US preferreds such as ABR$D). */
    private static final String SYMBOL_PATTERN = com.foliopro.api.watchlist.WatchlistDtos.WatchlistItemRequest.SYMBOL_PATTERN;

    private final WatchlistRepository watchlistRepository;
    private final UsaWatchlistItemRepository usaItemRepository;
    private final IndiaWatchlistItemRepository indiaItemRepository;

    public WatchlistImportService(WatchlistRepository watchlistRepository,
                                  UsaWatchlistItemRepository usaItemRepository,
                                  IndiaWatchlistItemRepository indiaItemRepository) {
        this.watchlistRepository = watchlistRepository;
        this.usaItemRepository = usaItemRepository;
        this.indiaItemRepository = indiaItemRepository;
    }

    /**
     * Validates the whole file first, then saves everything in one transaction or nothing. A symbol the user starred in
     * another list of the market is added with its star.
     */
    @Transactional
    public WatchlistImportResponse importWatchlists(MultipartFile file, String market, Long userId) {
        if (userId == null || userId < 1) {
            throw new IllegalArgumentException("User ID must be a positive number");
        }
        String normalizedMarket = WatchlistMarket.normalize(market);
        ParsedCsv parsed = parse(readCsv(file));
        Map<String, WatchlistEntity> existingByName = findExistingWatchlistsByName(userId, normalizedMarket);
        Set<String> starredSymbols = findStarredSymbols(userId, normalizedMarket);

        int watchlistsCreated = 0;
        int watchlistsUpdated = 0;
        int itemsCreated = 0;
        int itemsSkipped = parsed.repeated();
        List<String> watchlistNames = new ArrayList<>(parsed.watchlists().size());
        for (WatchlistData data : parsed.watchlists()) {
            WatchlistEntity watchlist = existingByName.get(nameKey(data.name()));
            Set<String> existingSymbols;
            if (watchlist == null) {
                watchlist = createWatchlist(data.name(), normalizedMarket, userId);
                existingSymbols = new HashSet<>();
                watchlistsCreated++;
            } else {
                existingSymbols = findExistingSymbols(watchlist);
                watchlistsUpdated++;
            }
            watchlistNames.add(watchlist.getName());

            for (String symbol : data.symbols()) {
                if (existingSymbols.add(symbol)) {
                    addItem(watchlist, symbol, starredSymbols.contains(symbol));
                    itemsCreated++;
                } else {
                    itemsSkipped++;
                }
            }
        }
        return new WatchlistImportResponse(watchlistsCreated, watchlistsUpdated, itemsCreated, itemsSkipped,
                parsed.invalid(), watchlistNames);
    }

    private String readCsv(MultipartFile file) {
        try {
            return new String(file.getBytes(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new IllegalArgumentException("Unable to read CSV file", e);
        }
    }

    /** The user's watchlists in one market, keyed by name. If names repeat, the oldest watchlist wins. */
    private Map<String, WatchlistEntity> findExistingWatchlistsByName(Long userId, String market) {
        Map<String, WatchlistEntity> byName = new HashMap<>();
        for (WatchlistEntity watchlist : watchlistRepository.findByUserIdAndMarketOrderByIdAsc(userId, market)) {
            byName.putIfAbsent(nameKey(watchlist.getName()), watchlist);
        }
        return byName;
    }

    private static String nameKey(String name) {
        return name.trim().toLowerCase(Locale.ROOT);
    }

    private WatchlistEntity createWatchlist(String name, String market, Long userId) {
        WatchlistEntity watchlist = WatchlistMarket.US.equals(market)
                ? new UsaWatchlistEntity()
                : new IndiaWatchlistEntity();
        watchlist.setUserId(userId);
        watchlist.setName(name);
        return watchlistRepository.save(watchlist);
    }

    /** Symbols already in the watchlist, upper-cased so they compare with the normalized CSV symbols. */
    private Set<String> findExistingSymbols(WatchlistEntity watchlist) {
        List<? extends WatchlistItemEntity> items = watchlist instanceof UsaWatchlistEntity
                ? usaItemRepository.findByWatchlistId(watchlist.getId())
                : indiaItemRepository.findByWatchlistId(watchlist.getId());
        Set<String> symbols = new HashSet<>();
        for (WatchlistItemEntity item : items) {
            symbols.add(item.getSymbol().toUpperCase(Locale.ROOT));
        }
        return symbols;
    }

    private Set<String> findStarredSymbols(Long userId, String market) {
        List<? extends WatchlistItemEntity> starred = WatchlistMarket.US.equals(market)
                ? usaItemRepository.findByWatchlistUserIdAndFavoriteTrue(userId)
                : indiaItemRepository.findByWatchlistUserIdAndFavoriteTrue(userId);
        return starred.stream().map(WatchlistItemEntity::getSymbol).collect(Collectors.toSet());
    }

    private void addItem(WatchlistEntity watchlist, String symbol, boolean starred) {
        if (watchlist instanceof UsaWatchlistEntity usa) {
            UsaWatchlistItemEntity item = new UsaWatchlistItemEntity();
            item.setWatchlist(usa);
            item.setSymbol(symbol);
            item.setName(symbol);
            item.setFavorite(starred);
            usaItemRepository.save(item);
        } else {
            IndiaWatchlistItemEntity item = new IndiaWatchlistItemEntity();
            item.setWatchlist((IndiaWatchlistEntity) watchlist);
            item.setSymbol(symbol);
            item.setName(symbol);
            item.setFavorite(starred);
            indiaItemRepository.save(item);
        }
    }

    /**
     * Reads the header row and the symbol cells. A cell that is not a valid symbol, sits in a column with no
     * header, or repeats a symbol already read for that watchlist is counted and skipped, not rejected. The
     * same name over two columns merges them into one watchlist. A column whose name is empty or longer than
     * the limit is skipped, with its symbols counted as invalid. Only a file that cannot be read as watchlist
     * columns at all (no header row, no usable watchlist name, broken quoting) is rejected.
     */
    private ParsedCsv parse(String csv) {
        List<List<String>> rows = parseRows(csv);
        List<List<String>> nonEmptyRows = rows.stream()
                .filter(row -> row.stream().anyMatch(cell -> !cell.isBlank()))
                .toList();
        if (nonEmptyRows.isEmpty()) {
            throw new IllegalArgumentException("CSV must contain watchlist names in its first row");
        }

        List<String> headers = nonEmptyRows.getFirst();
        Map<String, WatchlistData> byName = new LinkedHashMap<>();
        // One entry per header cell; null for a column whose name cannot be used.
        List<WatchlistData> columns = new ArrayList<>(headers.size());
        for (String header : headers) {
            String name = withoutPlainTextPrefix(header.trim());
            if (name.isEmpty() || name.length() > MAX_WATCHLIST_NAME_LENGTH) {
                columns.add(null);
            } else {
                columns.add(byName.computeIfAbsent(nameKey(name),
                        key -> new WatchlistData(name, new ArrayList<>(), new HashSet<>())));
            }
        }
        if (byName.isEmpty()) {
            throw new IllegalArgumentException("The first row must contain at least one watchlist name of 1 to "
                    + MAX_WATCHLIST_NAME_LENGTH + " characters");
        }

        int invalid = 0;
        int repeated = 0;
        for (int rowIndex = 1; rowIndex < nonEmptyRows.size(); rowIndex++) {
            List<String> row = nonEmptyRows.get(rowIndex);
            for (int column = 0; column < row.size(); column++) {
                String symbol = withoutPlainTextPrefix(row.get(column).trim());
                if (symbol.isEmpty()) {
                    continue;
                }
                if (column >= columns.size() || columns.get(column) == null
                        || symbol.length() > MAX_SYMBOL_LENGTH || !symbol.matches(SYMBOL_PATTERN)) {
                    invalid++;
                    continue;
                }
                WatchlistData list = columns.get(column);
                String normalized = symbol.toUpperCase(Locale.ROOT);
                if (list.seenSymbols().add(normalized)) {
                    list.symbols().add(normalized);
                } else {
                    repeated++;
                }
            }
        }
        return new ParsedCsv(new ArrayList<>(byName.values()), invalid, repeated);
    }

    private List<List<String>> parseRows(String csv) {
        if (csv.startsWith("\uFEFF")) {
            csv = csv.substring(1);
        }
        List<List<String>> rows = new ArrayList<>();
        List<String> row = new ArrayList<>();
        StringBuilder field = new StringBuilder();
        boolean inQuotes = false;
        boolean afterQuote = false;
        boolean recordStarted = false;

        for (int i = 0; i < csv.length(); i++) {
            char current = csv.charAt(i);
            if (inQuotes) {
                if (current == '"') {
                    if (i + 1 < csv.length() && csv.charAt(i + 1) == '"') {
                        field.append('"');
                        i++;
                    } else {
                        inQuotes = false;
                        afterQuote = true;
                    }
                } else {
                    field.append(current);
                }
            } else if (afterQuote) {
                if (current == ',') {
                    addField(row, field);
                    afterQuote = false;
                    recordStarted = true;
                } else if (current == '\n' || current == '\r') {
                    addField(row, field);
                    rows.add(row);
                    row = new ArrayList<>();
                    afterQuote = false;
                    recordStarted = false;
                    if (current == '\r' && i + 1 < csv.length() && csv.charAt(i + 1) == '\n') {
                        i++;
                    }
                } else {
                    throw new IllegalArgumentException("Malformed CSV: unexpected character after a quoted field");
                }
            } else if (current == '"') {
                if (!field.isEmpty()) {
                    throw new IllegalArgumentException("Malformed CSV: quote inside an unquoted field");
                }
                inQuotes = true;
                recordStarted = true;
            } else if (current == ',') {
                addField(row, field);
                recordStarted = true;
            } else if (current == '\n' || current == '\r') {
                addField(row, field);
                rows.add(row);
                row = new ArrayList<>();
                recordStarted = false;
                if (current == '\r' && i + 1 < csv.length() && csv.charAt(i + 1) == '\n') {
                    i++;
                }
            } else {
                field.append(current);
                recordStarted = true;
            }
        }

        if (inQuotes) {
            throw new IllegalArgumentException("Malformed CSV: unterminated quoted field");
        }
        if (recordStarted || afterQuote || !row.isEmpty() || !field.isEmpty()) {
            addField(row, field);
            rows.add(row);
        }
        return rows;
    }

    /**
     * Undoes the export's formula protection: "'=SUM(A1)" becomes "=SUM(A1)" again, so an exported file
     * imports unchanged. An apostrophe before any other character is kept.
     */
    private static String withoutPlainTextPrefix(String cell) {
        if (cell.length() > 1 && cell.charAt(0) == WatchlistExportService.PLAIN_TEXT_PREFIX
                && WatchlistExportService.startsLikeFormula(cell.substring(1))) {
            return cell.substring(1);
        }
        return cell;
    }

    private void addField(List<String> row, StringBuilder field) {
        row.add(field.toString());
        field.setLength(0);
    }

    private record WatchlistData(String name, List<String> symbols, Set<String> seenSymbols) {}

    /** Watchlists in column order, plus how many cells were not valid symbols and how many repeated one. */
    private record ParsedCsv(List<WatchlistData> watchlists, int invalid, int repeated) {}
}
