## GitHub ruleset protects main and develop

- id: github-ruleset-protects-main-and-develop-20261213-201910
- type: architecture_decision
- status: active
- platform: android
- area: git
- date: 2026-12-13
- verified: 2026-12-13

### Decision
A GitHub ruleset, `main and develop` (Settings → Rules), protects `main` and `develop`. A change only gets in through a PR, with 0 required approvals (GitHub does not let the author approve their own PR, and there is one maintainer). Every review conversation must be resolved before the merge. The only merge method allowed is a merge commit. The `Checks, tests and build` check from `ci.yml` must pass. Force pushes and deletions are blocked. The bypass list is empty. Tags and the `feature/*`, `release/*` and `hotfix/*` branches are not covered.

GitHub turns on "Require an additional approval for unattributed Copilot pull requests" by default. It has no effect at 0 required approvals. If approvals are ever raised, a PR that Copilot opens on its own needs one more. Source: [Available rules for rulesets](https://docs.github.com/en/repositories/configuring-branches-and-merges-in-your-repository/managing-rulesets/available-rules-for-rulesets) in GitHub Docs.

### Reason
`gitflow_guard.py` only sees the commands Claude runs on this machine. A push from another terminal, another computer or the GitHub web UI skipped it. With CI in place (PR #5), the ruleset also stops a PR from merging with a red run, which before was only visible with `gh pr checks`. Linear history stays off because git flow merges with merge commits. Signed commits stay off because the commits are not signed, and the rule would block every merge. "Require branches to be up to date before merging" stays off: with one maintainer, PRs merge one at a time. The cost is that two PRs that are green against an older `develop` can still break it when both merge, and the CI run on the push to `develop` catches that only afterwards. When `develop` has moved since a PR's last run, merge `develop` into the PR before merging it. Turn the rule on if PRs start merging in parallel. This replaces the earlier choice of relying on the hook alone.

### Files
- CLAUDE.md
- .claude/hooks/gitflow_guard.py
- .github/workflows/ci.yml
