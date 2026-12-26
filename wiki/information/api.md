# API

Other plugins use one class, `MCPartyProvider`. MCParty registers it with the services manager of Bukkit when it starts.

| Module | Content |
| --- | --- |
| `io.github.mcbarbatos:mcparty-api` | The types `Party`, `PartyMember`, and the contracts for storage and server. |
| `io.github.mcbarbatos:mcparty-common` | `MCPartyProvider` and `PartyException`. |
| `io.github.mcbarbatos:mcparty-bukkit` | The plugin classes. |

They are in the GitHub Packages of `MCBarbatos/mcparty`.

Every function returns at once with a `CompletableFuture`, which completes on another thread. When a rule refuses the change, the future
fails with a `PartyException`, and its message can be shown to the player.

| Job | Skill |
| --- | --- |
| Find the party of a player, or a party by name | [Read a Party](../../skills/mcparty-read-party/SKILL.md) |
| Create or rename a party | [Create a Party](../../skills/mcparty-create-party/SKILL.md) |
| Invite, accept, leave, remove | [Manage Members](../../skills/mcparty-manage-members/SKILL.md) |
| Hand over the lead | [Transfer the Leader](../../skills/mcparty-transfer-leader/SKILL.md) |
| Open the inventory or the ender chest | [Open the Party Items](../../skills/mcparty-open-items/SKILL.md) |
| End a party | [Disband a Party](../../skills/mcparty-disband-party/SKILL.md) |
