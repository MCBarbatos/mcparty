# AI Tools

With MCAgents and MCAgentsChat a player can write `/party ask make Steve the leader` instead of a command. The AI uses the tools below.
Each one acts for the player who asks and follows the same rules as the commands: only the leader changes the party, and the lead goes
only to a member. The AI finds a member by player name.

The AI does only what the asking player may do. Every tool has the node `mcbarbatos.mcparty.tool.{tool}`, and
`mcbarbatos.mcparty.tool.*` grants them all. A tool without the node is not even sent to the AI.

| Tool | Default | What it does |
| --- | --- | --- |
| `mcparty_my_party` | everyone | Read your party. |
| `mcparty_find_parties` | everyone | Find parties by name. |
| `mcparty_create` | everyone | Create a party. |
| `mcparty_rename` | everyone | Give your party another name. |
| `mcparty_invite` | everyone | Invite a player. |
| `mcparty_accept_invite` | everyone | Accept an invite. |
| `mcparty_leave` | everyone | Leave your party. |
| `mcparty_kick` | everyone | Remove a member. |
| `mcparty_transfer_leader` | everyone | Make a member the leader. |
| `mcparty_disband` | everyone | Delete your party. |
| `mcparty_get_player_party` | operators | Read the party of any player, by name or UUID, also offline. |
| `mcparty_admin_rename` | operators | Rename any party. |
| `mcparty_admin_disband` | operators | Delete any party. |
| `mcparty_open_items` | everyone | Open the inventory or the ender chest of your party, when the server switched it on. |

`mcparty_rename`, `mcparty_leave`, `mcparty_kick`, `mcparty_transfer_leader`, `mcparty_disband` and the two `admin` tools ask the player to confirm, unless
their `/agents mode` is `agentic`. In the mode `manual` every tool asks.

Without MCAgents the tools are not there, and everything else works.
