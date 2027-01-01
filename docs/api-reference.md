# API reference

Generated from `docs/openapi.json` by `scripts/openapi-to-md.py`. Do not edit by hand.

**Folio Pro API** (v1). 92 endpoints. `*` marks a required parameter.

## Crypto page

| Method | Path | Summary | Parameters | Body | Responses |
|---|---|---|---|---|---|
| GET | `/api/v1/crypto-catalog` | The user's groups, coins and favorites | userId (query) |  | 200 |
| POST | `/api/v1/crypto-catalog/categories` | Add a group of coins | userId (query) | CategoryRequest | 201 |
| DELETE | `/api/v1/crypto-catalog/categories/{categoryId}` | Delete a group | userId (query), categoryId* (path) |  | 204 |
| PUT | `/api/v1/crypto-catalog/categories/{categoryId}/coin-order` | Replace the order of the coins in a group | userId (query), categoryId* (path) | CoinOrderRequest | 204 |
| POST | `/api/v1/crypto-catalog/categories/{categoryId}/coins` | Put an existing coin in a group | userId (query), categoryId* (path) | MembershipRequest | 204 |
| DELETE | `/api/v1/crypto-catalog/categories/{categoryId}/coins/{coinId}` | Take a coin out of a group | userId (query), categoryId* (path), coinId* (path) |  | 204 |
| PUT | `/api/v1/crypto-catalog/category-favorites/{categoryId}` | Mark or unmark a group as the user's favorite | userId (query), categoryId* (path) | FavoriteRequest | 204 |
| PUT | `/api/v1/crypto-catalog/category-order` | Replace the order of the groups | userId (query) | CategoryOrderRequest | 204 |
| PUT | `/api/v1/crypto-catalog/coin-favorites/{coinId}` | Mark or unmark a coin as the user's favorite | userId (query), coinId* (path) | FavoriteRequest | 204 |
| POST | `/api/v1/crypto-catalog/coins` | Add a coin | userId (query) | CoinRequest | 201 |
| DELETE | `/api/v1/crypto-catalog/coins/{coinId}` | Delete a coin | userId (query), coinId* (path) |  | 204 |

## ETF page

| Method | Path | Summary | Parameters | Body | Responses |
|---|---|---|---|---|---|
| GET | `/api/v1/etf-catalog/{market}` | The groups, the ETFs and the user's favorites of a market | market* (path), userId (query) |  | 200 |
| POST | `/api/v1/etf-catalog/{market}/categories` | Add a group (an ETF type such as Large cap, or a sector) | market* (path) | CategoryRequest | 201 |
| DELETE | `/api/v1/etf-catalog/{market}/categories/{categoryId}` | Delete a group | market* (path), categoryId* (path) |  | 204 |
| PUT | `/api/v1/etf-catalog/{market}/categories/{categoryId}/etf-order` | Replace the order of the ETFs in a group | market* (path), categoryId* (path) | EtfOrderRequest | 204 |
| POST | `/api/v1/etf-catalog/{market}/categories/{categoryId}/etfs` | Put an existing ETF in a group | market* (path), categoryId* (path) | MembershipRequest | 204 |
| DELETE | `/api/v1/etf-catalog/{market}/categories/{categoryId}/etfs/{etfId}` | Take an ETF out of a group | market* (path), categoryId* (path), etfId* (path) |  | 204 |
| PUT | `/api/v1/etf-catalog/{market}/category-favorites/{categoryId}` | Mark or unmark an ETF group (type) as the user's favorite | market* (path), categoryId* (path), userId (query) | FavoriteEtfRequest | 204 |
| PUT | `/api/v1/etf-catalog/{market}/category-order` | Replace the order of the types or of the sectors | market* (path) | CategoryOrderRequest | 204 |
| POST | `/api/v1/etf-catalog/{market}/etfs` | Add an ETF | market* (path), userId (query) | EtfRequest | 201 |
| DELETE | `/api/v1/etf-catalog/{market}/etfs/{etfId}` | Delete an ETF from the market | market* (path), etfId* (path) |  | 204 |
| GET | `/api/v1/etf-catalog/{market}/export` | Export the market's groups and ETFs as CSV | market* (path) |  | 200 |
| PUT | `/api/v1/etf-catalog/{market}/favorites/{etfId}` | Mark or unmark an ETF as the user's favorite | market* (path), etfId* (path), userId (query) | FavoriteEtfRequest | 204 |
| POST | `/api/v1/etf-catalog/{market}/import` | Import groups and ETFs from CSV | market* (path) | object | 200 |

