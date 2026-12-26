---
name: 0001 Unique Names Only for Search
description: A party is stored by id; its unique name only helps to find it.
tags:
  - agents/decision
date: 2026-12-26
status: accepted
---

# 0001 Unique Names Only for Search

## Context

The owner wants to find parties by name, and a name to be free once a party is gone.

## Decision

Every row and every item belongs to the party id. The name has a unique key, uses only `a-z`, `0-9` and `-`, and goes away with the party.

## Consequences

- A rename changes one row and moves no item.
- Code never keys anything by name.
