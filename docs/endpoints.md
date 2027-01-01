# Endpoints

All paths use `/api/v1`. OpenAPI is available at `/v3/api-docs`; Swagger UI at `/swagger-ui.html`.
See [API_ENDPOINTS.md](API_ENDPOINTS.md) for a per-endpoint reference, including the database tables and queries each endpoint uses.

| Method | Path | Purpose |
|---|---|---|
| GET, POST | `/portfolios` | Paginated list / create (page=0,size=15) |
| GET, PUT, DELETE | `/portfolios/{id}` | Read, replace portfolio and holdings, delete |
| GET | `/watchlists?market=US\|India` | Every watchlist (not paginated) with every ticker nested in its `items` array; omit market for both |
| POST | `/watchlists` | Create `{name,market,userId?}`; `userId` defaults to `1`. If that user already has a watchlist with the same name in the same market (case-insensitive), the existing one is returned instead of creating a duplicate |
| POST | `/watchlists/import?market=USA&userId=1` | Import a column-oriented CSV (`multipart/form-data`, field `file`); each header is a watchlist name and cells beneath it are symbols. `market=USA` (or `US`) writes to `watchlists_usa`, `market=India` to `watchlists_india`; both store `userId` (default `1`). Market defaults to `USA`. Imports only add: a column whose name matches one of that user's watchlists in the same market (case-insensitive) appends its new symbols there and skips ones already present; other columns create new watchlists. Nothing is deleted. |
| GET, PATCH, DELETE | `/watchlists/{id}` | Read with all items / rename (400 if the owner already has another watchlist with that name in the market) / delete |
| PUT | `/watchlists/{us\|india}/order?userId=1` | `{"watchlistIds": [12, 7]}`: save the user's order of the watchlist dropdown (`sort_order` 1, 2, ...; 204); listed in that order afterwards, unarranged lists last; an empty list removes it |
| PATCH | `/watchlists/{id}/favorite?userId=1` | Star or un-star a USA or India watchlist: body `{"isFavorite": true}` |
| POST | `/watchlists/{id}/items` | Atomic bulk-add `{items:[...]}` |
| GET | `/watchlists/export?market=US\|USA\|India&userId=1[&watchlistId=]` | CSV download in the import format: row 1 holds the watchlist names, one per column, and rows 2+ hold each watchlist's ticker symbols in its column. One list with `watchlistId`, else all of the user's lists in the market. Cells starting with `=`, `+`, `-` or `@` get a leading `'` so spreadsheets show them as plain text (never a formula or hyperlink); the import removes it. 404 if the list is not the user's in that market |
| POST | `/watchlists/india/{id}/items?userId=1` | Atomic bulk-add of NSE stocks into `watchlist_items_india`; 201 with the saved items. 404 if the list is a USA list or belongs to another user; 400 on a duplicate symbol. Symbols may contain `. - & $` (e.g. `M&M`, `BRK.B`, `ABR$D`) |
| PUT, DELETE | `/watchlists/{id}/items/{symbol}` | Update or remove one symbol |
| DELETE | `/watchlists/india/{id}/items/{symbol}?userId=1` | Remove one stock from an India watchlist owned by the user (204). 404 for a USA list, another user's list, or a symbol not in the list |
| POST | `/watchlists/us/{id}/items?userId=1` | Same as the India bulk-add, into `watchlist_items_usa`; 404 for an India list or another user's list |
| DELETE | `/watchlists/us/{id}/items/{symbol}?userId=1` | Remove one stock from a USA watchlist owned by the user (204); 404 otherwise |
| PUT | `/watchlists/{us\|india}/favorite-symbols/{symbol}?userId=1` | `{"isFavorite": true}`: star or un-star a stock in all of the user's watchlists of that market (204); 404 if none has it |
| GET | `/users/{userId}/portfolio-entries/{market}/summary` | Totals, per-asset lines and allocation of the latest recorded month, and every month's totals |
| GET, PUT | `/users/{userId}/portfolio-entries/{market}/months/{yyyy-MM}` | One month's invested amount and value per asset type. GET suggests the latest earlier month when the month is not saved and lists the user's asset types; PUT replaces the month and, with the optional `assetTypes` and `subAssetTypes`, adds, renames, hides or shows asset types and their sub asset types in the same transaction |
| GET, POST | `/users/{userId}/stock-holdings/{market}` | List / add held stocks and ETFs (201; 409 if already held) |
| PUT | `/users/{userId}/stock-holdings/{market}` | `{"holdings": [...], "replaceExisting": true}`: the list becomes all holdings of the market, all or nothing (import); 409 when holdings would be deleted without `replaceExisting`; sales stay |
| PUT, DELETE | `/users/{userId}/stock-holdings/{market}/{id}` | Change quantity, average cost and sector / remove (204) |
| POST | `/users/{userId}/stock-holdings/{market}/{id}/purchases` | `{"quantity": 5, "price": 130}`: add bought shares to a holding at the average cost of all its shares |
| GET | `/users/{userId}/favorite-sectors/{market}` | IDs of the user's favorite research sectors (`us` or `india`) |
| PUT | `/users/{userId}/favorite-sectors/{market}/{sectorId}` | `{"isFavorite": true}`: add or remove a favorite sector (204; repeating it changes nothing) |
| GET | `/users/{userId}/favorite-ipos/{market}` | IDs of the user's favorite IPOs (`us` or `india`; an IPO id is the text id the IPO list of folio-market-feed-svc gives it) |
| PUT | `/users/{userId}/favorite-ipos/{market}/{ipoId}` | `{"isFavorite": true}`: add or remove a favorite IPO (204; repeating it changes nothing) |
| GET, PUT | `/users/{userId}/ipo-order/{market}` | The user's order of the IPO list, top first; PUT `{"ipoIds": ["a", "b"]}` replaces it, an empty list removes it |
| GET, POST | `/notes` | The caller's own notes, newest first; POST `{"kind": "NOTE", "title": "", "body": "milk", "done": false}` (`kind` is `NOTE` or `TODO`) adds one (201) |
| PUT, DELETE | `/notes/{id}` | Change (same body) or delete one of the caller's notes; 404 for anyone else's |
| GET | `/users/{userId}/mutual-fund-preferences` | Favorite funds (scheme codes) and categories (keys), the category order and each category's fund order |
| PUT | `/users/{userId}/favorite-mutual-funds/{schemeCode}`, `/favorite-mutual-fund-categories/{categoryKey}` | Body `{"isFavorite": true}`; repeating changes nothing (204) |
| PUT | `/users/{userId}/mutual-fund-order/categories` | Body `{"categoryKeys": [...]}`, top first; an empty list removes it |
| PUT | `/users/{userId}/mutual-fund-order/categories/{categoryKey}` | Body `{"schemeCodes": [...]}`: the order of the funds in that category |
| GET, POST | `/users/{userId}/mutual-fund-sales` | List (newest first) / add a sale of mutual fund units (201) |
| PUT, DELETE | `/users/{userId}/mutual-fund-sales/{id}` | Change date, units and amount / undo the sale (204) |
| GET, POST | `/users/{userId}/goals` | List (soonest first) / add a goal with the holdings that count for it (201) |
| PUT, DELETE | `/users/{userId}/goals/{id}` | Replace its values and links / delete it (204) |
| GET, POST | `/users/{userId}/stock-sales/{market}` | List (newest first) / sell shares of a holding, which gets smaller (201) |
| PUT, DELETE | `/users/{userId}/stock-sales/{market}/{id}` | Change dates, quantity and amount / undo the sale and put the shares back (204) |
| GET, POST | `/users/{userId}/mutual-fund-purchases` | List (newest first) / add a lump sum or SIP in a mutual fund (201) |
| PUT, DELETE | `/users/{userId}/mutual-fund-purchases/{id}` | Change (replaces every value but the fund) / remove (204) |
| GET, PUT | `/users/{userId}/sector-order/{market}` | The user's order of the research sector list, top first (`us` or `india`); PUT `{"sectorIds": [9, 4]}` replaces it, an empty list removes it |
| GET, PUT | `/users/{userId}/watchlist-column-preferences` | The user's watchlist table columns and order (GET returns 404 until first saved) |

