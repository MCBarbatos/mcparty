# Commands and Permissions

`/party` is short for `/mcparty`. Only a player can use a party, so the console can use only `inventory set`,
`enderchest set`, `version check`, `ask` and `chat`.

| Command | Permission | What it does |
| --- | --- | --- |
| `/party create <name>` | `mcbarbatos.mcparty.create` | Create a party. You lead it. |
| `/party name <name>` | `mcbarbatos.mcparty.name` | Give your party another name. |
| `/party invite <player>` | `mcbarbatos.mcparty.invite` | Invite a player who is online on this server. |
| `/party accept [party]` | `mcbarbatos.mcparty.accept` | Join a party that invited you. Name it when several did. |
| `/party leave` | `mcbarbatos.mcparty.leave` | Leave your party. |
| `/party kick <member>` | `mcbarbatos.mcparty.kick` | Remove a member, also one who is offline. |
| `/party transfer <member>` | `mcbarbatos.mcparty.transfer` | Make a member the leader. |
| `/party disband` | `mcbarbatos.mcparty.disband` | End your party. You get its items. |
| `/party info [party]` | `mcbarbatos.mcparty.info` | Show the leader and the members of your party, or of another one. |
| `/party list [text]` | `mcbarbatos.mcparty.list` | List the parties, or those with the text in their name. |
| `/party inventory [page]` | `mcbarbatos.mcparty.inventory` | Open the inventory of your party. |
| `/party enderchest [page]` | `mcbarbatos.mcparty.enderchest` | Open the ender chest of your party. |
| `/party inventory set <true\|false>` | `mcbarbatos.mcparty.inventory.set` | Decide whether parties have an inventory. |
| `/party enderchest set <true\|false>` | `mcbarbatos.mcparty.enderchest.set` | Decide whether parties have an ender chest. |
| `/party help` | none | List the commands you may use. |
| `/party version check` | `mcbarbatos.mcparty.version` | Check for a newer version. |

Everyone has these permissions, except `mcbarbatos.mcparty.version` and the two that end in `.set`, which operators have. Only the leader
can use `name`, `invite`, `kick`, `transfer` and `disband`.

`inventory` and `enderchest` need MCMultiverse or MCRealm, and both are off at first. Each has its own switch:

- `set` counts at once on this server, and after a restart on other servers that share the settings.
- Switching off deletes nothing. The items stay stored, come back with `set true`, and go to the leader when the party ends.
- A menu that is open when you switch off stays open until the player closes it.

## Ask the AI

| Command | Permission | What it does |
| --- | --- | --- |
| `/party ask <text>` | `mcbarbatos.mcparty.ask` | Asks the AI one question or gives it one task. |
| `/party chat [text]` | `mcbarbatos.mcparty.chat` | Starts a conversation. Write in the chat, and type `exit` to end it. |

These need MCAgents and MCAgentsChat. The AI gets only the tools of this plugin that you may use yourself, so an answer
costs few tokens. It asks before it changes something, as your `/agents mode` says. Wait for an answer before you send
the next message. Changing settings also needs `mcbarbatos.mcparty.settings`, and
reading or changing files in the folder of MCParty needs `mcbarbatos.mcparty.files`. Operators have both.

## All permissions

- `mcbarbatos.mcparty.*` grants every command and AI tool.
- `mcbarbatos.mcparty.tool.*` grants every [AI tool](ai-tools.md).