## Favorite sectors

| Method | Path | Summary | Parameters | Body | Responses |
|---|---|---|---|---|---|
| GET | `/api/v1/users/{userId}/favorite-sectors/{market}` | List favorite sectors | userId* (path), market* (path) |  | 200 |
| PUT | `/api/v1/users/{userId}/favorite-sectors/{market}/{sectorId}` | Mark or unmark a sector as favorite | userId* (path), market* (path), sectorId* (path) | FavoriteSectorRequest | 204 |

## Goals

| Method | Path | Summary | Parameters | Body | Responses |
|---|---|---|---|---|---|
| GET | `/api/v1/users/{userId}/goals` | List goals | userId* (path) |  | 200 |
| POST | `/api/v1/users/{userId}/goals` | Add a goal | userId* (path) | GoalRequest | 201 |
| PUT | `/api/v1/users/{userId}/goals/{id}` | Change a goal | userId* (path), id* (path) | GoalRequest | 200 |
| DELETE | `/api/v1/users/{userId}/goals/{id}` | Delete a goal | userId* (path), id* (path) |  | 204 |

## IPO favorites and order

| Method | Path | Summary | Parameters | Body | Responses |
|---|---|---|---|---|---|
| GET | `/api/v1/users/{userId}/favorite-ipos/{market}` | List favorite IPOs | userId* (path), market* (path) |  | 200 |
| PUT | `/api/v1/users/{userId}/favorite-ipos/{market}/{ipoId}` | Mark or unmark an IPO as favorite | userId* (path), market* (path), ipoId* (path) | FavoriteIpoRequest | 204 |
| GET | `/api/v1/users/{userId}/ipo-order/{market}` | Get the IPO order | userId* (path), market* (path) |  | 200 |
| PUT | `/api/v1/users/{userId}/ipo-order/{market}` | Replace the IPO order | userId* (path), market* (path) | IpoOrderRequest | 200 |

## Mutual fund favorites and order

| Method | Path | Summary | Parameters | Body | Responses |
|---|---|---|---|---|---|
| PUT | `/api/v1/users/{userId}/favorite-mutual-fund-categories/{categoryKey}` | Mark or unmark a category as favorite | userId* (path), categoryKey* (path) | FavoriteRequest | 204 |
| PUT | `/api/v1/users/{userId}/favorite-mutual-funds/{schemeCode}` | Mark or unmark a fund as favorite | userId* (path), schemeCode* (path) | FavoriteRequest | 204 |
| PUT | `/api/v1/users/{userId}/mutual-fund-order/categories` | Replace the order of the categories | userId* (path) | CategoryOrderRequest | 200 |
| PUT | `/api/v1/users/{userId}/mutual-fund-order/categories/{categoryKey}` | Replace the order of the funds in a category | userId* (path), categoryKey* (path) | FundOrderRequest | 200 |
| GET | `/api/v1/users/{userId}/mutual-fund-preferences` | Get the favorites and orders | userId* (path) |  | 200 |

## Mutual fund purchases

| Method | Path | Summary | Parameters | Body | Responses |
|---|---|---|---|---|---|
| GET | `/api/v1/users/{userId}/mutual-fund-purchases` | List mutual fund purchases | userId* (path) |  | 200 |
| POST | `/api/v1/users/{userId}/mutual-fund-purchases` | Add a mutual fund purchase | userId* (path) | MutualFundPurchaseRequest | 201 |
| PUT | `/api/v1/users/{userId}/mutual-fund-purchases/{id}` | Change a mutual fund purchase | userId* (path), id* (path) | MutualFundPurchaseChangeRequest | 200 |
| DELETE | `/api/v1/users/{userId}/mutual-fund-purchases/{id}` | Remove a mutual fund purchase | userId* (path), id* (path) |  | 204 |

## Mutual fund sales

