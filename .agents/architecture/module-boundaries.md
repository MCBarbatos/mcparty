---
name: Module Boundaries
description: Which module may depend on what, and where shared code comes from.
tags:
  - agents/domain
related:
  - "[[repository-map]]"
  - "[[party-model]]"
source-paths:
  - settings.gradle
  - build.gradle
  - common/build.gradle
updated: 2026-12-26
---

# Module Boundaries

Dependencies point one way: `bukkit` to `common` to `api`.

- `api` and `common` hold no server type. What they need of a server is `PartyServer`, which `BukkitPartyServer` implements.
- `MCPartyProvider` only delegates: one call per function, no rule and no state. Rules are in `PartyService`.
- `MCPartyPlugin` only hands start and stop to `MCPartyLifecycle`.
- A rule about members or names is checked twice on purpose: `PartyService` words the refusal, and the storage decides atomically. The storage wins and answers with a `PartyOutcome`.
- MCLibs (`compileOnly`, `depend`) supplies the scheduler, messages, settings, `ask` and `chat`, tool registration, `AccountNames`, `AccountInventories`, HTTP signing and the database drivers. Nothing of it is copied or shaded.
- MCMultiverse and MCRealm are reached only through `AccountInventories` in the services manager, MCAgents and MCAgentsChat only through MCLibs. None of them appears in a `build.gradle`.
