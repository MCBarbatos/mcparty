---
name: mcparty-create-party
description: Lets another plugin create a party for a player in MCParty or give it another unique name. Use it for a matchmaking queue, a dungeon entry or a menu that makes parties.
metadata:
  tags: agents/skill plugin/mcparty
  updated: "2026-12-26"
---

# Create a Party

MCParty keeps groups of players with a leader. This skill creates and renames them.

## When to Use

- Your plugin makes a party for a player, such as for a dungeon.
- Your plugin offers a menu to name a party.

Not for inviting players.

## Prerequisites

- Java 25, and a plugin for SpigotMC, PaperMC or Folia.
- MCLibs and MCParty on the server.
- `plugin.yml` of your plugin. Use `depend` instead when your plugin is useless without MCParty.

```yaml
softdepend: [MCParty]
```

- `build.gradle` of your plugin. `GITHUB_ACTOR` and `GITHUB_TOKEN` hold a GitHub account and a token with `read:packages`.

```groovy
repositories {
    maven {
        url = 'https://maven.pkg.github.com/MCBarbatos/mcparty'
        credentials {
            username = System.getenv('GITHUB_ACTOR')
            password = System.getenv('GITHUB_TOKEN')
        }
    }
}

dependencies {
    compileOnly 'io.github.mcbarbatos:mcparty-api:0.1.0'
    compileOnly 'io.github.mcbarbatos:mcparty-common:0.1.0'
}
```

- Never shade these libraries into your jar. The server already runs them.

## Steps

1. Add this class `PartyMaker`. With `softdepend`, touch it only when `Bukkit.getPluginManager().isPluginEnabled("MCParty")` is true.

```java
package com.example.yourplugin;

import io.github.mcbarbatos.mcparty.common.MCPartyProvider;
import io.github.mcbarbatos.mcparty.common.PartyException;

import java.util.concurrent.CompletionException;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

/** Creates and names parties. */
public final class PartyMaker {

    /** Creates a party that the player leads. */
    public void create(Player leader, String name) {
        provider().createParty(leader.getUniqueId(), name).whenComplete((party, error) -> {
            if (error == null) {
                leader.sendMessage("You lead " + party.name() + ".");
            } else {
                refused(leader, error);
            }
        });
    }

    /** Gives the party of a leader another name. */
    public void rename(Player leader, String name) {
        provider().renameParty(leader.getUniqueId(), name).whenComplete((party, error) -> {
            if (error == null) {
                leader.sendMessage("Your party is " + party.name() + " now.");
            } else {
                refused(leader, error);
            }
        });
    }

    private static void refused(Player player, Throwable error) {
        Throwable cause = error instanceof CompletionException && error.getCause() != null ? error.getCause() : error;
        player.sendMessage(cause instanceof PartyException ? cause.getMessage() : "That did not work.");
    }

    private static MCPartyProvider provider() {
        MCPartyProvider provider = Bukkit.getServicesManager().load(MCPartyProvider.class);
        if (provider == null) {
            throw new IllegalStateException("MCParty is not running");
        }
        return provider;
    }
}
```

2. The functions:

| Function | Refused when |
| --- | --- |
| `CompletableFuture<Party> createParty(UUID leader, String name)` | The player is offline or in a party, or the name is taken or does not fit |
| `CompletableFuture<Party> renameParty(UUID leader, String name)` | The player leads no party, or the name is taken or does not fit |

3. A name is `a-z`, `0-9` and `-`, up to 32 characters, and unique. Upper case and spaces are changed to fit: `My Team` becomes
   `my-team`. Show `party.name()` of the answer, not the text you sent.
4. A name that does not fit fails with an `IllegalArgumentException`, whose message is a sentence too.

Every function returns at once. The `CompletableFuture` completes on another thread, so go back to the thread of the player before you
touch the world or an inventory. When a rule refuses the change, the future fails with
`io.github.mcbarbatos.mcparty.common.PartyException`, wrapped in a `CompletionException` in a later stage. Its message is a sentence for
the player.

## Verification

- Call `create` with a player. `/party info` shows the party.
- Call it again. The player reads that they are in a party already.
