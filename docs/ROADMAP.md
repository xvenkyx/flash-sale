# Roadmap - 14 days

Every day has an **app track** and a **CI/CD and platform track**. Each feature ships through a
pipeline that becomes stricter as the project grows.

| Day | App track | CI/CD and platform track | Status |
|---|---|---|---|
| 1 | Monorepo, Maven BOM and parent, `common` module, Compose infrastructure (Postgres, Redis, Kafka, Keycloak) | Trunk-based development, repository ruleset, CODEOWNERS, commitlint, reusable workflows, path filters, ADRs | Done |
| 2 | Catalog service: JPA, Flyway, validation, Problem Details, Redis cache, OpenAPI | Quality gates: JaCoCo, Spotless, required checks (SonarCloud pending: needs an account) | Done |
| 3 | Inventory service: atomic Redis Lua reservation, optimistic locking, reservation TTL | Shift-left security: CodeQL, gitleaks, Renovate, SBOM + OSV-Scanner dependency scan | Done |
| 4 | Order service: idempotency keys, state machine, transactional outbox, Kafka | Testcontainers in CI, matrix builds, test reports on PRs | |
| 5 | Payment and notification: saga, compensation, retries, dead-letter topics, Resilience4j | Contract tests (Spring Cloud Contract) | |
| 6 | Gateway: Spring Cloud Gateway, rate limiting, OAuth2 with Keycloak | Supply chain: Jib images, Trivy, SBOM, cosign, SLSA provenance, GHCR | |
| 7 | Flash sale mechanics: ShedLock, virtual threads, cache warm-up, feature flags (OpenFeature + flagd) | release-please, Helm chart as an OCI artifact | |
| 8 | Frontend: React sale page, countdown, waiting room | Node pipeline, Playwright end-to-end tests | |
| 9 | Kubernetes on kind: Helm, probes, graceful shutdown, KEDA autoscaling | Ephemeral preview environment per PR | |
| 10 | Observability: Micrometer, Prometheus, Grafana, Tempo, JSON logs | SLOs as code, error budgets, Alertmanager | |
| 11 | dev, staging and prod environments | GitOps with Argo CD, promotion by PR, Kyverno, Sealed Secrets, approval gate | |
| 12 | Resilience tuning | Argo Rollouts canary gated on SLOs, self-hosted runners (ARC) | |
| 13 | k6 flash-sale scenarios, autoscaling off vs. on, zero-oversell check | Performance gate before promotion | |
| 14 | Chaos Mesh experiments during the sale | DORA metrics, demo script, diagrams, recorded demo | |

## Showcase moments

1. **Zero oversell:** 20,000 virtual users compete for 500 items; an automated check proves orders + remaining stock = 500.
2. **Autoscaling off vs. on:** the same spike twice, side by side in Grafana.
3. **Bad release rolls itself back:** a canary detects the error rate and reverts.
4. **Chaos mid-sale:** pods and a Kafka broker are killed; checkout SLOs hold.
5. **Release without deploying:** a feature flag opens the sale.
6. **Supply chain security:** an unsigned image is rejected at admission.
