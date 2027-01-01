---
applyTo: "**"
---

# Project rules: folio-portfolio-api

Repository-specific rules. The shared rules in the other `.github/instructions/` files (managed by
dev-standards) also apply; where this file is more specific, it wins. Edit this file here.

## Database

Local and dev (Docker, and Kubernetes namespace `dev`) use one database: `folio_pro` on the Mac's PostgreSQL.
Never create another one in Docker or Kubernetes (no database service, StatefulSet or volume). Tests keep their
throwaway databases.

## Layout and reference classes

- Base package `com.foliopro.api`, one package per feature: `watchlist`, `portfolio`, `holding`, `sector`, `etf`,
  `crypto`, `ipo`, `mutualfund` and `note`. A feature package holds its controllers (HTTP), services (use cases,
  transactions), JPA entities, repositories and DTOs. Shared code is in `common/config` (including `LoggingAspect`)
  and `common/exception/ApiExceptionHandler`. This replaces the shared rules' `controller` / `service` layer packages;
  the layering itself (controller -> service -> repository) still applies.
- Match `PortfolioController` / `PortfolioService` and `WatchlistController` / `WatchlistService`.
  Tests: `ApiIntegrationTest`, `WatchlistColumnPreferencesIntegrationTest`, `LoggingAspectTest`,
  `RequestLoggingFilterTest`,
  `FavoriteStockAndErrorIntegrationTest`.
- The project does not use Lombok; write constructors and loggers explicitly.

## Naming exceptions

- JPA entities end in `Entity`: `UsaWatchlistItemEntity`.
- Use verb + noun method names everywhere (`listWatchlists`, `createWatchlist`), including
  single-resource services.
- Wildcard imports are allowed only for the DTO holder classes (such as `WatchlistDtos.*`).
- Class and method names appear in `LoggingAspect` log lines; a rename must be mentioned for anyone
  searching logs.

## Persistence

- Flyway owns the schema (`src/main/resources/db/migration`); Hibernate only validates it. Add a new
  `V<n>__<description>.sql` for every schema change and never edit an applied one.
- Every migration that changes a table must be mirrored in `src/test/resources/test-schema.sql`, or
  the H2 tests will not match production. Flyway is off in the H2 tests; `PostgresMigrationIntegrationTest` (Testcontainers,
  tag `postgres`) runs the real migrations on PostgreSQL 16 and fails when `test-schema.sql` is out of step.
- USA and India watchlists and items are stored in separate tables and entities. USA items reference
  USA watchlists and India items reference India watchlists; never reintroduce a shared item table
  or a cross-market foreign key.
- The `folio_pro` database is shared with `../folio-market-feed-svc`, which creates its own tables in
  the same `public` schema through Hibernate. This service owns `portfolios`, `holdings`,
  `portfolio_entries_*`, `portfolio_asset_types_*`, `portfolio_sub_asset_types_*`, `stock_holdings_*`, `stock_sales`, `goals`, `goal_links`, `watchlists_*`, `watchlist_items_*` and
  `watchlist_column_preferences`, `favorite_sectors_*`, `sector_orders_*`, `mutual_fund_*` and `user_notes`.

## Who is calling

- `auth/UserScopeFilter` makes every `/api` call answer for the person in its access token (RS256, made by
  `../folio-accounts-api`, checked with its public key from `ACCOUNTS_JWKS_URL`). Never trust a `userId` from the client without
  it: new endpoints take the user from the path or query (the filter enforces it, and fills it in when a call names none) or
  from `CurrentUser`, and a lookup by another key (such as a watchlist id) must check the owner with `CurrentUser.mayAccess`.
- A filter reads the path with `common/config/RequestPaths.of(request)`, never `getRequestURI()`: Spring decodes the path before it
  finds the controller, so `/api/v1/%75sers/2/...` would otherwise pass the check and still be answered.
