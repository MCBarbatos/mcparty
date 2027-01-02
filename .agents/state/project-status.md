---
name: Project Status
description: Current state of the mcparty repository, as last verified.
tags:
  - agents/state
updated: 2027-01-02
---

# Project Status

> [!abstract] Snapshot
> mcparty builds MCParty `0.6.0`: parties with a leader, a shared inventory and a shared ender chest, for SpigotMC, PaperMC and Folia.

## Implemented Capabilities

- Parties, invites, members, leader transfer and disbanding: complete, see [[party-model]]
- Items through MCMultiverse or MCRealm, given back to the leader: complete, see [[0002-items-through-account-inventories]]
- Separate switches for the inventory and the ender chest, off at first: complete, see [[0004-item-switches]]
- SQLite, MySQL, MariaDB, PostgreSQL, MongoDB and central storage: complete
- 11 AI tools, `ask` and `chat`, settings in the database of MCLibs: complete, see [[0003-settings-from-mclibs]]
- Published skills for developers under `skills/`: complete
- `/mcparty log`, and every change in the event and audit log of MCLibs: complete, see [[2026-12-28-event-and-audit-log]]

## Build and Test Health

| Check | Command | Last Result | Verified |
| --- | --- | --- | --- |
| Build and tests | `./gradlew build` | passed | 2026-12-28 |
| Storage contract on SQLite, MySQL, MariaDB, PostgreSQL, MongoDB and the central server | `./gradlew :common:test` with the `MCPARTY_TEST_` variables | passed | 2026-12-26 |

## Versions and Environment

- `project-version=0.6.0` in `gradle.properties`.
- MCLibs `0.20.0`, server API `26.4-R0.1-SNAPSHOT`, Java 25.

## Last Change

- [[2027-01-02-party-lookup|Player Lookup]]
- [[2027-01-02-party-moderation|Party Moderation]]
