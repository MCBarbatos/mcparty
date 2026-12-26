---
name: Item Switches
description: Parties have an inventory and an ender chest only when the server switches them on.
tags:
  - agents/history
date: 2026-12-26
---

# Item Switches

- The owner asked for separate switches, off by default and saved in the database: [[0004-item-switches]].
- Added `PartyStorage`, `isStorageEnabled` and `setStorageEnabled` of `MCPartyProvider`, the two `set` commands and their nodes.
- Added the node `mcbarbatos.mcparty.files` for the file tools of MCAgents.
- Raised MCLibs to 0.12.0 and build-logic to 0.6.0.
- The settings page explains `/mclibs settings` instead of a `config.yml` written by hand.

## Verification

- The tests of all modules pass: 18 run, 0 failed.
