---
name: Agent Entry File
description: Entry point and index for AI agents working in the mcparty repository.
tags:
  - agents/entry
updated: 2026-12-26
---

# Agent Entry File

> [!info] Audience
> This file and everything under `.agents/` are written for AI agents working in this repository. Human-facing documentation lives in `README.md` and `wiki/`.

`mcparty` builds MCParty, a plugin for SpigotMC, PaperMC and Folia shipped as one universal jar. Players form parties with a leader, a shared inventory and a shared ender chest.

## Tech Stack

- Java 25 toolchain, Gradle multi-project with the committed wrapper, `io.github.mcengine.build-logic` 0.6.0 (`build.gradle`)
- MCLibs 0.15.0 (`mclibs-*`, `compileOnly`, from GitHub Packages)
- Storage: SQLite (default), MySQL, MariaDB, PostgreSQL, MongoDB and the central server
- Version 0.4.0 in `project-version` of `gradle.properties`, group `io.github.mcbarbatos`

## Repository Map

| Path | Purpose |
|------|---------|
| `api/` | Pure Java types and ports. Published. |
| `common/` | `MCPartyProvider` (the one API file), rules, items, storages, AI tools. Published. |
| `bukkit/` | The plugin on every server: lifecycle, command. Published. Holds `plugin.yml` and `DefaultSettings`, and builds the server jar. |
| `skills/` | Skills for developers of other plugins, published on the website. |
| `wiki/` | Human documentation and changelogs. |
| `.github/workflows/` | `publish.yml` and `release.yml`. |

## Key Boundaries

- `MCPartyProvider` is the whole API and only delegates. The command, the AI tools and other plugins call it: [Module Boundaries](.agents/architecture/module-boundaries.md).
- `MCPartyPlugin` holds only what the server calls and hands it to `MCPartyLifecycle`.
- Everything is keyed by the party id, never by its name: [Party Model](.agents/party/party-model.md).
- The lead goes only to a member, and no item is lost when a party ends: [Party Model](.agents/party/party-model.md).
- `api` and `common` never import a server type, and nothing that waits runs on a game thread.
- Never change `project-version` without the owner's approval.
- Every change is written to the log of MCLibs: `PartyLogEntries` says what a call of `PartyStore` changed. Give a new storage function that changes something a case there, with a test, and never log a secret, chat text, a place or an item.

## External Integrations

- MCLibs, hard dependency. MCMultiverse or MCRealm (optional) keeps the items, MCAgents and MCAgentsChat (optional) run the AI, all through MCLibs contracts: [Module Boundaries](.agents/architecture/module-boundaries.md).
- The central server (`MCEngine/server-axum`, 1.2.0 or newer), under `/api/mcparty`.
- `MCEngine/actions` workflows: [Release Workflows](.agents/ci/release-workflows.md).

## Documentation

- [Repository Map](.agents/architecture/repository-map.md): classes, entry points, tests
- [Module Boundaries](.agents/architecture/module-boundaries.md): what each module may use
- [Party Model](.agents/party/party-model.md): the rules of a party and its items
- [Gradle Build](.agents/gradle/gradle-build.md): commands, credentials, publishing
- [Release Workflows](.agents/ci/release-workflows.md): Publish and Release

## Skills

For changing this repository:

- [Build and Test](.agents/skills/build-and-test/SKILL.md): before every commit that changes code
- [Add a Provider Function](.agents/skills/add-provider-function/SKILL.md): new function of the API
- [Add a Subcommand and an AI Tool](.agents/skills/add-subcommand/SKILL.md): new party action
- [Add a Storage](.agents/skills/add-storage/SKILL.md): new `database.type`
- [Release a Version](.agents/skills/release-a-version/SKILL.md): ship an approved version
- [Maintain Agent Docs](.agents/skills/maintain-agent-docs/SKILL.md): keep these docs current

For using the plugin from another one (published, public contract only):

- [Read a Party](skills/mcparty-read-party/SKILL.md)
- [Create a Party](skills/mcparty-create-party/SKILL.md)
- [Manage Party Members](skills/mcparty-manage-members/SKILL.md)
- [Transfer the Party Leader](skills/mcparty-transfer-leader/SKILL.md)
- [Open the Party Items](skills/mcparty-open-items/SKILL.md)
- [Disband a Party](skills/mcparty-disband-party/SKILL.md)

## State and History

- [Project Status](.agents/state/project-status.md): current state of the repository
- [Open Work](.agents/state/open-work.md): in-progress and planned work
- [Known Issues](.agents/state/known-issues.md): known bugs and limitations
- [History Index](.agents/history/history-index.md): chronological record of changes
- [Decisions Index](.agents/decisions/decisions-index.md): significant technical decisions

## Working Rules

- Before starting a task, read Project Status and Open Work.
- After changing the repository, update the affected `.agents/` files and add a history entry, as described in [Maintain Agent Docs](.agents/skills/maintain-agent-docs/SKILL.md).
