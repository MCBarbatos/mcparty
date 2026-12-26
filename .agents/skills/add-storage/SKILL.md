---
name: add-storage
description: Add a new database.type to MCParty. Use when parties must be kept in a database it does not support yet.
metadata:
  tags: agents/skill area/storage
  updated: "2026-12-26"
---

# Add a Storage

1. Implement `PartyStore` (in `api`) in `common/src/main/java/io/github/mcbarbatos/mcparty/common/storage/`. For a SQL database extend `JdbcPartyStore` instead. Every change is atomic: check the leader, the free place and the unique keys in the same transaction or statement, and answer with a `PartyOutcome`.
2. Open it through a new function of `PartyStores`.
3. Add the type to `PartyStoreFactory` in `bukkit` and its block to `bukkit/src/main/resources/settings.yml`.
4. Add it to `everyStorage()` in `PartyStoreContractTest`, behind an environment variable when it needs a server.
5. The driver goes into the `plugin.yml` of the MCLibs plugin, which must be released first, never into this one.
6. Update `wiki/information/configuration.md`, `wiki/information/requirements.md` and `wiki/environments/env.md`.

## Verification

- `./gradlew build` passes, and the contract test passes against a real server. It needs `GITHUB_ACTOR` and `GITHUB_TOKEN` (`read:packages`), because the MCLibs libraries come from GitHub Packages.
- SQLite is still the default.
