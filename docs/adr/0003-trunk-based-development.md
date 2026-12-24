# 3. Trunk-based development with short-lived branches and squash merges

- **Status:** Accepted
- **Date:** 2026-12-24

## Context

We want to deploy many times a day with low risk. Long-lived branches (GitFlow's `develop` and
`release/*`) delay integration, produce large painful merges, and hide problems until late.

## Decision

- `main` is the **trunk** and is always releasable. Nobody pushes to it directly.
- Work happens on **short-lived branches** (hours to at most a day or two), merged through a pull request.
- A **repository ruleset** on `main` requires: a pull request, the `ci-gate` check passing, linear
  history, and no force pushes or deletion. Code-owner review is enabled when a second maintainer joins
  (GitHub does not let authors approve their own PRs).
- PRs are **squash-merged**, so each PR becomes exactly one commit on `main`. The PR title must be a
  Conventional Commit; it is validated in CI and becomes the commit message that release tooling reads.
- Unfinished features are merged **behind feature flags** (Day 7) instead of being kept on a branch.
- Releases are cut from `main` by tagging (release-please, Day 7), not by release branches.

## Consequences

- Integration problems surface within hours, not weeks.
- `main`'s history is a clean, readable list of changes, which makes changelogs and `git bisect` easy.
- Requires discipline: small PRs, fast CI, and feature flags for incomplete work.
- Requires trust in automation: the CI gate is the only way to `main`, so it must be reliable and fast.
