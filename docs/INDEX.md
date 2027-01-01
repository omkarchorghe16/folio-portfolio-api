# Documentation index

Open the one file that answers your question; do not read the whole README.

| Question | File |
|---|---|
| I am new: what does it talk to, how is a request scoped to a person, why is it built so? | `docs/architecture.md` (Mermaid diagrams) |
| Which class serves an endpoint, which tables does it use, what does a migration do? | `docs/code-map.md` |
| What are the exact paths, parameters, bodies and status codes? (generated, one table per tag) | `docs/api-reference.md` (from `docs/openapi.json`) |
| Exactly what does endpoint X accept and return, and which queries run? | `docs/API_ENDPOINTS.md` |
| Which endpoints does the Angular app call, and why? | `docs/ui-usage.md` |
| Endpoint overview, Postman, example requests | `docs/endpoints.md` |
| How do I run it locally, in Docker or Kubernetes, and how does CI/CD deploy? | `docs/running-and-deploy.md` |
| What rules must code follow? | `.github/instructions/*.instructions.md` and `.github/skills/*/SKILL.md` |
| Tests and known limits | `README.md` |

## Keeping them current

| Change | Update |
|---|---|
| Controller, endpoint, DTO | `docs/openapi.json` and `docs/api-reference.md` (regenerate), `docs/code-map.md`, `docs/API_ENDPOINTS.md`, `docs/ui-usage.md` if the UI calls it, the Postman collection, and `../folio-pro-ui` if the contract changed |
| Table or Flyway migration | `docs/code-map.md`, `src/test/resources/test-schema.sql` |
| Technology, main flow or design decision | `docs/architecture.md` |
| Run, Docker, Kubernetes or CI step | `docs/running-and-deploy.md` |

Every endpoint, parameter and request field needs a description in Swagger: `@Operation(description = ...)` for the endpoint, and an annotation or
`src/main/resources/openapi/descriptions.properties` (read by `common/config/OpenApiDescriptions`) for the others. `OpenApiSnapshotTest` names what is
missing.

After changing an endpoint run `mvn test -Dtest=OpenApiSnapshotTest -Dopenapi.update=true` and
`python3 scripts/openapi-to-md.py`, and commit `docs/openapi.json` and `docs/api-reference.md`; the unit test and the docs
check fail when they are stale.

`bash scripts/check-docs.sh` (also run by the pipeline) fails when a controller or migration is missing from
`docs/code-map.md`, when a docs link is broken, and, on a pull request, when a controller or migration changed without
`docs/code-map.md`.
