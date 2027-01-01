---
name: Repository Map
description: Modules, packages, entry points, tests and generated paths of mcparty.
tags:
  - agents/overview
related:
  - "[[module-boundaries]]"
source-paths:
  - api/
  - common/
  - bukkit/
updated: 2026-12-26
---

# Repository Map

| Path | Content |
| --- | --- |
| `api/` | `Party`, `PartyMember`, `PartyOutcome`, and the ports `PartyStore` and `PartyServer`. |
| `common/` | `MCPartyProvider` (the API file), `PartyService` (rules), `PartyInvites` (open invites in memory), `PartyItems` (items through `AccountInventories`), `PartyText` (answers for players and the AI), `PartyException`. |
| `common/.../storage/` | `PartyStores` (opens one), `JdbcPartyStore` (SQLite, MySQL, MariaDB, PostgreSQL), `MongoPartyStore`, `CentralPartyStore` (`/api/mcparty`), `PartyStoreException`. |
| `common/.../agent/` | `PartyTools`, the 11 AI tools. |
| `bukkit/` | `MCPartyPlugin`, `MCPartyLifecycle` (wiring), `PartyStoreFactory` (settings to storage), `BukkitPartyServer`, `command/PartyCommand`. Holds `plugin.yml` and `DefaultSettings`. |
| `skills/` | Skills for developers of other plugins, public contract only. |
| `wiki/`, `README.md` | Human documentation and changelogs. |

## Entry Points

- `MCPartyLifecycle.start()` loads the settings, opens the storage, registers the provider, the command, the AI tools and the join listener, and starts the check that runs every 30 seconds.
- `PartyCommand` maps each subcommand to one provider function in its list `subs`.

## Tests

- `PartyStoreContractTest`: the same promises for every storage. SQLite always runs, the others when their variable is set: `wiki/environments/env.md`.
- `MCPartyProviderTest`: the rules, the items after a party ends, the item switches, and the tool for the leader.
- `PluginDescriptorTest`: `plugin.yml` against the commands and tools in the code.

`build/`, `.gradle/` and `.agents/plans/` are generated or local and never committed.
