---
name: 0002 Items Through Account Inventories
description: MCParty stores no items; MCMultiverse or MCRealm keeps them behind an MCLibs service.
tags:
  - agents/decision
date: 2026-12-26
status: accepted
---

# 0002 Items Through Account Inventories

## Context

A party needs an inventory and an ender chest, both optional, with the same protection against lost and doubled items that MCMultiverse and MCRealm have.

## Decision

MCParty uses the MCLibs service `AccountInventories` with the account type `party`. Both plugins are `softdepend`. When a party ends, the heir is kept in the storage until the service says that every item is given.

## Consequences

- Without either plugin only the two item commands are missing.
- Items of another realm wait until the leader is there: [[party-model#^return-until-true]].
