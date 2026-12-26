---
name: Gradle Build
description: Build files, commands, credentials and what is published.
tags:
  - agents/domain
related:
  - "[[release-workflows]]"
source-paths:
  - build.gradle
  - settings.gradle
  - gradle.properties
updated: 2026-12-26
---

# Gradle Build

- `build.gradle` applies `io.github.mcengine.build-logic` 0.5.1 and sets `pluginName` and the package repository of MCLibs. The convention plugin supplies group, version, toolchain (Java 25), server API, JUnit, publishing and the shaded jar.
- `./gradlew build` builds and tests. The jar is `build/libs/MCParty-{version}.jar`.
- `GITHUB_ACTOR` and `GITHUB_TOKEN` (`read:packages`) are needed, because the MCLibs libraries come from GitHub Packages.
- `api`, `common` and `bukkit` are published to the GitHub Packages of `MCBarbatos/mcparty`.
- The configuration cache is on: no `project` inside a task action.
- `project-version` in `gradle.properties` is the only version carrier. The `compileOnly` lines in `skills/` name the released version.
