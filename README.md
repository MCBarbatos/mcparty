# MCParty

Parties for Minecraft servers. A party has a leader, members, an inventory and an ender chest that all members share. One jar runs on
SpigotMC, PaperMC and Folia.

- **Parties with a leader.** Create a party, invite players, remove members, and hand the lead to another member.
- **Unique names.** A party name uses only `a-z`, `0-9` and `-`. Two parties never have the same name, and the name of a disbanded
  party is free at once.
- **Shared items.** With [MCMultiverse](https://github.com/MCMultiverse/mcmultiverse) or [MCRealm](https://github.com/MCRealm/mcrealm)
  installed, a party can have its own inventory and ender chest. Both are off at first: `/party inventory set true` and
  `/party enderchest set true` switch them on.
- **No item is lost.** When a party ends, its items go to the leader: into the inventory, then into the ender chest, and the rest
  drops where the leader stands.
- **Talk to it.** `/mcparty ask make Steve the leader` works with MCAgents and MCAgentsChat.
- **Made for networks.** SQLite needs no setup. MySQL, MariaDB, PostgreSQL, MongoDB and the MCEngine central server share the
  parties between servers.

## Requirements

- Java 25 and a SpigotMC, PaperMC or Folia server for Minecraft 26.3 or 26.4.
- [MCLibs](https://github.com/MCEngine/mclibs) 0.15.0 or newer.
- Optional: MCMultiverse 0.12.0 or MCRealm 0.12.0 for party items, MCAgents 9.0.0 and MCAgentsChat 0.14.0 for the AI.

## Start

1. Put the MCParty and MCLibs jars into `plugins/` and start the server.
2. Type `/party create my-team`, then `/party invite Steve`.
3. Steve types `/party accept`.

## Documentation

| Page | Content |
| --- | --- |
| [Overview](wiki/information/overview.md) | What a party is and what happens to its items. |
| [Commands](wiki/information/commands.md) | Every command and permission. |
| [Configuration](wiki/information/configuration.md) | Every setting and the databases. |
| [AI tools](wiki/information/ai-tools.md) | What the AI can do for a player. |
| [API](wiki/information/api.md) | For developers of other plugins. |
| [Architecture](wiki/information/architecture.md) | How MCParty is built. |
| [Requirements](wiki/information/requirements.md) | What it needs to run and to build. |
| [Setup](wiki/environments/setup.md) | Build it and install it. |
| [Environment variables](wiki/environments/env.md) | What a build reads. |
| [Changelogs](wiki/logs) | What changed in each version. |

Developers of other plugins find one skill for each job in [`skills/`](skills).

## License

MIT, see [`LICENSE`](LICENSE).