| Method | Path | Summary | Parameters | Body | Responses |
|---|---|---|---|---|---|
| GET | `/api/v1/users/{userId}/mutual-fund-sales` | List mutual fund sales | userId* (path) |  | 200 |
| POST | `/api/v1/users/{userId}/mutual-fund-sales` | Add a mutual fund sale | userId* (path) | MutualFundSaleRequest | 201 |
| PUT | `/api/v1/users/{userId}/mutual-fund-sales/{id}` | Change a mutual fund sale | userId* (path), id* (path) | MutualFundSaleChangeRequest | 200 |
| DELETE | `/api/v1/users/{userId}/mutual-fund-sales/{id}` | Undo a mutual fund sale | userId* (path), id* (path) |  | 204 |

## My notes

| Method | Path | Summary | Parameters | Body | Responses |
|---|---|---|---|---|---|
| GET | `/api/v1/notes` | List my notes |  |  | 200 |
| POST | `/api/v1/notes` | Add a note |  | NoteRequest | 201 |
| PUT | `/api/v1/notes/{id}` | Change a note | id* (path) | NoteRequest | 200 |
| DELETE | `/api/v1/notes/{id}` | Delete a note | id* (path) |  | 204 |

## Portfolio entries

| Method | Path | Summary | Parameters | Body | Responses |
|---|---|---|---|---|---|
| GET | `/api/v1/users/{userId}/portfolio-entries/{market}/months/{month}` | Get one month's entries | userId* (path), market* (path), month* (path) |  | 200 |
| PUT | `/api/v1/users/{userId}/portfolio-entries/{market}/months/{month}` | Replace one month's entries | userId* (path), market* (path), month* (path) | PortfolioMonthRequest | 200 |
| GET | `/api/v1/users/{userId}/portfolio-entries/{market}/summary` | Get the portfolio summary | userId* (path), market* (path) |  | 200 |

## Portfolio value sources

| Method | Path | Summary | Parameters | Body | Responses |
|---|---|---|---|---|---|
| GET | `/api/v1/users/{userId}/portfolio-value-sources/{market}` | List the asset types that show the typed amount | userId* (path), market* (path) |  | 200 |
| PUT | `/api/v1/users/{userId}/portfolio-value-sources/{market}/{assetType}` | Choose the typed amount or the holdings for STOCKS, ETFS or MUTUAL_FUNDS | userId* (path), market* (path), assetType* (path) | PortfolioValueSourceRequest | 200 |

## Portfolios

| Method | Path | Summary | Parameters | Body | Responses |
|---|---|---|---|---|---|
| GET | `/api/v1/portfolios` | List portfolios | page (query), size (query) |  | 200 |
| POST | `/api/v1/portfolios` | Create a portfolio |  | PortfolioRequest | 200 |
| GET | `/api/v1/portfolios/{id}` | Get a portfolio | id* (path) |  | 200 |
| PUT | `/api/v1/portfolios/{id}` | Replace a portfolio | id* (path) | PortfolioRequest | 200 |
| DELETE | `/api/v1/portfolios/{id}` | Delete a portfolio | id* (path) |  | 200 |

## Sector order

| Method | Path | Summary | Parameters | Body | Responses |
|---|---|---|---|---|---|
| GET | `/api/v1/users/{userId}/sector-order/{market}` | Get the sector order | userId* (path), market* (path) |  | 200 |
| PUT | `/api/v1/users/{userId}/sector-order/{market}` | Replace the sector order | userId* (path), market* (path) | SectorOrderRequest | 200 |

## Stock holdings

| Method | Path | Summary | Parameters | Body | Responses |
|---|---|---|---|---|---|
| GET | `/api/v1/users/{userId}/stock-holdings/{market}` | List stock holdings | userId* (path), market* (path) |  | 200 |
| POST | `/api/v1/users/{userId}/stock-holdings/{market}` | Add a stock holding | userId* (path), market* (path) | StockHoldingRequest | 201 |
| PUT | `/api/v1/users/{userId}/stock-holdings/{market}` | Replace all stock holdings of a market | userId* (path), market* (path) | StockHoldingsReplaceRequest | 200 |
| PUT | `/api/v1/users/{userId}/stock-holdings/{market}/{id}` | Change a holding's quantity, average cost and sector | userId* (path), market* (path), id* (path) | StockHoldingPositionRequest | 200 |
| DELETE | `/api/v1/users/{userId}/stock-holdings/{market}/{id}` | Remove a stock holding | userId* (path), market* (path), id* (path) |  | 204 |
| POST | `/api/v1/users/{userId}/stock-holdings/{market}/{id}/purchases` | Buy more of a holding | userId* (path), market* (path), id* (path) | StockPurchaseRequest | 200 |

