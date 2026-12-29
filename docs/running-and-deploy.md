# Prerequisites / run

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

# Docker Compose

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

# Optional Docker Desktop Kubernetes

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

# CI/CD (GitHub Actions)

`.github/workflows/ci-cd.yml` matches the folio-market-feed-svc pipeline and runs on every push,
pull request and manual run:

| Job | Runs on | Does |
|---|---|---|
| Tests and coverage gate | every run | docs check, then `mvn verify` in two test processes, without SpotBugs (H2, plus `PostgresMigrationIntegrationTest` on a PostgreSQL 16 container that the runner's Docker starts, no database to set up; then the JaCoCo line-coverage gate in `pom.xml`. To skip the container test: `-DexcludedGroups=postgres` on that command); uploads the Surefire and JaCoCo reports |
| Bug scan (SpotBugs) | every run, side by side with the tests | `mvn compile spotbugs:check` |
| Docker image | other branches and pull requests | `docker build`, to prove the image still builds |
| Publish image to GHCR | pushes to `main`, manual runs | pushes `ghcr.io/omkarchorghe16/folio-portfolio-api:<sha>` and `:latest` to the GitHub Container Registry |
| Deploy to dev (Docker Desktop Kubernetes) | pushes to `main` and manual runs on `main`, once enabled | on the self-hosted runner on the Mac: builds the image, updates the `folio-pro-secrets` Secret from the repository secret `APP_SECRETS_ENV` (the `KEY=value` lines of `application-k8s.env`) when set, otherwise keeps the one `scripts/deploy-local-k8s.sh` created, applies `k8s/` to namespace `dev` and waits for the rollout |

Publish and deploy run side by side once the tests and the scan pass. A push with only documentation or assistant rules runs the docs
check and skips the rest (`scripts/ci-scope.sh`); `docs/openapi.json` counts as code, because a test reads it.

The deploy job runs on a GitHub Actions runner installed on the Mac (label `folio-dev`), because GitHub's own machines
cannot reach Docker Desktop. It is skipped until the repository variable `KUBE_DEPLOY_ENABLED` is `true`, and it never
runs for pull requests. It uses the same names as `scripts/deploy-local-k8s.sh`, so local deploys work as before. The
one-time setup for all three repositories (fork pull request approval, runner install, the variable) is in the
`../folio-pro-ui/docs/running-and-deploy.md`, section "Deploy from GitHub to Docker Desktop (dev)".

**Merged branches are deleted automatically.** `.github/workflows/delete-merged-branches.yml` deletes a pull request's
branch when the pull request is merged (not for forks, and not while another open pull request uses the branch). To
clean up branches merged earlier, run **Actions → Delete merged branches → Run workflow**: with *dry run* ticked it only
lists them. A deleted branch can be restored with **Restore branch** on its pull request page.
