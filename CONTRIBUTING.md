# Contributing

`main` is protected by the `protect-main` ruleset ([.github/rulesets/main.json](.github/rulesets/main.json)).
Nobody, including admins, can push to it directly.

1. Branch from `main`: `git switch -c feat/inventory-lua-reservation`
2. Commit with Conventional Commits: `feat(inventory): reserve stock with a Lua script`
   (`npm install` once enables the local commit-msg hook)
3. Push and open a pull request. Its title must also be a Conventional Commit.
4. Merge when the required checks pass:
   - `ci-gate`: every CI job that ran is green (jobs skipped by path filters are fine)
   - `pr-title`: the title is a valid Conventional Commit
   The branch must be up to date with `main`.
5. The PR is squash-merged and the branch is deleted automatically.

Keep branches short-lived (hours, not weeks). Hide unfinished work behind a feature flag.

To change the ruleset, edit `.github/rulesets/main.json` in a PR, then apply it:
`gh api -X PUT repos/xvenkyx/flash-sale/rulesets/<id> --input .github/rulesets/main.json`
