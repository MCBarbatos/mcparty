# Configuration

MCParty has no `config.yml`. MCLibs keeps the settings of every plugin in one database, and all servers that
share this database have the same settings. Without any setup, MCParty runs on the defaults below.

There are two ways to change a setting:

* **Ask the AI:** `/mcparty chat` or `/mcparty ask <text>`, such as "allow 12 players in a party". This needs MCAgents and
  MCAgentsChat, and the node `mcbarbatos.mcparty.settings`, which operators have. The AI never gets a password, token or key:
  you type it in the chat when you are asked, and it goes straight into the database, encrypted.
* **By command:** `/mclibs settings set MCParty <setting> <value>`, in the game or in the console, for operators. `/mclibs settings get
  MCParty` shows every setting. A password, token or key is set with `/mclibs settings secret MCParty <setting>`: you type it
  after the command, when you are asked.

A change counts after a restart, except `/party inventory set` and `/party enderchest set`, which count at once.
[Settings of every plugin](https://github.com/MCEngine/mclibs/blob/master/wiki/guides/settings.md)
explains how servers share settings, the key file, and settings of one server only.

When MCLibs uses a shared database, MCParty keeps its data there too. Set `database.type` only when MCParty should use
another one.

## Settings

| Setting | Default | Meaning |
| --- | --- | --- |
| `party.max_members` | `8` | How many players a party may have, its leader included. A party that is larger already keeps its members. |
| `party.invite_seconds` | `60` | How long an invite is open. |
| `party.inventory` | `false` | Whether parties have an inventory. `/party inventory set <true\|false>` changes it. Needs MCMultiverse or MCRealm. |
| `party.enderchest` | `false` | Whether parties have an ender chest. `/party enderchest set <true\|false>` changes it. Needs MCMultiverse or MCRealm. |
| `database.type` | `sqlite` | Where the parties are: `sqlite`, `mysql` (also for MariaDB), `postgresql`, `mongodb` or `central`. |
| `database.sqlite.file` | `mcparty.db` | File name inside `plugins/MCParty/`. |
| `database.mysql.host`, `.port`, `.database`, `.username`, `.password` | `localhost`, `3306`, `mcparty`, `root`, empty | The MySQL or MariaDB server. |
| `database.postgresql.host`, `.port`, `.database`, `.username`, `.password` | `localhost`, `5432`, `mcparty`, `postgres`, empty | The PostgreSQL server. |
| `database.mysql.ssl`, `database.postgresql.ssl` | `false` | `false` encrypts when the server can. `true` also refuses a server without a valid certificate for the host. |
| `database.mongodb.uri`, `.database` | `mongodb://localhost:27017`, `mcparty` | The MongoDB server. |
| `central_server.url` | empty | Address of the MCEngine central server, 1.2.0 or newer. It must use https, except on the same machine. |
| `central_server.token` | empty | An issued key (`mcc_...`), one for each game server. It signs each request with ML-DSA-65 and is never sent. |
| `central_server.timeout_seconds` | `30` | Timeout of each request. |

## Several servers

All servers of a network use the same database, and not SQLite. A party, its members and its name then count on every server. An invite
stays on the server where it was made. The items need MCMultiverse or MCRealm with a shared database too.

The tables are created on the first start. A new database is empty: parties are not copied from the old one.
