# Code map

Where to look for each endpoint. Java paths are under `src/main/java/com/foliopro/api/`. The UI that calls these is
`../folio-pro-ui` (`docs/code-map.md` there lists the screens). Keep this file in step with the code: when a controller,
table or migration is added, moved or removed, change it here in the same commit (`scripts/check-docs.sh` checks this).

## Controllers

| Controller | Base path | Service | Tables |
|---|---|---|---|
| `crypto/CryptoCatalogController` | `/api/v1/crypto-catalog` | CryptoCatalogService (`CryptoStarterCatalog` copies the fixed list of user 0 into an account's first empty catalog) | crypto_categories, crypto_coins, crypto_category_members |
| `etf/EtfCatalogController` | `/api/v1/etf-catalog/{market}` | EtfCatalogService (types, ETFs and places per market come from the Caffeine cache `etfCatalog` in `EtfSharedCatalog`, 10 minutes, dropped by every catalog edit; favorites are read fresh) | etf_categories, etf_funds, etf_category_members, etf_favorites, etf_category_favorites |
| `goal/GoalController` | `/api/v1/users/{userId}/goals` | GoalService | goals, goal_links |
| `holding/StockHoldingController` | `/api/v1/users/{userId}/stock-holdings/{market}` | StockHoldingService | stock_holdings_usa, stock_holdings_india |
| `holding/StockSaleController` | `/api/v1/users/{userId}/stock-sales/{market}` | StockSaleService | stock_sales, stock_holdings_usa, stock_holdings_india |
| `ipo/IpoPreferenceController` | `/api/v1/users/{userId}/…` | IpoPreferenceService | favorite_ipos, ipo_orders |
| `mutualfund/MutualFundPreferenceController` | `/api/v1/users/{userId}/…` | MutualFundPreferenceService | mutual_fund_favorites, mutual_fund_orders |
| `mutualfund/MutualFundSaleController` | `/api/v1/users/{userId}/mutual-fund-sales` | MutualFundSaleService | mutual_fund_sales |
| `mutualfund/MutualFundPurchaseController` | `/api/v1/users/{userId}/mutual-fund-purchases` | MutualFundPurchaseService | mutual_fund_purchases |
| `note/NoteController` | `/api/v1/notes` | NoteService (the owner is always the token's account, the admin included) | user_notes |
| `portfolio/PortfolioController` | `/api/v1/portfolios` | PortfolioService | holdings (HoldingEntity), asset types |
| `portfolio/PortfolioEntryController` | `/api/v1/users/{userId}/portfolio-entries/{market}` | PortfolioEntryService | portfolio_entries_usa/india, portfolio_asset_types_*, portfolio_sub_asset_types_* |
| `portfolio/PortfolioValueSourceController` | `/api/v1/users/{userId}/portfolio-value-sources/{market}` | PortfolioValueSourceService | portfolio_manual_values |
| `sector/FavoriteSectorController` | `/api/v1/users/{userId}/favorite-sectors/{market}` | FavoriteSectorService | favorite_sectors_usa, favorite_sectors_india |
| `sector/SectorOrderController` | `/api/v1/users/{userId}/sector-order/{market}` | SectorOrderService | sector_orders_usa, sector_orders_india |
| `watchlist/WatchlistColumnPreferencesController` | `/api/v1/users/{userId}/watchlist-column-preferences` | WatchlistColumnPreferencesService | watchlist_column_preferences |
| `watchlist/WatchlistController` | `/api/v1/watchlists` | WatchlistService, WatchlistImportService | watchlists_usa/india, watchlist_items_usa/india |
| `watchlist/WatchlistExportController` | `/api/v1/watchlists/export` | WatchlistExportService | (reads the watchlist tables) |

Each package also holds its entities (`…Entity`), repositories (`…Repository`) and DTOs (`…Dtos`). USA and India data are
separate tables and entities (`Usa…`, `India…`). Errors go through `common/exception/ApiExceptionHandler`; request
logging and CORS are in `common/config`.

## Who is calling

`auth/UserScopeFilter` checks the `Authorization: Bearer` token of every `/api` call (`auth/AccessTokenVerifier`, public key from
folio-accounts-api's `/api/v1/auth/jwks`, set by `ACCOUNTS_JWKS_URL`). The user ID is the token's account id: a `userId` in the path
or query that is someone else's is 403 (an admin may name anyone), a call that names none gets the person's own, and
`auth/CurrentUser` makes the services refuse someone else's watchlist by id (404) and a body `userId` that is not the person's
(403). A call without a token is refused (401) now that the deployment and compose set `ALLOW_ANONYMOUS=false`; it is also the default in the code (only the test profile sets `true`).

## Migrations

Flyway files in `src/main/resources/db/migration`; each is mirrored in `src/test/resources/test-schema.sql`.

| File | Purpose |
|---|---|
| `V1__create_folio_schema.sql` | create folio schema |
| `V2__split_watchlists_by_market.sql` | split watchlists by market |
| `V3__split_watchlist_items_by_market.sql` | split watchlist items by market |
| `V4__add_user_id_to_usa_watchlists.sql` | add user id to usa watchlists |
| `V5__create_watchlist_column_preferences.sql` | create watchlist column preferences |
| `V6__add_user_id_to_india_watchlists.sql` | add user id to india watchlists |
| `V7__add_is_favorite_to_watchlists.sql` | add is favorite to watchlists |
| `V8__drop_unused_user_preferences.sql` | drop unused user preferences |
| `V9__create_portfolio_entries.sql` | create portfolio entries |
| `V10__create_stock_holdings.sql` | create stock holdings |
| `V11__create_portfolio_asset_types.sql` | create portfolio asset types |
| `V12__create_portfolio_sub_asset_types.sql` | create portfolio sub asset types |
| `V13__add_is_hidden_to_portfolio_asset_types.sql` | add is hidden to portfolio asset types |
| `V14__add_sector_to_stock_holdings.sql` | add sector to stock holdings |
| `V15__make_stock_holding_quantity_optional.sql` | make stock holding quantity optional |
| `V16__create_favorite_sectors.sql` | create favorite sectors |
| `V17__create_sector_orders.sql` | create sector orders |
| `V18__add_sort_order_to_watchlists.sql` | add sort order to watchlists |
| `V19__create_favorite_ipos_and_ipo_orders.sql` | create favorite ipos and ipo orders |
| `V20__create_etf_catalog.sql` | create etf catalog |
| `V21__create_etf_category_favorites.sql` | create etf category favorites |
| `V22__create_crypto_catalog.sql` | create crypto catalog |
| `V26__crypto_user_seeded.sql` | remember which accounts were given the starter crypto list |
| `V27__crypto_starter_template.sql` | the fixed starter crypto list under user 0 |
| `V28__create_user_notes.sql` | `user_notes`: each person's own notes and to-dos (Notes page) |
| `V29__notes_kind.sql` | `user_notes.kind`: `NOTE` or `TODO` |
| `V30__notes_done_as_a_whole.sql` | Column descriptions: one checkbox per note, not per line |
| `V33__create_mutual_fund_sales.sql` | `mutual_fund_sales`: the fund units each person sold; the purchases stay as they are |
| `V32__add_sip_to_mutual_fund_purchases.sql` | SIP columns; the purchase date and amount became optional |
| `V31__create_mutual_fund_purchases.sql` | `mutual_fund_purchases`: what each person put into mutual funds, one row per lump sum or SIP |
| `V23__create_mutual_fund_preferences.sql` | create mutual fund preferences |
| `V24__create_portfolio_manual_values.sql` | asset types that show the typed amount instead of the holdings |
| `V34__allow_manual_value_of_mutual_funds.sql` | the typed amount can be chosen for mutual funds too |
| `V35__create_stock_sales.sql` | `stock_sales`: the stocks and ETFs each person sold; the holding is changed with each sale |
| `V36__create_goals.sql` | `goals` and `goal_links`: what each person saves for and the holdings that count for it, each for one goal only |
| `V25__drop_default_watchlist_user.sql` | watchlist `user_id` no longer defaults to 1: every row names its owner |

## Common tasks

| Task | Start here |
|---|---|
| New endpoint | the feature's controller, service and DTOs; then `docs/API_ENDPOINTS.md`, the Postman collection and this file |
| New table | a Flyway migration, its entity and repository, `src/test/resources/test-schema.sql`, then this file |
| New per-user list of the UI | copy `sector/` (favorites + order) or `ipo/` |
