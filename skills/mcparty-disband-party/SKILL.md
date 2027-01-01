---
name: mcparty-disband-party
description: Lets another plugin end a party in MCParty and give its items to the leader. Use it when a dungeon or match is over and its party was made for it.
metadata:
  tags: agents/skill plugin/mcparty
  updated: "2026-12-26"
---

# Disband a Party

MCParty keeps groups of players with a leader. This skill ends one.

## When to Use

- Your plugin made a party for a game, and the game is over.

Not for removing one member.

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
    compileOnly 'io.github.mcbarbatos:mcparty-api:0.4.0'
    compileOnly 'io.github.mcbarbatos:mcparty-common:0.4.0'
}
```

- Never shade these libraries into your jar. The server already runs them.

## Steps

1. Add this class `PartyEnd`. With `softdepend`, touch it only when `Bukkit.getPluginManager().isPluginEnabled("MCParty")` is true.

```java
package com.example.yourplugin;

import io.github.mcbarbatos.mcparty.api.Party;
import io.github.mcbarbatos.mcparty.common.MCPartyProvider;

import java.util.UUID;
import java.util.concurrent.CompletableFuture;

import org.bukkit.Bukkit;

/** Ends parties. */
public final class PartyEnd {

    /** Ends the party a player is in, whoever leads it. Does nothing without a party. */
    public CompletableFuture<Void> endPartyOf(UUID player) {
        MCPartyProvider provider = provider();
        return provider.partyOf(player).thenCompose(party -> party.map(Party::leader).map(provider::disbandParty)
                .orElseGet(() -> CompletableFuture.completedFuture(null))).thenApply(party -> null);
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

2. `CompletableFuture<Party> disbandParty(UUID leader)` deletes the party this player leads and answers with the party as it was. It is
   refused for a player who leads no party. The leader may be offline.
3. The name is free at once. The items go into the inventory of the leader, then into their ender chest, and the rest drops where they
   stand. Items the leader cannot get now wait until they can.
4. It cannot be undone. Ask the player first when a player starts it.

Every function returns at once. The `CompletableFuture` completes on another thread, so go back to the thread of the player before you
touch the world or an inventory. When a rule refuses the change, the future fails with
`io.github.mcbarbatos.mcparty.common.PartyException`, wrapped in a `CompletionException` in a later stage. Its message is a sentence for
the player.

## Verification

- Put an item into `/party inventory`, then call `endPartyOf`. The leader has the item, and `/party info` finds no party.
