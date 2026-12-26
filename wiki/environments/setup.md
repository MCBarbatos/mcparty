# Setup

## Install

1. Copy `MCParty-{version}.jar` and the MCLibs jar into `plugins/`. Add MCMultiverse or MCRealm when parties should have items, and
   switch the items on with `/party inventory set true` and `/party enderchest set true`.
2. Start the server. MCParty runs at once and keeps the parties in `plugins/MCParty/mcparty.db`.
3. Change a setting only when you need to, see [Configuration](../information/configuration.md).

## Build

Set the [environment variables](env.md), then:

```bash
./gradlew build
```

The jar is `build/libs/MCParty-{version}.jar`. It runs on SpigotMC, PaperMC and Folia.

| Command | What it does |
| --- | --- |
| `./gradlew test` | Runs only the tests. |
| `./gradlew :bukkit:shadowJar` | Builds only the jar. |
| `./gradlew publish` | Publishes the libraries. The Publish workflow does this for a release. |

`.devcontainer/` has a container with Java 25 for editors that support it.
