# Flash Sale Platform

An enterprise-style flash sale system: thousands of buyers competing for limited stock at 12:00,
built with Spring Boot microservices and delivered through a production-grade CI/CD pipeline.

[![CI](https://github.com/xvenkyx/flash-sale/actions/workflows/ci.yml/badge.svg)](https://github.com/xvenkyx/flash-sale/actions/workflows/ci.yml)

> Status: **Day 1 of 14**. See [docs/ROADMAP.md](docs/ROADMAP.md).

## Run the infrastructure locally

Requirements: Docker Desktop. Java and Maven are optional (the Maven wrapper downloads Maven).

```bash
docker compose -f deploy/compose/compose.yaml up -d --wait
```

| Component | Address | Purpose |
|---|---|---|
| PostgreSQL 18 | `localhost:5432` | One database and user per service: `catalog`, `inventory`, `orders`, `payments`, `keycloak` |
| Redis 8 | `localhost:6379` | Cache and atomic stock counters |
| Kafka 4 (KRaft) | `localhost:9092` | Events between services |
| Keycloak 26 | http://localhost:8180 | Identity provider, realm `flash-sale` |

Local-only test users in the `flash-sale` realm: `buyer1` and `saleadmin` (passwords in
`deploy/compose/keycloak/flash-sale-realm.json`). Keycloak admin console: `admin` / `admin`.

Stop everything with `docker compose -f deploy/compose/compose.yaml down` (add `-v` to delete the data).

## Build

```bash
./mvnw verify        # Linux/macOS
mvnw.cmd verify      # Windows
```

## Repository layout

```
pom.xml               aggregator (module list only)
platform/bom          versions for every library (Bill of Materials)
platform/parent       build rules shared by every module
libs/common           shared kernel: Money, EventEnvelope, ErrorCode
services/             Spring Boot services (from Day 2)
deploy/compose        local infrastructure
docs/adr              Architecture Decision Records
.github/workflows     CI pipelines (reusable workflows)
```

## How we work

- **Trunk-based development:** short-lived branches, pull requests into `main`, squash merges.
  See [ADR 0003](docs/adr/0003-trunk-based-development.md).
- **Conventional Commits:** `type(scope): subject`, checked locally by a git hook and in CI.
  Run `npm install` once to enable the hook.
- **Architecture decisions** are recorded in [docs/adr](docs/adr).
