---
name: mcparty-transfer-leader
description: Lets another plugin make another member the leader of a party in MCParty. Use it for a menu button or when a leader goes away. Only a member of the party can become the leader.
metadata:
  tags: agents/skill plugin/mcparty
  updated: "2026-12-26"
---

# Transfer the Party Leader

MCParty keeps groups of players with a leader. This skill hands over the lead.

## When to Use

- Your plugin has a button that makes a member the leader.
- Your plugin replaces a leader who is away.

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

1. Add this class `PartyLead`. With `softdepend`, touch it only when `Bukkit.getPluginManager().isPluginEnabled("MCParty")` is true.

```java
package com.example.yourplugin;

import io.github.mcbarbatos.mcparty.common.MCPartyProvider;
import io.github.mcbarbatos.mcparty.common.PartyException;

import java.util.concurrent.CompletionException;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

/** Hands over the lead. */
public final class PartyLead {

    /** Makes a member the leader. */
    public void handOver(Player leader, String memberName) {
        provider().transferLeader(leader.getUniqueId(), memberName).whenComplete((member, error) -> {
            if (error == null) {
                leader.sendMessage(member.name() + " leads the party now.");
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

2. `CompletableFuture<PartyMember> transferLeader(UUID leader, String playerName)` answers with the new leader. `leader` must lead the
   party now. `playerName` is the name of another member, upper or lower case, who may be offline. A player who is not in the party is
   refused.
3. The old leader stays a member. The other members get a message.
4. Ask the player before you call it: only the new leader can give the lead back.

Every function returns at once. The `CompletableFuture` completes on another thread, so go back to the thread of the player before you
touch the world or an inventory. When a rule refuses the change, the future fails with
`io.github.mcbarbatos.mcparty.common.PartyException`, wrapped in a `CompletionException` in a later stage. Its message is a sentence for
the player.

## Verification

- Call `handOver` with a member. `/party info` shows them as the leader.
- Call it with a player outside the party. The leader reads that they are not a member.
