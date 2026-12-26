---
name: mcparty-read-party
description: Lets another plugin find the party of a player, a party by its unique name, its leader and its members in MCParty. Use it when your plugin treats party members alike, for example no friendly fire, shared rewards or a party list.
metadata:
  tags: agents/skill plugin/mcparty
  updated: "2026-12-26"
---

# Read a Party

MCParty keeps groups of players with a leader. This skill reads them.

## When to Use

- Your plugin needs to know whether two players are in the same party.
- Your plugin shows a party or looks one up by name.

Not for changing a party.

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
    compileOnly 'io.github.mcbarbatos:mcparty-api:0.2.0'
    compileOnly 'io.github.mcbarbatos:mcparty-common:0.2.0'
}
```

- Never shade these libraries into your jar. The server already runs them.

## Steps

1. Add this class `PartyReader`. With `softdepend`, touch it only when `Bukkit.getPluginManager().isPluginEnabled("MCParty")` is true.

```java
package com.example.yourplugin;

import io.github.mcbarbatos.mcparty.api.Party;
import io.github.mcbarbatos.mcparty.common.MCPartyProvider;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

import org.bukkit.Bukkit;

/** Reads parties. */
public final class PartyReader {

    /** @return the party of a player, who may be offline */
    public CompletableFuture<Optional<Party>> partyOf(UUID player) {
        return provider().partyOf(player);
    }

    /** @return whether both players are in one party */
    public CompletableFuture<Boolean> together(UUID one, UUID other) {
        return partyOf(one).thenApply(party -> party.flatMap(found -> found.member(other)).isPresent());
    }

    /** @return up to 20 parties with this text in their name */
    public CompletableFuture<List<Party>> search(String text) {
        return provider().searchParties(text, 20);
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

| Function | Answer |
| --- | --- |
| `CompletableFuture<Optional<Party>> partyOf(UUID player)` | The party of a player, empty without one |
| `CompletableFuture<Optional<Party>> partyByName(String name)` | The party with this name. Upper case and spaces are changed to fit |
| `CompletableFuture<List<Party>> searchParties(String text, int limit)` | Parties with the text in their name, by name. `limit` is 1 to 100, an empty text finds all |

3. `io.github.mcbarbatos.mcparty.api.Party` is `Party(UUID id, String name, UUID leader, List<PartyMember> members)`. The leader is a
   member too. `Optional<PartyMember> member(UUID player)` and `member(String playerName)` find one. `PartyMember` is
   `PartyMember(UUID player, String name)`, with the name they last joined with.
4. Store the `id` when you must remember a party. The name can change, and another party can get it later.
5. A `Party` is a copy from the moment it was read. Each call reads the database, so do not call it for every hit in a fight: keep the
   answer for some seconds.

Every function returns at once. The `CompletableFuture` completes on another thread, so go back to the thread of the player before you
touch the world or an inventory. When a rule refuses the change, the future fails with
`io.github.mcbarbatos.mcparty.common.PartyException`, wrapped in a `CompletionException` in a later stage. Its message is a sentence for
the player.

## Verification

- Create a party with `/party create test` and invite a second account. `together` is true for both players.
- Leave the party. It is false.
