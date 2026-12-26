# Architecture

| Module | Content |
| --- | --- |
| `api` | `Party`, `PartyMember`, and what the parties need of a storage (`PartyStore`) and of a server (`PartyServer`). |
| `common` | `MCPartyProvider` (the whole API), the rules of a party, invites, items, storages and AI tools. No server type. |
| `bukkit` | The plugin class, the command, and the link to the server. It builds the jar. |

Dependencies point one way: `bukkit` to `common` to `api`.

## A change

The command, the AI tools and other plugins all call `MCPartyProvider`. `PartyService` checks the rules and calls the storage. Each
change of the storage is atomic and checks the state again, so two servers that change one party at the same moment cannot break it. The
second one is told to try again.

Everything that waits for a database runs on a virtual thread, never on a game thread.

## Tables

| Table | One row for | Unique |
| --- | --- | --- |
| `mcparty_party` | A party: id, name, leader | The id, and the name |
| `mcparty_member` | A member: player, last known name, party | The player, so nobody is in two parties |
| `mcparty_return` | A disbanded party whose items are not all given back, with the player who gets them | The party |

MongoDB has one collection, `mcparty_party`, with one document for each party. The central server keeps them under `/api/mcparty`.

## Items

MCParty stores no items. MCMultiverse and MCRealm register the service `AccountInventories` of MCLibs, which keeps an inventory and an
ender chest for any account type and account id. MCParty uses the type `party` and the id of the party. It gives the service the party
name too, so an administrator finds the items by name. When a party ends, the service moves the items to the leader and deletes the
account.
