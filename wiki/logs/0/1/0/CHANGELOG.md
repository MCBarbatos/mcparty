# Changelog: 0.1.0

**Released:** 2026-12-26

The first version of MCParty.

## Added

- Parties with a leader: `/party create`, `invite`, `accept`, `leave`, `kick`, `info` and `list`.
- `/party transfer {member}` hands the lead to a member of the party.
- Unique party names of `a-z`, `0-9` and `-`. `/party name` changes the name. A disbanded party frees its name at once.
- `/party inventory` and `/party enderchest`, shared by all members, when MCMultiverse 0.12.0 or MCRealm 0.12.0 is installed.
- `/party disband` gives every item to the leader: inventory, then ender chest, then on the ground. Items that cannot be given at once
  wait for the leader.
- `/party ask` and `/party chat`, and 11 AI tools, with MCAgents and MCAgentsChat.
- Storage in SQLite, MySQL, MariaDB, PostgreSQL, MongoDB or on the MCEngine central server. MCLibs keeps the settings, so there is no
  `config.yml`.

## Upgrading

Install MCLibs 0.9.0 or newer first. A central server must be 1.2.0 or newer.
