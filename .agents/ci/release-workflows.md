---
name: Release Workflows
description: What triggers Publish and Release and what they produce.
tags:
  - agents/domain
related:
  - "[[gradle-build]]"
source-paths:
  - .github/workflows/publish.yml
  - .github/workflows/release.yml
updated: 2026-12-26
---

# Release Workflows

Both call reusable workflows of `MCEngine/actions` at `@master`.

- **Publish** (`.github/workflows/publish.yml`) runs when a pull request from `release/{version}` is merged into `master`, or by hand. It checks the version, builds, tests, publishes the libraries and tags `v{version}`. An ordinary merge publishes nothing.
- **Release** (`.github/workflows/release.yml`) runs after Publish, or by hand with a tag. It attaches the jar to the GitHub release and uses `wiki/logs/{Major}/{Minor}/{Patch}/CHANGELOG.md` as its notes.
