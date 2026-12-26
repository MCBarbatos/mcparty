---
name: 0004 Item Switches
description: The inventory and the ender chest of a party are off until an operator switches each on.
tags:
  - agents/decision
date: 2026-12-26
status: accepted
---

# 0004 Item Switches

## Context

In 0.1.0 every party had an inventory and an ender chest as soon as MCMultiverse or MCRealm ran. The owner wants a server to choose each of them, saved in the database.

## Decision

- `party.inventory` and `party.enderchest` are two settings, both `false` by default.
- `/party inventory set <true|false>` and `/party enderchest set <true|false>` change them through `PluginSettings.change` of MCLibs. Their nodes end in `.set` and belong to operators.
- Opening is refused when the switch is off. Giving the items of a disbanded party to the leader ignores the switch.

## Consequences

- MCLibs 0.12.0 is needed.
- Another server that shares the settings sees a change after its restart.
- A menu that is open when the switch goes off stays open until it is closed, and its items are saved.
