# 2. One monorepo, built by Maven with a separate BOM and parent POM

- **Status:** Accepted
- **Date:** 2026-12-24

## Context

The platform has six Spring Boot services, a shared library, a frontend, infrastructure, deployment
manifests and load tests. We must choose how to lay out the code and how to keep library versions
consistent across services.

Options considered:

1. **One repository per service (polyrepo).** Strong isolation, but cross-service changes need
   coordinated PRs in several repos, and shared versions drift apart.
2. **Monorepo with independent builds.** One place to look, but every service still declares its own
   versions.
3. **Monorepo with a shared BOM and parent POM.** One place for versions (BOM), one place for build
   rules (parent), and path-filtered CI so each service still builds and deploys independently.

## Decision

We use option 3.

```
pom.xml                  aggregator: lists modules only
platform/bom             flash-sale-bom: <dependencyManagement> only (Spring Boot, Spring Cloud, our libs)
platform/parent          flash-sale-parent: Java level, plugins, enforcer rules; imports the BOM
libs/common              shared kernel: value types, event envelope, error codes - no Spring, no business logic
services/*               one module per deployable service, each inheriting flash-sale-parent
```

- The BOM and the parent are **separate** so the BOM can be imported by projects that must keep a
  different parent (for example another team's service) and still get our versions.
- Versions use Maven's CI-friendly `${revision}` property, set in `.mvn/maven.config` and overridable
  by CI; `flatten-maven-plugin` writes the real version into published POMs.
- `maven-enforcer-plugin` fails the build on a wrong Java/Maven version, duplicate dependency
  declarations, conflicting transitive versions (`dependencyConvergence`), or SNAPSHOT dependencies
  in a release.
- Services deploy independently: CI uses **path filters** to build and ship only what changed.
- `libs/common` stays deliberately small. Anything with business meaning belongs to the service that
  owns it; a large shared library would couple every service's release cycle.

## Consequences

- Upgrading Spring Boot is a one-line change, verified for every service in a single PR.
- Atomic cross-cutting changes (for example a new event field and its consumer) fit in one PR.
- A change to `platform/` or `libs/common` rebuilds every service, which is correct but slower;
  this is why both have strict code owners.
- The repository grows over time; path filters and build caching keep CI fast.
