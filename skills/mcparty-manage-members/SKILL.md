---
name: mcparty-manage-members
description: Lets another plugin invite a player to a party of MCParty, accept an invite, leave a party or remove a member. Use it for a party menu or for a game that builds teams.
metadata:
  tags: agents/skill plugin/mcparty
  updated: "2026-12-26"
---

# Manage Party Members

MCParty keeps groups of players with a leader. This skill changes who is in one.

## When to Use

- Your plugin has a menu for invites and members.
- Your plugin ends a game and takes players out of a party.

Not for handing over the lead or ending a party.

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

1. Add this class `PartyMembers`. With `softdepend`, touch it only when `Bukkit.getPluginManager().isPluginEnabled("MCParty")` is true.

```java
package com.example.yourplugin;

import io.github.mcbarbatos.mcparty.common.MCPartyProvider;
import io.github.mcbarbatos.mcparty.common.PartyException;

import java.util.concurrent.CompletionException;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

/** Changes the members of a party. */
public final class PartyMembers {

    /** Invites an online player. They get a message with the command to join. */
    public void invite(Player leader, String playerName) {
        provider().invitePlayer(leader.getUniqueId(), playerName).whenComplete((guest, error) -> {
            if (error == null) {
                leader.sendMessage("Invited " + guest.name() + ".");
            } else {
                refused(leader, error);
            }
        });
    }

    /** Joins the only party that invited the player. */
    public void accept(Player player) {
        provider().acceptInvite(player.getUniqueId(), "").whenComplete((party, error) -> {
            if (error == null) {
                player.sendMessage("You are in " + party.name() + ".");
            } else {
                refused(player, error);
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
| `CompletableFuture<PartyMember> invitePlayer(UUID leader, String playerName)` | The caller is no leader, the player is not online on this server, is in the party, was invited already, or the party is full |
| `CompletableFuture<Party> acceptInvite(UUID player, String partyName)` | No invite is open, the player is in a party, or the party is full. An empty `partyName` works with one open invite |
| `CompletableFuture<Party> leaveParty(UUID player)` | The player is in no party, or leads it |
| `CompletableFuture<PartyMember> kickMember(UUID leader, String playerName)` | The caller is no leader, or the player is no other member. The member may be offline |

3. An invite is open for 60 seconds by default, and only on the server where it was made.
4. MCParty tells the other members about each change. Do not send the same message again.

Every function returns at once. The `CompletableFuture` completes on another thread, so go back to the thread of the player before you
touch the world or an inventory. When a rule refuses the change, the future fails with
`io.github.mcbarbatos.mcparty.common.PartyException`, wrapped in a `CompletionException` in a later stage. Its message is a sentence for
the player.

## Verification

- Invite a second account and accept there. `/party info` shows both.
- Accept without an invite. The player reads that there is no open invite.
