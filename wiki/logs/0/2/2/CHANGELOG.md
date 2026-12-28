# Changelog: 0.2.2

**Released:** 2026-12-28

Players are told only about the commands they may use.

## Fixed

- The server no longer prints the operator commands of MCParty to every player: the usage line of `/mcparty` only points to `/mcparty help`, which lists what the reader may use.
- The server hides `/mcparty` from a player who has none of its permissions.
- Tab completion names no player for `invite`, `kick` or `transfer` when you may not use it, and `help` shows `version check` to someone who may use it.

## Upgrading

Stop the server, replace the jar and start it. Permissions you set stay as they are. Update MCLibs to 0.13.1 too, which answers `help` for commands that have no help of their own.
