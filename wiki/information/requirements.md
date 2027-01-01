# Requirements

## To run

- **Java 25** or newer.
- A **SpigotMC**, **PaperMC** or **Folia** server for Minecraft 26.3 or 26.4.
- [**MCLibs**](https://github.com/MCEngine/mclibs) 0.15.0 or newer. MCParty does not load without it. It also brings the database drivers.

Optional:

- [**MCMultiverse**](https://github.com/MCMultiverse/mcmultiverse) or [**MCRealm**](https://github.com/MCRealm/mcrealm), 0.12.0 or
  newer, for the inventory and the ender chest of a party.
- [**MCAgents**](https://github.com/MCPaimon/mcagents) 9.0.0 and [**MCAgentsChat**](https://github.com/MCPaimon/mcagents-chat) 0.14.0
  or newer, for `ask`, `chat` and the AI tools.
- MySQL, MariaDB, PostgreSQL, MongoDB or the MCEngine central server 1.2.0 or newer, to share parties between servers.

## To build

- The Gradle wrapper in the repository. It downloads Java 25 when needed.
- A GitHub account and token, see [Environment variables](../environments/env.md).
