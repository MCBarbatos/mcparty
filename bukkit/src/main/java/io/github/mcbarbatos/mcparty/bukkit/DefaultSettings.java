package io.github.mcbarbatos.mcparty.bukkit;

/** Every setting of this plugin with its default. The database of MCLibs holds what differs. */
public final class DefaultSettings {

    /** YAML with a comment above each setting, which the AI reads. */
    public static final String YAML = """
        party:
          # How many players a party may have, its leader included.
          max_members: 8
          # How long an invite is open, in seconds.
          invite_seconds: 60
          # Whether every party has an inventory and an ender chest that its members share. MCMultiverse or MCRealm keeps
          # the items, so one of the two must be installed. /party inventory set <true|false> and
          # /party enderchest set <true|false> change them without a restart.
          inventory: false
          enderchest: false

        # Where MCParty keeps the parties. type is sqlite (default, one file in this
        # folder, nothing to set up), mysql (also for MariaDB), postgresql, mongodb or
        # central (the MCEngine central server in the central_server block below). The
        # servers of a network all use the same one, and not sqlite. The tables are
        # created on the first start.
        database:
          type: "sqlite"
          sqlite:
            # File name inside the plugin data folder
            file: "mcparty.db"
          mysql:
            host: "localhost"
            port: 3306
            database: "mcparty"
            username: "root"
            password: ""
            # false encrypts when the server can. true also refuses a server without a
            # valid certificate for the host.
            ssl: false
          postgresql:
            host: "localhost"
            port: 5432
            database: "mcparty"
            username: "postgres"
            password: ""
            ssl: false
          mongodb:
            # TLS is part of the uri: tls=true, or mongodb+srv.
            uri: "mongodb://localhost:27017"
            database: "mcparty"

        # The MCEngine central server, used when database.type is "central".
        central_server:
          # Its address without a slash at the end. It must use https, except for a
          # server on this machine.
          url: ""
          # An issued key (mcc_...), one for each game server. It signs each request
          # with ML-DSA-65 and is never sent.
          token: ""
          # Timeout of each request, in seconds.
          timeout_seconds: 30
        """;

    private DefaultSettings() {
    }
}