- The admin is account 1, so every row stored before sign in belongs to the admin. A new user starts with no rows, except the crypto list: the first `GET /crypto-catalog` copies the fixed starter list (user 0, V27) once (`CryptoStarterCatalog`).
- `ALLOW_ANONYMOUS` is `false` in the k8s deployment and compose (since 2026-12-22): a call without a token is refused. The code
  default is `false` too (since 2026-12-26); only the test profile sets `true`; `portfolio_auth_requests_total{result="anonymous"}` counts any anonymous call.
- Tests that need another application context use their own H2 URL, because each context runs `test-schema.sql` again.

## Logging

- `LoggingAspect` picks what to log by stereotype (`@RestController`, `@Service`), because controllers and services sit
  in the feature packages. A use-case class without one is not logged unless the pointcut names it, as it does
  `PortfolioSummaryCalculator`.
- `LoggingAspect` logs start/completion and duration of public controller and service methods with
  HTTP method and sanitized path; do not add per-method logs.
- Unknown paths answer 404 and wrong methods 405; the catch-all handler is for unexpected errors only.
- `ApiExceptionHandler` logs handled 4xx without payloads (validation: field names) and 5xx with stack traces.
- `common/config/RequestLoggingFilter` logs each request once with status and duration, and puts the `requestId` MDC
  value (the `X-Request-ID` header) on every line of the request.
- `APP_LOG_LEVEL` sets the `com.foliopro.api` log level; container logs:
  `docker compose logs -f folio-pro-api`.

## Integrations

- No external market-data provider is integrated here; market data lives in
  `../folio-market-feed-svc`. Use `spring-boot-provider-integration` only if one is explicitly added.

## Docs, API contract and deployment

- Start from `docs/INDEX.md`: it says which file answers which question and which to update for which change.
  `docs/code-map.md` lists every controller and migration; `bash scripts/check-docs.sh` checks it.
- Public API docs: OpenAPI annotations, `docs/API_ENDPOINTS.md`, `README.md` and
  `postman/Folio-Pro-API.postman_collection.json` (environment
  `postman/Folio-Pro-Local-and-Dev.postman_environment.json`).
- Docker Compose (`docker compose up --build -d`, reads `.env`) runs only the app, which connects
  to PostgreSQL on the Mac host through `host.docker.internal:5432`. The `Dockerfile` is multi-stage and
  builds the jar itself. `k8s/` and `scripts/deploy-local-k8s.sh` are optional, Docker Desktop only.
- `k8s/deployment.yaml` uses the `Recreate` strategy (frees database connections before the new pod starts) and at
  most 5 database connections.
- `.github/workflows/ci-cd.yml` tests and builds the image on every push and pull request, publishes it to GHCR
  from `main`, and deploys to Docker Desktop Kubernetes through the self-hosted Mac runner (label `folio-dev`) when
  the repository variable `KUBE_DEPLOY_ENABLED` is `true`; optional secret `APP_SECRETS_ENV`.
  `../folio-market-feed-svc` has the same workflow and `../folio-pro-ui` the same publish and deploy jobs; keep them alike. The deploy job must never
  run for pull requests (public repository).
- `../folio-pro-ui` runs this API with the UI and folio-market-feed-svc: its `compose.yaml` includes this
  `compose.yaml` (service name `folio-pro-api`) and its `scripts/deploy-local-k8s.sh` calls this repository's
  script (Service `folio-pro-api` in namespace `dev`). Keep those names, or update the UI repository's nginx
  routing (`docker/nginx.conf.template`, `k8s/deployment.yaml`) with them.
- Secrets come from environment variables or the git-ignored `.env` (copy `.env.example`).

## Rate limit (CSV imports)

`common/ratelimit/ImportRateLimitFilter` (Bucket4j, runs right after `UserScopeFilter`) limits the two CSV imports, `POST
/api/v1/watchlists/import` and `POST /api/v1/etf-catalog/{market}/import` (also under `/users/{id}/`), each of which parses up to
5 MB: per person (the account of a valid token, `ratelimit.import-per-user-per-minute`, 10) and per client address
(`ratelimit.import-per-address-per-minute`, 30). Past a limit: 429, `Retry-After` and the standard problem with the wait in the
text. The address is the LAST `X-Forwarded-For` entry (what nginx appended; earlier ones can be forged, so keep the service port
closed to the outside) and is never logged. Buckets are in memory and per instance. A new import endpoint goes into
`IMPORT_POST` and `ImportRateLimitFilterTest`. Tests run with `ratelimit.enabled=false` (`application-test.yml`);
`ImportRateLimitWiringTest` turns it on. Metric `ratelimit_requests_total{group="import",scope,result}`.

