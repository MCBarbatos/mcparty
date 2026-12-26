# Overview

A party is a group of players for a while. One of them leads it.

## Members

- A player is in one party at a time.
- Only the leader invites, removes members, renames the party, hands over the lead and ends the party.
- An invite is open for 60 seconds, and only on the server where both players are. It ends when the inviter no longer leads.
- A party has room for 8 players, the leader included. Both numbers are [settings](configuration.md).
- The lead goes only to a member. The member may be offline. The old leader stays a member.
- The leader cannot leave. Hand over the lead first, or end the party.
- Members stay in the party when they log out.

## Names

A name uses only `a-z`, `0-9` and `-`, up to 32 characters. Upper case and spaces are changed to fit, so `My Team` becomes `my-team`.
Every name is unique. People search by name; MCParty itself stores everything under an id that never changes, so a new name moves
nothing.

## Items

A party has no inventory and no ender chest until an operator switches them on, each by itself, with `/party inventory set true` and
`/party enderchest set true`. See [Commands and Permissions](commands.md).

MCMultiverse or MCRealm keeps the inventory and the ender chest of each party, under the account type `party` and the id of the party.
Every member can open them. Members on one server can look at the same page together. A page that is open on another server opens when
it is closed there. With MCRealm a party has its own items in each realm.

A member who leaves or is removed can no longer open them. When they look at them at that moment, the menu closes, also when they were
removed on another server (after up to 30 seconds).

## The end of a party

`/party disband` deletes the party, so a new party can take its name. The leader gets the items:

1. into their inventory,
2. into their ender chest when the inventory is full,
3. on the ground where they stand when both are full.

Items that cannot be given at once wait: when the leader is offline, or when the items are in another realm. MCParty tries again every
30 seconds and when the leader joins.
