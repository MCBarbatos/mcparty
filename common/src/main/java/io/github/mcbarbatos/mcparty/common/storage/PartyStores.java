package io.github.mcbarbatos.mcparty.common.storage;

import com.zaxxer.hikari.HikariConfig;
import io.github.mcbarbatos.mcparty.api.PartyStore;
import io.github.mcengine.mclibs.common.central.CentralHttpClient;
import io.github.mcengine.mclibs.common.sql.JdbcUrls;

import java.nio.file.Path;
import java.time.Duration;

/** Opens the storage a server uses. Each method creates what is missing. */
public final class PartyStores {

    private static final int POOL_SIZE = 4;

    private PartyStores() {
    }

    /**
     * How to reach a database server.
     *
     * @param host     The host.
     * @param port     The port.
     * @param database The database.
     * @param username The user.
     * @param password The password.
     * @param ssl      Whether to refuse a server without a valid certificate.
     */
    public record Server(String host, int port, String database, String username, String password, boolean ssl) {

        /** Leaves the password out. */
        @Override
        public String toString() {
            return "Server[" + this.host + ':' + this.port + '/' + this.database + ']';
        }
    }

    /**
     * @param file The database file.
     * @return Parties in SQLite.
     */
    public static PartyStore sqlite(Path file) {
        HikariConfig config = config("org.sqlite.JDBC", "jdbc:sqlite:" + file);
        // SQLite has one writer. One connection makes the others wait instead of fail.
        config.setMaximumPoolSize(1);
        return new JdbcPartyStore(config, false);
    }

    /**
     * @param server The server.
     * @return Parties in MySQL or MariaDB.
     */
    public static PartyStore mysql(Server server) {
        return new JdbcPartyStore(login(server, config("com.mysql.cj.jdbc.Driver",
                JdbcUrls.mysql(server.host(), server.port(), server.database(), server.ssl()))), true);
    }

    /**
     * @param server The server.
     * @return Parties in PostgreSQL.
     */
    public static PartyStore postgresql(Server server) {
        return new JdbcPartyStore(login(server, config("org.postgresql.Driver",
                JdbcUrls.postgresql(server.host(), server.port(), server.database(), server.ssl()))), false);
    }

    /**
     * @param uri      The connection string.
     * @param database The database.
     * @return Parties in MongoDB.
     */
    public static PartyStore mongodb(String uri, String database) {
        return new MongoPartyStore(uri, database);
    }

    /**
     * @param url     The address of the central server.
     * @param token   Its key.
     * @param timeout How long to wait for an answer.
     * @return Parties on the central server.
     */
    public static PartyStore central(String url, String token, Duration timeout) {
        return new CentralPartyStore(new CentralHttpClient(url, token, timeout));
    }

    private static HikariConfig config(String driver, String url) {
        HikariConfig config = new HikariConfig();
        config.setPoolName("MCParty");
        config.setDriverClassName(driver);
        config.setJdbcUrl(url);
        config.setMaximumPoolSize(POOL_SIZE);
        config.setMinimumIdle(0);
        return config;
    }

    private static HikariConfig login(Server server, HikariConfig config) {
        config.setUsername(server.username());
        config.setPassword(server.password());
        return config;
    }
}
