# How the Angular app uses this API

The Folio Pro UI (`../folio-pro-ui`, http://localhost:4200) has two watchlist
pages, `/watchlists/us` and `/watchlists/india`. Both call this service directly at
`http://localhost:8081` (CORS origin `FRONTEND_ORIGIN`):

- `GET /watchlists?market=US|USA|India` (every watchlist with all its tickers, not paginated) to fill the watchlist dropdown, in the user's own order (favorites first until they arrange it).
- `PUT /watchlists/{us|india}/order` when the user drags a watchlist in the dropdown.
- `PATCH /watchlists/{id}/favorite` when the user clicks the star in the dropdown.
- `POST /watchlists/import?market=USA|India&userId=1` for "Import CSV".
- `GET /watchlists/export?market=US|India&userId=1&watchlistId=…` for "Export CSV".
- `POST`/`DELETE /watchlists/us/{id}/items` and `/watchlists/india/{id}/items` to add and remove stocks.
- `GET`/`PUT /users/1/watchlist-column-preferences` for "Edit columns".
- `GET`/`PUT /users/1/favorite-sectors/{us|india}` for the stars on the Sectors page.
- `GET`/`PUT /users/1/sector-order/{us|india}` for the order the user arranged the sector list in.
- `GET`/`PUT /users/1/favorite-ipos/{us|india}[/{ipoId}]` and `GET`/`PUT /users/1/ipo-order/{us|india}` for the stars and the order of the IPO list on the IPO screen.
- `GET`/`POST /notes` and `PUT`/`DELETE /notes/{id}` for the Notes page: the signed-in person's own notes and to-do lists (`kind`).
- `/etf-catalog/{us|india}` for the ETF page: ETF types, ETFs, their order, favorite ETFs and favorite types per user, and CSV `export` / `import` (type names in the first row, symbols below) (see `docs/API_ENDPOINTS.md`, section 10).

- `GET /users/1/mutual-fund-preferences`, `PUT /users/1/favorite-mutual-funds/{schemeCode}`, `PUT /users/1/favorite-mutual-fund-categories/{categoryKey}`, `PUT /users/1/mutual-fund-order/categories[/{categoryKey}]` for the stars and order on the Mutual Funds page (tables `mutual_fund_favorites` and `mutual_fund_orders`, V23). The funds themselves live in folio-market-feed-svc (`mf_*`); scheme codes and category keys are stored as given.
- `GET`/`POST /users/1/mutual-fund-sales` and `PUT`/`DELETE /users/1/mutual-fund-sales/{id}` for **Sell** and the Sold mutual funds table of the Portfolio page (table `mutual_fund_sales`, V33).
- `GET`/`POST /users/1/goals` and `PUT`/`DELETE /users/1/goals/{id}` for the **Goals** tab of the Portfolio page (tables `goals`, `goal_links`, V36).
- `GET`/`POST /users/1/stock-sales/US` and `PUT`/`DELETE /users/1/stock-sales/US/{id}` (also `India`) for **Sell** and the sold table in the US and India holdings tabs of the Portfolio page (table `stock_sales`, V35).
- `GET`/`POST /users/1/mutual-fund-purchases` and `PUT`/`DELETE /users/1/mutual-fund-purchases/{id}` for **Buy** on the Mutual Funds page and the Mutual funds widget and tab of the Portfolio page (table `mutual_fund_purchases`, V31 and V32: lump sums and SIPs).
- `/crypto-catalog` for the Crypto page (US only): the user's own groups of coins, coins, order and favorites, in tables `crypto_*` (see `docs/API_ENDPOINTS.md`, section 11). Migration V22 seeds 12 groups and 74 coins for user 1 (the admin); V27 keeps that list as a fixed starter template (user 0), and the first time any other account opens the page it gets its own copy once (`CryptoStarterCatalog`), which it can then change freely.

Prices, market cap and fundamentals are **not** stored here. The UI loads them per symbol from
`folio-market-feed-svc` (port 8082): FMP profiles for US, Tapetide profiles for India.

Contract notes: IDs are numeric; pages are zero-based with `size` 1–100 (default 15); bulk item adds
are atomic and duplicate symbols fail with 400. Calls answer for the person in the access token made by
`folio-accounts-api` (`auth/UserScopeFilter`): another person's `userId` is refused with 403, and a watchlist of another person is a 404.
A call with no token is refused (401) (the web and iOS apps both sign in; `ALLOW_ANONYMOUS=true`, off by default, answers it as user 1). The service is still
**development-only** until it sits behind a proper edge; do not expose it publicly.
