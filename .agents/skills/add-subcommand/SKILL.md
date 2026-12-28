---
name: add-subcommand
description: Add a /mcparty subcommand and the AI tool that does the same, each with its permission node. Use when players need a new party action.
metadata:
  tags: agents/skill area/commands
  updated: "2026-12-26"
---

# Add a Subcommand and an AI Tool

1. Make sure `MCPartyProvider` has the function. If not, add it there first, with the rule in `PartyService`.
2. Add one line to `subs` in `bukkit/src/main/java/io/github/mcbarbatos/mcparty/bukkit/command/PartyCommand.java`: name, arguments, help text, provider function, answer. A sentence that the AI also uses goes into `PartyText`. An argument in `<>` is required.
3. Add one `tool(...)` to `common/src/main/java/io/github/mcbarbatos/mcparty/common/agent/PartyTools.java`: action, whether it needs a confirmation, description, schema and provider function. Set the confirmation to `true` when the change cannot be taken back by the player alone.
4. In `bukkit/src/main/resources/plugin.yml` declare `mcbarbatos.mcparty.{subcommand}` and `mcbarbatos.mcparty.tool.mcparty_{action}`, and add each to the children of its `.*` node. Add the first one to the `permission:` list of the command too, and leave the `usage` line alone: the server prints it to everyone. `PluginDescriptorTest` fails when one is missing.
5. Update `wiki/information/commands.md` and `wiki/information/ai-tools.md`.

## Verification

- `./gradlew build` passes. It needs `GITHUB_ACTOR` and `GITHUB_TOKEN` (`read:packages`), because the MCLibs libraries come from GitHub Packages.
