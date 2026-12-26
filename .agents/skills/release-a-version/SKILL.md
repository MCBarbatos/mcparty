---
name: release-a-version
description: Ship an approved version of MCParty through a release/{version} branch with its changelog.
metadata:
  tags: agents/skill area/release
  updated: "2026-12-26"
---

# Release a Version

Change `project-version` only with the approval of the owner.

1. Branch `release/{version}` from `master`.
2. Set `project-version={version}` in `gradle.properties`, and the version in the `compileOnly` lines of `skills/*/SKILL.md`, in `AGENTS.md` and in `.agents/state/project-status.md`.
3. Add `wiki/logs/{Major}/{Minor}/{Patch}/CHANGELOG.md` with the sections Added, Changed, Fixed (those that apply) and Upgrading.
4. Run `./gradlew build`. It needs `GITHUB_ACTOR` and `GITHUB_TOKEN` (`read:packages`), because the MCLibs libraries come from GitHub Packages.
5. Open the pull request `Release {version}` into `master` and squash-merge it as `release: {version} (#n)`. Publish tags `v{version}` and publishes the libraries, then Release attaches the jar.

## Verification

- The tag `v{version}` exists, and its GitHub release has `MCParty-{version}.jar`.

## Troubleshooting

> [!failure] Publish did not tag
> The branch must be `release/{version}` with the same version as `project-version`, and the tag must not exist yet. Start Publish by hand on `master` to try again.
