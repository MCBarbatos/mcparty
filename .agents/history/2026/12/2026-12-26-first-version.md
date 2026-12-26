---
name: First Version
description: MCParty 0.1.0 with parties, shared items, AI tools and every storage.
tags:
  - agents/history
date: 2026-12-26
---

# First Version

- Built the modules `api`, `common` and `bukkit`: parties, invites, items, storages, AI tools and the command.
- The owner decided that names are unique and only for searching, that items are stored by account type and id, that the leader of a disbanded party gets the items, and that the lead goes only to a member: [[0001-unique-names-only-for-search]], [[0002-items-through-account-inventories]].

## Verification

- `./gradlew build` passes. The storage contract passed on every storage.
- The jar links against folia-api 26.3.