## JSON (Jackson 3)

- Spring Boot 4 uses Jackson 3: classes are in `tools.jackson.*` (annotations stay in `com.fasterxml.jackson.annotation`) and
  its exceptions are unchecked. Read a `JsonNode` with a default (`asString("")`, `asInt(0)`): the forms without one throw on
  a missing or odd value. Keep `spring.jackson.use-jackson2-defaults: true`; tests build theirs with
  `JsonMapper.builderWithJackson2Defaults()`.

## Static checks (SpotBugs and ArchUnit)

Both run in `mvn verify` (and so in CI) and fail the build.

- **SpotBugs** (with FindSecBugs, medium confidence and above) scans the compiled main code. Run it alone with
  `mvn compile spotbugs:check`. Fix a finding first. Only when it is not a bug here, accept it in `spotbugs-exclude.xml` with the
  reason written above the entry, as narrow as possible (a bug pattern and a class), never a package.
- **ArchUnit** `ArchitectureTest` holds the structure rules of these instructions: controllers do not use repositories, services
  and repositories do not know controllers, no `@Transactional` on controllers or repositories, names, and no application-wide
  `controller`, `service`, `dto` or `model` package. No field injection and no Lombok.
- Feature packages have no cycles (`common` is left out): the rule is strict, not frozen.
  A new rule goes into `ArchitectureTest`; fix the code before you add an exception.

## Before finishing

- [ ] The tests of the changed code pass: `mvn test -Dtest='Watchlist*Test'` (add `ArchitectureTest` for a new or moved class,
      `OpenApiSnapshotTest` for an endpoint, `PostgresMigrationIntegrationTest` for a migration). Do not run the whole suite or
      `mvn verify` before a push (owner, 2026-12-28): the pipeline runs everything before it deploys. Run it all only for a change
      that reaches everywhere, such as a version update or `common`.
- [ ] Flyway migration mirrored in `test-schema.sql`.
- [ ] If an endpoint contract changed, the Angular app (`../folio-pro-ui`,
      `src/app/core/services/`) is checked and updated.

## Observability

Micrometer metrics are served at `/actuator/prometheus`; `MeterRegistry` adds your own. The dashboards are in
`../folio-pro-ui/k8s/logging/` (see its `docs/monitoring.md`): add or change the panel there for a new signal.

## Errors

Always `Problems.of(status, message, details)`: an RFC 9457 `application/problem+json` body plus `message`, `details` and
`timestamp` that the web app reads. Never a hand-built map or record, also in a filter (`UserScopeFilter` writes the same
body). A new handler goes in `ApiExceptionHandler`; `ErrorContractTest` shows the shape. Spring's own request errors keep
their status; only an unknown exception is a 500.

## Caching

Caffeine caches (`common/config/CacheConfig`, one place for names, time to live and size) hold plain records, never JPA
entities and never anything that differs per user. A `@Cacheable` read needs a `@CacheEvict` on every method that writes the
same tables, in the same class, and a time to live as the safety net for writes that bypass the service. Calls inside one
bean are not cached, so the cached method lives in its own bean. The eviction runs after the commit (`@EnableCaching` has
a higher precedence than the transaction advice). Caches live in one instance's memory: with several replicas a change
reaches the others when their entries expire. Tests that change tables with `JdbcTemplate` must clear the cache.
`etfCatalog` (10 minutes) holds the ETF types, ETFs and their places per market (`etf/EtfSharedCatalog`); favorites are read
fresh on every call. The hit ratio is the panel "Cache hit ratio" of the overview dashboard.
