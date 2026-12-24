// commitlint - enforces Conventional Commits:  type(scope): subject
//
// Checked in two places:
//   1. locally, by the husky commit-msg hook (fast feedback before you push)
//   2. in CI, on every commit of a PR and on the PR title (cannot be skipped)
//
// Why it matters: from Day 7 release-please reads these messages to decide the next version
// (feat -> minor, fix -> patch, "!" or BREAKING CHANGE -> major) and to write the changelog.
export default {
  extends: ['@commitlint/config-conventional'],
  rules: {
    // Scopes are the deployable/ownable areas of the monorepo
    'scope-enum': [
      2,
      'always',
      [
        'platform', 'common',
        'catalog', 'inventory', 'order', 'payment', 'notification', 'gateway', 'web',
        'infra', 'k8s', 'gitops', 'observability', 'load-test', 'chaos',
        'ci', 'deps', 'docs', 'release',
      ],
    ],
    'subject-case': [2, 'never', ['sentence-case', 'start-case', 'pascal-case', 'upper-case']],
    'header-max-length': [2, 'always', 100],
  },
};
