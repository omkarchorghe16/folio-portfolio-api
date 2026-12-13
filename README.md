# Folio Pro API

Java 21 / Spring Boot REST backend for the Angular Folio Pro prototype. The frontend repository is `omkarchorghe16/folio-pro-ui`; this API keeps its US/India watchlist workflow and DTO fields compatible with `wealth.models.ts`. It follows the same Java 21 / Spring Web / JPA / PostgreSQL / OpenAPI approach as `folio-market-feed-svc`, and both services share the `folio_pro` database (this service owns its tables through Flyway).

## How the Angular app uses this API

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
- `/etf-catalog/{us|india}` for the ETF page: ETF types, ETFs, their order, favorite ETFs and favorite types per user, and CSV `export` / `import` (type names in the first row, symbols below) (see `docs/API_ENDPOINTS.md`, section 10).

- `GET /users/1/mutual-fund-preferences`, `PUT /users/1/favorite-mutual-funds/{schemeCode}`, `PUT /users/1/favorite-mutual-fund-categories/{categoryKey}`, `PUT /users/1/mutual-fund-order/categories[/{categoryKey}]` for the stars and order on the Mutual Funds page (tables `mutual_fund_favorites` and `mutual_fund_orders`, V23). The funds themselves live in folio-market-feed-svc (`mf_*`); scheme codes and category keys are stored as given.
- `/crypto-catalog` for the Crypto page (US only): the user's own groups of coins, coins, order and favorites, in tables `crypto_*` (see `docs/API_ENDPOINTS.md`, section 11). Migration V22 seeds 12 groups and 74 coins for user 1.

Prices, market cap and fundamentals are **not** stored here. The UI loads them per symbol from
`folio-market-feed-svc` (port 8082): FMP profiles for US, Tapetide profiles for India.

Contract notes: IDs are numeric; pages are zero-based with `size` 1–100 (default 15); bulk item adds
are atomic and duplicate symbols fail with 400. There is no authentication: `userId` defaults to `1`
everywhere and is not authorization-checked, so this service is **development-only** and must not be
publicly exposed. Add Spring Security and real ownership checks before production.

## Endpoints

All paths use `/api/v1`. OpenAPI is available at `/v3/api-docs`; Swagger UI at `/swagger-ui.html`.
See [docs/API_ENDPOINTS.md](docs/API_ENDPOINTS.md) for a per-endpoint reference, including the database tables and queries each endpoint uses.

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
| PUT, DELETE | `/users/{userId}/stock-holdings/{market}/{id}` | Change quantity, average cost and sector / remove (204) |
| GET | `/users/{userId}/favorite-sectors/{market}` | IDs of the user's favorite research sectors (`us` or `india`) |
| PUT | `/users/{userId}/favorite-sectors/{market}/{sectorId}` | `{"isFavorite": true}`: add or remove a favorite sector (204; repeating it changes nothing) |
| GET | `/users/{userId}/favorite-ipos/{market}` | IDs of the user's favorite IPOs (`us` or `india`; an IPO id is the text id the IPO list of folio-market-feed-svc gives it) |
| PUT | `/users/{userId}/favorite-ipos/{market}/{ipoId}` | `{"isFavorite": true}`: add or remove a favorite IPO (204; repeating it changes nothing) |
| GET, PUT | `/users/{userId}/ipo-order/{market}` | The user's order of the IPO list, top first; PUT `{"ipoIds": ["a", "b"]}` replaces it, an empty list removes it |
| GET | `/users/{userId}/mutual-fund-preferences` | Favorite funds (scheme codes) and categories (keys), the category order and each category's fund order |
| PUT | `/users/{userId}/favorite-mutual-funds/{schemeCode}`, `/favorite-mutual-fund-categories/{categoryKey}` | Body `{"isFavorite": true}`; repeating changes nothing (204) |
| PUT | `/users/{userId}/mutual-fund-order/categories` | Body `{"categoryKeys": [...]}`, top first; an empty list removes it |
| PUT | `/users/{userId}/mutual-fund-order/categories/{categoryKey}` | Body `{"schemeCodes": [...]}`: the order of the funds in that category |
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

Errors have `{timestamp,status,error,message,details}`. Validation errors map field names to messages. Watchlists are sorted with favorites first, then by ID; other lists are sorted by ID. Duplicate item symbol (case-insensitive) returns HTTP 400; missing resource returns 404. CSV imports validate the complete file before saving and save all watchlists/items atomically; duplicate names or symbols within the file, malformed CSV, and invalid symbols fail the import. Re-importing never removes existing stocks: same-named watchlists of the same user and market receive the new symbols, and the response reports `watchlistsCreated`, `watchlistsUpdated`, `itemsCreated` and `itemsSkipped`.

