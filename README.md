# Folio Pro API

Java 21 / Spring Boot REST backend for the Angular Folio Pro prototype. The frontend repository is `omkarchorghe16/folio-pro-ui`; this API keeps its US/India watchlist workflow and DTO fields compatible with `wealth.models.ts`. It follows the same Java 21 / Spring Web / JPA / PostgreSQL / OpenAPI approach as `folio-market-feed-svc`, and both services share the `folio_pro` database (this service owns its tables through Flyway).

## Documentation

Each topic has its own file; `docs/INDEX.md` says which one answers which question.

| Topic | File |
|---|---|
| Which file answers what | [docs/INDEX.md](docs/INDEX.md) |
| Exact endpoints (generated from the code) | [docs/api-reference.md](docs/api-reference.md) |
| Controller → package → service → tables, and every migration | [docs/code-map.md](docs/code-map.md) |
| Which calls the Angular app makes | [docs/ui-usage.md](docs/ui-usage.md) |
| Endpoint list, Postman and examples | [docs/endpoints.md](docs/endpoints.md), [docs/API_ENDPOINTS.md](docs/API_ENDPOINTS.md) |
| Run locally, Docker Compose, Kubernetes, CI/CD | [docs/running-and-deploy.md](docs/running-and-deploy.md) |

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

`mvn verify` also checks line coverage with JaCoCo (minimum in `pom.xml`, `coverage-gate`; the report is `target/site/jacoco/index.html`). Raise the minimum when coverage rises; never lower it to pass.

`mvn test` runs Spring integration tests against H2 (`src/test/resources/test-schema.sql`, which must be kept in step with the Flyway migrations). `PostgresMigrationIntegrationTest` (tag `postgres`) also starts the application on a throwaway PostgreSQL 16 in Docker with Flyway on and Hibernate validating, as in production, and fails when `test-schema.sql` drifts from the migrations; it is skipped when Docker is not running, and `mvn verify -DexcludedGroups=postgres` (or the `excludedGroups` property in `pom.xml`) leaves it out. The H2 tests cover CRUD, bulk duplicate handling, listing every watchlist and item without pagination, request validation, CSV import into both markets (including adding to existing same-named watchlists), CSV export and its round trip back through the import, one watchlist name per user and market, favorites and their ordering, column preferences, favorite sectors, the sector order, favorite IPOs and the IPO order. There is intentionally no authentication or multi-user authorization, and this API serves no market data or financial advice. Known gaps are listed in [docs/API_ENDPOINTS.md](docs/API_ENDPOINTS.md#14-known-issues--improvement-notes).