## Stock sales

| Method | Path | Summary | Parameters | Body | Responses |
|---|---|---|---|---|---|
| GET | `/api/v1/users/{userId}/stock-sales/{market}` | List stock sales | userId* (path), market* (path) |  | 200 |
| POST | `/api/v1/users/{userId}/stock-sales/{market}` | Sell shares of a holding | userId* (path), market* (path) | StockSaleRequest | 201 |
| PUT | `/api/v1/users/{userId}/stock-sales/{market}/{id}` | Change a stock sale | userId* (path), market* (path), id* (path) | StockSaleChangeRequest | 200 |
| DELETE | `/api/v1/users/{userId}/stock-sales/{market}/{id}` | Remove a stock sale | userId* (path), market* (path), id* (path) |  | 204 |

## Watchlist column preferences

| Method | Path | Summary | Parameters | Body | Responses |
|---|---|---|---|---|---|
| GET | `/api/v1/users/{userId}/watchlist-column-preferences` | Get watchlist column preferences | userId* (path) |  | 200 |
| PUT | `/api/v1/users/{userId}/watchlist-column-preferences` | Replace watchlist column preferences | userId* (path) | WatchlistColumnPreferencesRequest | 200 |

## Watchlist export

| Method | Path | Summary | Parameters | Body | Responses |
|---|---|---|---|---|---|
| GET | `/api/v1/watchlists/export` | Export watchlists as CSV | market* (query), userId (query), watchlistId (query) |  | 200, 400, 404 |

## Watchlists

| Method | Path | Summary | Parameters | Body | Responses |
|---|---|---|---|---|---|
| GET | `/api/v1/watchlists` | List watchlists with tickers | market (query), userId (query) |  | 200 |
| POST | `/api/v1/watchlists` | Create a watchlist |  | WatchlistRequest | 200 |
| POST | `/api/v1/watchlists/import` | Import watchlists from CSV | market (query), userId (query) | object | 201 |
| POST | `/api/v1/watchlists/india/{id}/items` | Add stocks to an India watchlist | id* (path), userId (query) | BulkItemsRequest | 201 |
| DELETE | `/api/v1/watchlists/india/{id}/items/{symbol}` | Remove a stock from an India watchlist | id* (path), symbol* (path), userId (query) |  | 204 |
| POST | `/api/v1/watchlists/us/{id}/items` | Add stocks to a USA watchlist | id* (path), userId (query) | BulkItemsRequest | 201 |
| DELETE | `/api/v1/watchlists/us/{id}/items/{symbol}` | Remove a stock from a USA watchlist | id* (path), symbol* (path), userId (query) |  | 204 |
| GET | `/api/v1/watchlists/{id}` | Get a watchlist | id* (path) |  | 200 |
| PATCH | `/api/v1/watchlists/{id}` | Rename a watchlist | id* (path) | WatchlistRequest | 200 |
| DELETE | `/api/v1/watchlists/{id}` | Delete a watchlist | id* (path) |  | 200 |
| PATCH | `/api/v1/watchlists/{id}/favorite` | Mark or unmark a watchlist as favorite | id* (path), userId (query) | WatchlistFavoriteRequest | 200 |
| POST | `/api/v1/watchlists/{id}/items` | Add items to a watchlist | id* (path) | BulkItemsRequest | 200 |
| PUT | `/api/v1/watchlists/{id}/items/{symbol}` | Update a watchlist item | id* (path), symbol* (path) | WatchlistItemRequest | 200 |
| DELETE | `/api/v1/watchlists/{id}/items/{symbol}` | Remove an item from a watchlist | id* (path), symbol* (path) |  | 200 |
| PUT | `/api/v1/watchlists/{market}/favorite-symbols/{symbol}` | Mark or unmark a stock as favorite | market* (path), symbol* (path), userId (query) | WatchlistFavoriteRequest | 204 |
| PUT | `/api/v1/watchlists/{market}/order` | Save the order of the watchlist dropdown | market* (path), userId (query) | WatchlistOrderRequest | 204 |