Watchlist items contain `symbol`, `name`, and `isFavorite` (false by default). These items are only for symbol tracking/favorites; market quote and technical data are not stored in these tables. USA items are stored in `watchlist_items_usa` and reference `watchlists_usa`; India items are stored in `watchlist_items_india` and reference `watchlists_india`. Portfolio holdings include `symbol`, `instrument`, `quantity`, `averageCost`, `marketValue`, and `currency`.

The watchlist-list response is a JSON array of every matching watchlist, each with all of its ticker items (there is no pagination; `page`/`size` are no longer read):

```json
[
  {
    "id": 1,
    "name": "Long-term ideas",
    "market": "US",
    "currency": "USD",
    "userId": 1,
    "isFavorite": true,
    "items": [
      {"id": 10, "symbol": "AAPL", "name": "Apple Inc.", "isFavorite": true}
    ]
  }
]
```

Errors are RFC 9457 problems (`application/problem+json`): `type`, `title`, `status`, `detail`, `instance`, plus `message` (same text as `detail`), `details` and `timestamp`. Validation errors map field names to messages in `details`. See [API_ENDPOINTS.md](API_ENDPOINTS.md#error-response-format-all-endpoints). Watchlists are sorted with favorites first, then by ID; other lists are sorted by ID. Duplicate item symbol (case-insensitive) returns HTTP 400; missing resource returns 404. CSV imports validate the complete file before saving and save all watchlists/items atomically; duplicate names or symbols within the file, malformed CSV, and invalid symbols fail the import. Re-importing never removes existing stocks: same-named watchlists of the same user and market receive the new symbols, and the response reports `watchlistsCreated`, `watchlistsUpdated`, `itemsCreated` and `itemsSkipped`.

Watchlists and items are stored in separate USA and India tables: `watchlists_usa`/`watchlist_items_usa` and `watchlists_india`/`watchlist_items_india`. Each items table has a foreign key to its corresponding watchlist table. Flyway migrations move existing rows into the market-specific tables, preserve IDs and item links, remove quote/technical columns, and initialize `is_favorite` to false. All watchlist endpoints accept `US`, `USA` or `India` (case-insensitive) for `market`; values are stored and returned as `US` or `India`.

USA and India watchlists both have `user_id` (default `1`) and `is_favorite` (default `false`) columns. The create-watchlist request can include `userId`, and CSV import accepts it as a query parameter. The favorite endpoint returns 404 for a watchlist owned by another user. The user ID is a development placeholder and is not authenticated.

## Postman

Import `postman/Folio-Pro-API.postman_collection.json` and `postman/Folio-Pro-Local-and-Dev.postman_environment.json` into Postman. The shared environment contains `localBaseUrl`, `devBaseUrl`, and the active `baseUrl` used by requests. `baseUrl` defaults to `http://localhost:8081`; replace it with `devBaseUrl` when testing a deployed dev API. Update the `devBaseUrl` placeholder with your actual dev server URL first. To run locally with the Spring `dev` profile and its sample data:

```bash
mvn spring-boot:run -Dspring-boot.run.profiles=dev
```

In the collection, the CSV import request uses `multipart/form-data`; choose the CSV file in its `file` form-data field. `importMarket` is `USA` by default; change it to `India` to write the imported lists to `watchlists_india`. The two export requests use the same `importMarket` and `userId`; use **Send and Download** to save the CSV. Create portfolio/watchlist requests update `portfolioId` and `watchlistId` from their responses. Delete requests are explicitly marked destructive.

## Examples

```bash
curl 'http://localhost:8081/api/v1/watchlists?market=US'
curl -X POST http://localhost:8081/api/v1/watchlists -H 'Content-Type: application/json' \
  -d '{"name":"Long-term ideas","market":"US","userId":1}'
curl -X POST 'http://localhost:8081/api/v1/watchlists/import?market=USA&userId=1' \
  -F 'file=@robinhood_watchlists_by_column.csv'
curl -OJ 'http://localhost:8081/api/v1/watchlists/export?market=USA&userId=1'   # saves us-watchlists.csv
curl -X POST http://localhost:8081/api/v1/watchlists/1/items -H 'Content-Type: application/json' \
  -d '{"items":[{"symbol":"AAPL","name":"Apple Inc.","isFavorite":true},{"symbol":"MSFT","name":"Microsoft","isFavorite":false}]}'
curl -X PUT http://localhost:8081/api/v1/portfolios -H 'Content-Type: application/json' \
  -d '{"name":"Core account","country":"United States","currency":"USD","assetType":"Stocks & ETFs","holdings":[{"symbol":"AAPL","instrument":"Apple Inc.","quantity":10,"averageCost":150,"marketValue":null,"currency":"USD"}]}'
```
