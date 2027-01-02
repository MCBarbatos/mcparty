---
name: mcparty-open-items
description: Lets another plugin show a player the shared inventory or ender chest of their party in MCParty. Use it for a chest block, an NPC or a menu button. Needs MCMultiverse or MCRealm on the server, and the inventory or ender chest switched on.
metadata:
  tags: agents/skill plugin/mcparty
  updated: "2026-12-26"
---

# Open the Party Items

A party of MCParty has an inventory and an ender chest that all members share. This skill opens them.

## When to Use

- A block, NPC or button of your plugin opens the items of the party.

Not for reading or changing items without a menu.

## Prerequisites

- Java 25, and a plugin for SpigotMC, PaperMC or Folia.
- MCLibs and MCParty on the server.
- The inventory or the ender chest switched on by the server with `/party inventory set true` or `/party enderchest set true`. Both are
  off at first.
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

1. Add this class `PartyChest`. With `softdepend`, touch it only when `Bukkit.getPluginManager().isPluginEnabled("MCParty")` is true.

```java
package com.example.yourplugin;

import io.github.mcbarbatos.mcparty.common.MCPartyProvider;
import io.github.mcbarbatos.mcparty.common.PartyException;

import java.util.concurrent.CompletionException;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

/** Opens the items of a party. */
public final class PartyChest {

    /** Opens the first ender chest page of the player's party. */
    public void open(Player player) {
        provider().openEnderChest(player.getUniqueId(), 1).whenComplete((opened, error) -> {
            if (error != null) {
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

2. The functions are `CompletableFuture<Boolean> openInventory(UUID player, int page)` and
   `CompletableFuture<Boolean> openEnderChest(UUID player, int page)`. Pages start at 1.
3. The answer is `true` when the menu opened. `false` means the player was told why, for example because the page
   is open on another server.
4. Ask `areItemsAvailable()` before you offer the storage. The future fails when the player is in no party, when neither MCMultiverse nor MCRealm runs, or when the server switched this storage
   off. `provider().isStorageEnabled(PartyStorage.ENDERCHEST)` tells it before, for example to hide your button. `PartyStorage` is in
   `io.github.mcbarbatos.mcparty.api`. Leave `setStorageEnabled` to a menu for operators: it changes every party.
5. MCMultiverse and MCRealm save the items when the menu closes. Do not cancel or copy clicks in that menu.

Every function returns at once. The `CompletableFuture` completes on another thread, so go back to the thread of the player before you
touch the world or an inventory. When a rule refuses the change, the future fails with
`io.github.mcbarbatos.mcparty.common.PartyException`, wrapped in a `CompletionException` in a later stage. Its message is a sentence for
the player.

## Verification

- Put an item into the page as one member, close it, and open it as another member. The item is there.
