---
name: Party Model
description: The rules of a party, its name, its items and its end, which any change must keep.
tags:
  - agents/domain
related:
  - "[[module-boundaries]]"
source-paths:
  - common/src/main/java/io/github/mcbarbatos/mcparty/common/PartyService.java
  - common/src/main/java/io/github/mcbarbatos/mcparty/common/PartyItems.java
  - common/src/main/java/io/github/mcbarbatos/mcparty/common/storage/
updated: 2026-12-26
---

# Party Model

- A party is keyed by its id. The name is unique, only for finding it, and may change. Never store or look up items by name.
- Names go through `AccountNames.of("party", text)` when written and `AccountNames.searchable` when searched. Allowed are `a-z`, `0-9` and `-`.
- A player is in one party at a time. The unique player key of the storage enforces it.
- Only the leader changes a party, and the lead goes only to a member of the party. The command, the AI tool and other plugins share this check in `PartyService.transfer` and `PartyStore.transfer`. The one exception is the operator functions `renameAnyParty` and `disbandAnyParty`, behind their own nodes; the leader still gets the items.
- An invite counts while its inviter still leads that party. Invites live in the memory of one server, see [[known-issues]].

## Items

- `party.inventory` and `party.enderchest` switch the two on, each by itself, and both are `false` at first: [[0004-item-switches]]. `PartyItems.open` is the one place that refuses. `giveBack` never looks at them, so stored items always reach the heir.
- The account is `Account("party", party id)`. `PartyItems` gives it the party name when a party is created or renamed.
- A disbanded party leaves its row at once, so its name is free, and a row in `mcparty_return` with the heir. `PartyItems.giveBack` calls `AccountInventories.deleteAccount(account, heir)`, which gives inventory, then ender chest, then drops the rest.
- The row in `mcparty_return` goes only after `true`. `false` or a failure means waiting: the heir is offline, a page is open, or items are in another realm. The check every 30 seconds and a join try again. ^return-until-true
- A player who is no member any more loses the open menu: at once on this server, through the check for changes of another server.
