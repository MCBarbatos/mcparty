# Changelog: 0.3.0

**Released:** 2026-12-28

MCParty keeps an event log and an audit log.

## Added

- `/mcparty log events` shows what happened, and `/mcparty log audit` who changed what, with filters for the player, the type, the severity, the time and the server. Both need `mcbarbatos.mcparty.log`, which operators have. Whoever has it can also ask the AI, with `/mcparty ask`.
- Entries of MCParty itself:
  - `party.created`: A party was created: its id, name and leader.
  - `party.renamed`: A party got another name.
  - `party.joined`: A player joined.
  - `party.left`: A player left or was removed. The entry says who did it.
  - `party.leader_changed`: The lead went to another member.
  - `party.disbanded`: A party ended.
  - `party.items_returned`: The items of an ended party were given back.
- Every use of a command, every menu, every use of an AI tool, each changed setting, failed and slow database calls, warnings, the start and the stop are recorded too.

The log never holds chat, passwords, tokens, keys, addresses, coordinates or items.

## Upgrading

Stop the server, update MCLibs to 0.14.0 or newer, replace the jar and start the server. Permissions you set stay as they are. With `database.type: central` in MCLibs, the central server needs 1.8.0 or newer.
