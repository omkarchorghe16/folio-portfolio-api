# Architecture of folio-portfolio-api

What belongs to a person: monthly portfolio entries, stock holdings, watchlists, favorites, list orders, the ETF and crypto
catalogs and notes. It knows no prices and calls no provider. The whole system: `../folio-pro-ui/docs/architecture.md`.

## Where it sits

```mermaid
flowchart LR
    apps[Web and iPhone apps] --> nginx[nginx of folio-pro-ui]
    nginx -->|every /api/v1 path that is<br/>not an accounts path| api[folio-portfolio-api<br/>8081]
    api --> db[(PostgreSQL folio_pro<br/>schema public)]
    api -->|public keys, cached| accounts[folio-accounts-api]
```

The apps join holdings and watchlists with prices from folio-market-feed-svc by symbol. That service is never called from here.

## Technologies

Java 21, Spring Boot 4.2, Spring Data JPA, Flyway, Caffeine, Bucket4j, Micrometer. Checked by JUnit 5, MockMvc,
Testcontainers (the real migrations), ArchUnit, SpotBugs, JaCoCo and an OpenAPI snapshot.

## A request

```mermaid
flowchart LR
    req[Request] --> log[RequestLoggingFilter<br/>X-Request-ID]
    log --> scope[UserScopeFilter<br/>token, user of the request]
    scope --> limit[ImportRateLimitFilter<br/>CSV imports]
    limit --> controller[Controller] --> service[Service<br/>rules, CurrentUser, transaction]
    service --> repo[Repository<br/>USA or India table]
    service -.->|exception| problem[ApiExceptionHandler<br/>RFC 9457 body]
```

**Whose data.** The person is the account in the token. A `userId` in the path that is someone else's is 403 (an admin may
name anyone), a watchlist of someone else found by its id is 404, and a note always belongs to the caller, the admin included.

## Main flow: a holding saved from a watchlist

```mermaid
sequenceDiagram
    participant C as App
    participant P as portfolio
    participant D as Database
    C->>P: GET stock-holdings/{market}
    P->>D: holdings of the person
    P-->>C: list
    alt already held
        C->>P: PUT stock-holdings/{market}/{id}
    else new
        C->>P: POST stock-holdings/{market}
    end
    P->>P: owner, quantity and price rules
    P->>D: save
    P-->>C: saved holding
```

## Data

```mermaid
erDiagram
    ACCOUNT ||--o{ PORTFOLIO_ENTRIES : "one row per month and asset type"
    ACCOUNT ||--o{ STOCK_HOLDINGS : owns
    ACCOUNT ||--o{ WATCHLISTS : owns
    WATCHLISTS ||--o{ WATCHLIST_ITEMS : contains
    PORTFOLIO_ASSET_TYPES ||--o{ PORTFOLIO_SUB_ASSET_TYPES : groups
    PORTFOLIO_ASSET_TYPES ||--o{ PORTFOLIO_ENTRIES : classifies
    ACCOUNT ||--o{ MUTUAL_FUND_PURCHASES : bought
    ACCOUNT ||--o{ USER_NOTES : writes
```

`ACCOUNT` lives in the accounts service; only its id is stored here, without a foreign key. Portfolio, holding, watchlist and
sector tables exist twice, `…_usa` and `…_india`. Every table and migration: [code-map.md](code-map.md).

## Decisions

| Decision | Why |
|---|---|
| Separate US and India tables | Two currencies and two sets of symbols that must never be added together |
| Monthly amounts typed by hand instead of a transaction ledger | It is how the owner tracks; totals are calculated, not stored |
| No prices here | One owner of market data; this service stays fast when a provider is down |
| Favorites are read fresh, shared lists are cached | A star must show at once; ETF types rarely change |

## Known limits

- The tables are in the schema `public`, next to those of folio-market-feed-svc; only the names keep them apart.
- Lists are returned whole, without pages. Fine for hundreds of rows, not for thousands.
- `allow-anonymous` is `false` everywhere; only the test profile sets it to `true`.
- Only mutual funds have a purchase history. Stocks and ETFs have none, so no cost basis per lot, realised gain or time-weighted return.
