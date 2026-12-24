<!--
PR title must be a Conventional Commit, because we squash-merge and the title becomes the commit on main:
  feat(inventory): reserve stock atomically with a Redis Lua script
  fix(order): reject duplicate idempotency keys
  ci: add path filters to the build
-->

## What

<!-- What does this change do? One or two sentences. -->

## Why

<!-- The problem or goal. Link the issue or ADR if there is one. -->

## How to verify

<!-- Commands, requests or screenshots a reviewer can use to check it. -->

## Checklist

- [ ] Small enough to review in one sitting (trunk-based: merge within a day)
- [ ] Tests added or updated
- [ ] Unfinished work is behind a feature flag (nothing half-done is visible to users)
- [ ] An ADR is added in `docs/adr/` if this changes an architectural decision
- [ ] No secrets, credentials or personal data in code, config or logs