Watchlists and items are stored in separate USA and India tables: `watchlists_usa`/`watchlist_items_usa` and `watchlists_india`/`watchlist_items_india`. Each items table has a foreign key to its corresponding watchlist table. Flyway migrations move existing rows into the market-specific tables, preserve IDs and item links, remove quote/technical columns, and initialize `is_favorite` to false. All watchlist endpoints accept `US`, `USA` or `India` (case-insensitive) for `market`; values are stored and returned as `US` or `India`.

USA and India watchlists both have `user_id` (default `1`) and `is_favorite` (default `false`) columns. The create-watchlist request can include `userId`, and CSV import accepts it as a query parameter. The favorite endpoint returns 404 for a watchlist owned by another user. The user ID is a development placeholder and is not authenticated.

### Postman

Import `postman/Folio-Pro-API.postman_collection.json` and `postman/Folio-Pro-Local-and-Dev.postman_environment.json` into Postman. The shared environment contains `localBaseUrl`, `devBaseUrl`, and the active `baseUrl` used by requests. `baseUrl` defaults to `http://localhost:8081`; replace it with `devBaseUrl` when testing a deployed dev API. Update the `devBaseUrl` placeholder with your actual dev server URL first. To run locally with the Spring `dev` profile and its sample data:

```bash
mvn spring-boot:run -Dspring-boot.run.profiles=dev
```

In the collection, the CSV import request uses `multipart/form-data`; choose the CSV file in its `file` form-data field. `importMarket` is `USA` by default; change it to `India` to write the imported lists to `watchlists_india`. The two export requests use the same `importMarket` and `userId`; use **Send and Download** to save the CSV. Create portfolio/watchlist requests update `portfolioId` and `watchlistId` from their responses. Delete requests are explicitly marked destructive.

### Examples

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

## Prerequisites / run

- JDK 21, Maven 3.9+, PostgreSQL 15+.
- Set `POSTGRES_URL` (JDBC URL), `POSTGRES_USER`, and `POSTGRES_PASSWORD`; defaults are local development convenience only. `FRONTEND_ORIGIN` defaults to `http://localhost:4200`; use an exact origin, not wildcard. `SERVER_PORT` defaults to 8081.
- `APP_LOG_LEVEL` controls application package logging and defaults to `INFO`; use `DEBUG` locally
  when investigating application behavior.
- Create a PostgreSQL database `folio_pro`, then run:

```bash
export POSTGRES_URL=jdbc:postgresql://localhost:5432/folio_pro
export POSTGRES_USER=folio_pro
export POSTGRES_PASSWORD=admin
export FRONTEND_ORIGIN=http://localhost:4200
mvn spring-boot:run -Dspring-boot.run.profiles=dev
mvn test
```

Flyway applies `src/main/resources/db/migration`. Optional `dev` profile seeds two sample watchlists only when watchlists are empty; it inserts no holdings and never claims live prices. Keep secrets in environment/secret manager; no provider credentials are configured. No market-data provider is integrated; the API does not serve prices or quotes.

## Docker Compose

Docker Compose runs only the API, available at `http://localhost:8081`. It does not start PostgreSQL:
the container connects to the shared `folio_pro` database on the Mac, so that server must be running
(`brew services start postgresql@16`) and accept connections from Docker Desktop.

```bash
cp .env.example .env
# Set POSTGRES_PASSWORD to a local-only value in the ignored .env file.
docker compose up --build -d
docker compose ps
```

The API container connects to `host.docker.internal:${POSTGRES_HOST_PORT}` (default `5432`). Spring
Boot run directly on the host uses the same database through the configured default
`localhost:5432`. The image builds the jar itself (multi-stage `Dockerfile`), so no local JDK or
Maven is needed and there is no stale `target/` jar to rebuild first.

