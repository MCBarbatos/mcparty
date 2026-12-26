package io.github.mcbarbatos.mcparty.bukkit;

import io.github.mcbarbatos.mcparty.api.PartyStore;
import io.github.mcbarbatos.mcparty.common.storage.PartyStores;
import org.bukkit.configuration.ConfigurationSection;

import java.nio.file.Path;
import java.time.Duration;
import java.util.Locale;

/** Opens the storage that {@code database.type} names. */
final class PartyStoreFactory {

    private PartyStoreFactory() {
    }

    /**
     * @param config The settings.
     * @param folder The folder of the plugin, where the SQLite file is.
     * @return The open storage.
     */
    static PartyStore open(ConfigurationSection config, Path folder) {
        String type = config.getString("database.type", "sqlite").trim().toLowerCase(Locale.ROOT);
        return switch (type) {
            case "sqlite" -> {
                // Only its file needs the folder.
                folder.toFile().mkdirs();
                yield PartyStores.sqlite(folder.resolve(config.getString("database.sqlite.file", "mcparty.db")));
            }
            case "mysql", "mariadb" -> PartyStores.mysql(server(config, "database.mysql.", 3306));
            case "postgresql" -> PartyStores.postgresql(server(config, "database.postgresql.", 5432));
            case "mongodb" -> PartyStores.mongodb(config.getString("database.mongodb.uri", "mongodb://localhost:27017"),
                    config.getString("database.mongodb.database", "mcparty"));
            case "central" -> PartyStores.central(config.getString("central_server.url", ""),
                    config.getString("central_server.token", ""),
                    Duration.ofSeconds(Math.max(1, config.getInt("central_server.timeout_seconds", 30))));
            default -> throw new IllegalArgumentException("There is no database.type '" + type
                    + "'. Use sqlite, mysql, postgresql, mongodb or central.");
        };
    }

    private static PartyStores.Server server(ConfigurationSection config, String at, int port) {
        return new PartyStores.Server(config.getString(at + "host", "localhost"), config.getInt(at + "port", port),
                config.getString(at + "database", "mcparty"), config.getString(at + "username", ""),
                config.getString(at + "password", ""), config.getBoolean(at + "ssl"));
    }
}
