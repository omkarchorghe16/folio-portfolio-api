# Documentation index

Open the one file that answers your question; do not read the whole README.

| Question | File |
|---|---|
| Which class serves an endpoint, which tables does it use, what does a migration do? | `docs/code-map.md` |
| Exactly what does endpoint X accept and return, and which queries run? | `docs/API_ENDPOINTS.md` |
| Which endpoints does the Angular app call, and why? | `docs/ui-usage.md` |
| Endpoint overview, Postman, example requests | `docs/endpoints.md` |
| How do I run it locally, in Docker or Kubernetes, and how does CI/CD deploy? | `docs/running-and-deploy.md` |
| What rules must code follow? | `.github/instructions/*.instructions.md` and `.github/skills/*/SKILL.md` |
| Tests and known limits | `README.md` |

## Keeping them current

| Change | Update |
|---|---|
| Controller, endpoint, DTO | `docs/code-map.md`, `docs/API_ENDPOINTS.md`, `docs/ui-usage.md` if the UI calls it, the Postman collection, and `../folio-pro-ui` if the contract changed |
| Table or Flyway migration | `docs/code-map.md`, `src/test/resources/test-schema.sql` |
| Run, Docker, Kubernetes or CI step | `docs/running-and-deploy.md` |

`bash scripts/check-docs.sh` (also run by the pipeline) fails when a controller or migration is missing from
`docs/code-map.md`, when a docs link is broken, and, on a pull request, when a controller or migration changed without
`docs/code-map.md`.