To run this API together with the UI and folio-market-feed-svc, use `docker compose up --build -d`
in `../folio-pro-ui` (http://localhost:8080); it includes this `compose.yaml` and reads this `.env`. Stop the container with `docker compose down`; it never touches database data,
because the database lives outside Compose. Do not commit `.env` or put secrets in the Docker image.

Every request is logged once with its status and duration (INFO, WARN for 4xx, ERROR for 5xx; not `/actuator`),
and each line shows an ID in brackets: the request's `X-Request-ID`, returned in the response headers. Search the
logs for it to see everything one request did. A failed controller or service call adds a line with the exception
type and the file and line where it started; server errors add the stack trace. On Kubernetes, run
`bash scripts/folio-pro.sh logs k8s errors` in `../folio-pro-ui`.

Application controller/service invocation logs and exceptions are written to standard output.
Follow container logs with `docker compose logs -f folio-pro-api`; set `APP_LOG_LEVEL=DEBUG` in
`.env` to increase application detail. Method arguments and request bodies are intentionally not
logged. Unexpected API exceptions include a stack trace in the server logs while the client receives
the existing sanitized 500 response.

## Optional Docker Desktop Kubernetes

The `k8s/` manifests and `scripts/deploy-local-k8s.sh` provide a local-only Docker Desktop
deployment. Build the image first (`docker build`, no Maven step needed), create an ignored `application-k8s.env` with database connection
values reachable from Docker Desktop Kubernetes (for a Mac-hosted PostgreSQL instance,
`POSTGRES_URL=jdbc:postgresql://host.docker.internal:5432/folio_pro`), and deploy with:

```bash
tag="local-$(date +%Y%m%d%H%M%S)"
docker build -t "folio-pro-api:$tag" .
# Store POSTGRES_URL, POSTGRES_USER, POSTGRES_PASSWORD, and FRONTEND_ORIGIN in
# application-k8s.env (KEY=value, one per line); this file is ignored by git.
bash scripts/deploy-local-k8s.sh "$tag"
```

Use a new tag for every build: the cluster can keep running its cached copy of a reused tag.
The Deployment uses the `Recreate` strategy and at most 5 database connections: the old pod stops before the new
one starts, so the service is briefly unavailable on each deploy.

Set `APP_SECRETS_FILE` to use a different env file. The script refuses to deploy unless the active
Kubernetes context is `docker-desktop`, the image exists locally, and the env file is present. It
creates/updates a Kubernetes Secret from that ignored env file and verifies readiness. No cloud
cluster is configured for the GitHub Actions deploy (see below). `bash scripts/deploy-local-k8s.sh` in
`../folio-pro-ui` builds and deploys this API, folio-market-feed-svc and the UI together, using this
script and this `application-k8s.env`. Behind the UI's nginx all calls are same-origin, so
`FRONTEND_ORIGIN` only matters for direct calls to the API.

## CI/CD (GitHub Actions)

`.github/workflows/ci-cd.yml` matches the folio-market-feed-svc and folio-pro-ui pipelines and runs on every push,
pull request and manual run:

| Job | Runs on | Does |
|---|---|---|
| Build | every run | `mvn -DskipTests package` |
| Tests and Docker image | every run | `mvn package` (all tests, H2, no database) and `docker build`; uploads the Surefire reports |
| Publish image to GHCR | pushes to `main`, manual runs | pushes `ghcr.io/omkarchorghe16/folio-portfolio-api:<sha>` and `:latest` to the GitHub Container Registry |
| Deploy to dev (Docker Desktop Kubernetes) | pushes to `main` and manual runs on `main`, once enabled | on the self-hosted runner on the Mac: builds the image, updates the `folio-pro-secrets` Secret from the repository secret `APP_SECRETS_ENV` (the `KEY=value` lines of `application-k8s.env`) when set, otherwise keeps the one `scripts/deploy-local-k8s.sh` created, applies `k8s/` to namespace `dev` and waits for the rollout |

The deploy job runs on a GitHub Actions runner installed on the Mac (label `folio-dev`), because GitHub's own machines
cannot reach Docker Desktop. It is skipped until the repository variable `KUBE_DEPLOY_ENABLED` is `true`, and it never
runs for pull requests. It uses the same names as `scripts/deploy-local-k8s.sh`, so local deploys work as before. The
one-time setup for all three repositories (fork pull request approval, runner install, the variable) is in the
folio-pro-ui README, section "Deploy from GitHub to Docker Desktop (dev)".

**Merged branches are deleted automatically.** `.github/workflows/delete-merged-branches.yml` deletes a pull request's
branch when the pull request is merged (not for forks, and not while another open pull request uses the branch). To
clean up branches merged earlier, run **Actions → Delete merged branches → Run workflow**: with *dry run* ticked it only
lists them. A deleted branch can be restored with **Restore branch** on its pull request page.

## Engineering conventions

Code is grouped by feature under `src/main/java/com/foliopro/api/`: `watchlist/`, `portfolio/`, `holding/`,
`sector/`, `etf/`, `crypto/`, `ipo/` and `mutualfund/`, each with its controllers, services, entities, repositories and
DTOs. Shared logging, web configuration and error handling are in `common/`. Tests mirror these packages.

Repository-specific Copilot guidance is in `.github/copilot-instructions.md`, with Java coding,
architecture, Spring Boot, and logging rules under `.github/instructions/`. Reusable workflows for
architecture, JPA, REST APIs, testing, logging, and future provider integrations are under
`.github/skills/`. These instructions supplement the existing implementation and do not introduce
news-scheduler jobs, notification channels, or provider credentials into this application.

## Tests and limitations

`mvn test` runs Spring integration tests against H2 (`src/test/resources/test-schema.sql`, which must be kept in step with the Flyway migrations). They cover CRUD, bulk duplicate handling, listing every watchlist and item without pagination, request validation, CSV import into both markets (including adding to existing same-named watchlists), CSV export and its round trip back through the import, one watchlist name per user and market, favorites and their ordering, column preferences, favorite sectors, the sector order, favorite IPOs and the IPO order. There is intentionally no authentication or multi-user authorization, and this API serves no market data or financial advice. Known gaps are listed in [docs/API_ENDPOINTS.md](docs/API_ENDPOINTS.md#10-known-issues--improvement-notes).
