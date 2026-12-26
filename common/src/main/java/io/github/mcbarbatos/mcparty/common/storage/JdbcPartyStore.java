package io.github.mcbarbatos.mcparty.common.storage;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import io.github.mcbarbatos.mcparty.api.Party;
import io.github.mcbarbatos.mcparty.api.PartyMember;
import io.github.mcbarbatos.mcparty.api.PartyOutcome;
import io.github.mcbarbatos.mcparty.api.PartyStore;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/** Keeps parties in SQLite, MySQL, MariaDB or PostgreSQL. */
final class JdbcPartyStore implements PartyStore {

    private static final List<String> TABLES = List.of(
            "CREATE TABLE IF NOT EXISTS mcparty_party (party_id CHAR(36) NOT NULL PRIMARY KEY, "
                    + "name VARCHAR(32) NOT NULL UNIQUE, leader CHAR(36) NOT NULL)",
            "CREATE TABLE IF NOT EXISTS mcparty_member (player CHAR(36) NOT NULL PRIMARY KEY, "
                    + "player_name VARCHAR(64) NOT NULL, party_id CHAR(36) NOT NULL)",
            "CREATE TABLE IF NOT EXISTS mcparty_return (party_id CHAR(36) NOT NULL PRIMARY KEY, heir CHAR(36) NOT NULL)");
    /** Every member of the parties an inner query finds. */
    private static final String READ = "SELECT p.party_id, p.name, p.leader, m.player, m.player_name FROM (%s) f "
            + "JOIN mcparty_party p ON p.party_id = f.party_id JOIN mcparty_member m ON m.party_id = p.party_id "
            + "ORDER BY p.name, m.player_name";
    private static final String BY_PLAYER = READ.formatted("SELECT party_id FROM mcparty_member WHERE player = ?");
    private static final String BY_NAME = READ.formatted("SELECT party_id FROM mcparty_party WHERE name = ?");
    private static final String SEARCH = READ.formatted(
            "SELECT party_id FROM mcparty_party WHERE name LIKE ? ESCAPE '!' ORDER BY name LIMIT ?");
    /** Changes nothing, but makes every other change of the party wait. It comes first in each transaction. */
    private static final String LOCK = "UPDATE mcparty_party SET leader = leader WHERE party_id = ?";
    private static final String LOCK_LED = LOCK + " AND leader = ?";

    private final HikariDataSource pool;

    JdbcPartyStore(HikariConfig config, boolean mysql) {
        this.pool = new HikariDataSource(config);
        try {
            createTables(mysql);
        } catch (RuntimeException e) {
            this.pool.close();
            throw e;
        }
    }

    @FunctionalInterface
    private interface Work<T> {
        T on(Connection connection) throws SQLException;
    }

    private void createTables(boolean mysql) {
        Work<Void> create = connection -> {
            for (String table : TABLES) {
                run(connection, mysql ? table + " CHARACTER SET utf8mb4 COLLATE utf8mb4_bin" : table);
            }
            return null;
        };
        try {
            read("create the tables", create);
        } catch (PartyStoreException e) {
            // Two servers that create a table at once can make one of them fail. Now it is there.
            read("create the tables", create);
        }
    }

    // ---- reading ---------------------------------------------------------

    @Override
    public Optional<Party> byPlayer(UUID player) {
        return parties(BY_PLAYER, player.toString()).stream().findFirst();
    }

    @Override
    public Optional<Party> byName(String name) {
        return parties(BY_NAME, name).stream().findFirst();
    }

    @Override
    public List<Party> search(String part, int limit) {
        return parties(SEARCH, '%' + part.replace("!", "!!").replace("%", "!%").replace("_", "!_") + '%', limit);
    }

    private List<Party> parties(String sql, Object... values) {
        return read("read the parties", connection -> {
            Map<UUID, Party> heads = new LinkedHashMap<>();
            Map<UUID, List<PartyMember>> members = new HashMap<>();
            try (PreparedStatement query = prepare(connection, sql, values); ResultSet rows = query.executeQuery()) {
                while (rows.next()) {
                    UUID id = UUID.fromString(rows.getString(1));
                    heads.putIfAbsent(id, new Party(id, rows.getString(2), UUID.fromString(rows.getString(3)), List.of()));
                    members.computeIfAbsent(id, key -> new ArrayList<>())
                            .add(new PartyMember(UUID.fromString(rows.getString(4)), rows.getString(5)));
                }
            }
            return heads.values().stream()
                    .map(party -> new Party(party.id(), party.name(), party.leader(), members.get(party.id()))).toList();
        });
    }

    @Override
    public Map<UUID, UUID> returns(Collection<UUID> heirs) {
        if (heirs.isEmpty()) {
            return Map.of();
        }
        String places = String.join(",", Collections.nCopies(heirs.size(), "?"));
        return read("read the items to give back", connection -> {
            Map<UUID, UUID> found = new HashMap<>();
            try (PreparedStatement query = prepare(connection, "SELECT party_id, heir FROM mcparty_return WHERE heir IN ("
                    + places + ")", heirs.stream().map(UUID::toString).toArray()); ResultSet rows = query.executeQuery()) {
                while (rows.next()) {
                    found.put(UUID.fromString(rows.getString(1)), UUID.fromString(rows.getString(2)));
                }
            }
            return found;
        });
    }

    // ---- changing --------------------------------------------------------

    @Override
    public PartyOutcome create(UUID id, String name, PartyMember leader) {
        try {
            return change("create the party", connection -> {
                run(connection, "INSERT INTO mcparty_party (party_id, name, leader) VALUES (?, ?, ?)", id, name, leader.player());
                add(connection, id, leader);
                return PartyOutcome.DONE;
            });
        } catch (PartyStoreException e) {
            if (byPlayer(leader.player()).isPresent()) {
                return PartyOutcome.IN_PARTY;
            }
            return nameTaken(name, e);
        }
    }

    @Override
    public PartyOutcome rename(UUID id, UUID leader, String name) {
        try {
            return change("rename the party", connection -> done(run(connection,
                    "UPDATE mcparty_party SET name = ? WHERE party_id = ? AND leader = ?", name, id, leader)));
        } catch (PartyStoreException e) {
            return nameTaken(name, e);
        }
    }

    private PartyOutcome nameTaken(String name, PartyStoreException error) {
        if (byName(name).isPresent()) {
            return PartyOutcome.NAME_TAKEN;
        }
        throw error;
    }

    @Override
    public PartyOutcome join(UUID id, PartyMember player, int maxMembers) {
        try {
            return change("add the member", connection -> {
                if (run(connection, LOCK, id) == 0) {
                    return PartyOutcome.CHANGED;
                }
                if (count(connection, "SELECT COUNT(*) FROM mcparty_member WHERE player = ?", player.player()) > 0) {
                    return PartyOutcome.IN_PARTY;
                }
                if (count(connection, "SELECT COUNT(*) FROM mcparty_member WHERE party_id = ?", id) >= maxMembers) {
                    return PartyOutcome.FULL;
                }
                add(connection, id, player);
                return PartyOutcome.DONE;
            });
        } catch (PartyStoreException e) {
            if (byPlayer(player.player()).isPresent()) {
                return PartyOutcome.IN_PARTY;
            }
            throw e;
        }
    }

    @Override
    public PartyOutcome leave(UUID id, UUID player) {
        return change("remove the member", connection -> done(run(connection, LOCK + " AND leader <> ?", id, player) == 0 ? 0
                : run(connection, "DELETE FROM mcparty_member WHERE party_id = ? AND player = ?", id, player)));
    }

    @Override
    public PartyOutcome transfer(UUID id, UUID leader, UUID member) {
        return change("change the leader", connection -> {
            if (run(connection, LOCK_LED, id, leader) == 0
                    || count(connection, "SELECT COUNT(*) FROM mcparty_member WHERE party_id = ? AND player = ?", id, member) == 0) {
                return PartyOutcome.CHANGED;
            }
            return done(run(connection, "UPDATE mcparty_party SET leader = ? WHERE party_id = ?", member, id));
        });
    }

    @Override
    public PartyOutcome disband(UUID id, UUID leader) {
        return change("disband the party", connection -> {
            if (run(connection, LOCK_LED, id, leader) == 0) {
                return PartyOutcome.CHANGED;
            }
            run(connection, "INSERT INTO mcparty_return (party_id, heir) VALUES (?, ?)", id, leader);
            run(connection, "DELETE FROM mcparty_member WHERE party_id = ?", id);
            return done(run(connection, "DELETE FROM mcparty_party WHERE party_id = ?", id));
        });
    }

    @Override
    public void updateName(PartyMember player) {
        read("save the player name", connection ->
                run(connection, "UPDATE mcparty_member SET player_name = ? WHERE player = ?", player.name(), player.player()));
    }

    @Override
    public void finishReturn(UUID id) {
        read("finish giving items back", connection -> run(connection, "DELETE FROM mcparty_return WHERE party_id = ?", id));
    }

    private static void add(Connection connection, UUID id, PartyMember member) throws SQLException {
        run(connection, "INSERT INTO mcparty_member (player, player_name, party_id) VALUES (?, ?, ?)",
                member.player(), member.name(), id);
    }

    private static PartyOutcome done(int rows) {
        return rows == 0 ? PartyOutcome.CHANGED : PartyOutcome.DONE;
    }

    // ---- JDBC ------------------------------------------------------------

    private static PreparedStatement prepare(Connection connection, String sql, Object... values) throws SQLException {
        PreparedStatement statement = connection.prepareStatement(sql);
        for (int i = 0; i < values.length; i++) {
            statement.setObject(i + 1, values[i] instanceof UUID id ? id.toString() : values[i]);
        }
        return statement;
    }

    private static int run(Connection connection, String sql, Object... values) throws SQLException {
        try (PreparedStatement statement = prepare(connection, sql, values)) {
            return statement.executeUpdate();
        }
    }

    private static int count(Connection connection, String sql, Object... values) throws SQLException {
        try (PreparedStatement query = prepare(connection, sql, values); ResultSet row = query.executeQuery()) {
            row.next();
            return row.getInt(1);
        }
    }

    /** Runs work whose statements each stand alone. */
    private <T> T read(String task, Work<T> work) {
        try (Connection connection = this.pool.getConnection()) {
            return work.on(connection);
        } catch (SQLException e) {
            throw new PartyStoreException("Could not " + task + ": " + e.getMessage(), e);
        }
    }

    /** Runs a transaction. */
    private PartyOutcome change(String task, Work<PartyOutcome> work) {
        return read(task, connection -> {
            connection.setAutoCommit(false);
            try {
                PartyOutcome outcome = work.on(connection);
                connection.commit();
                return outcome;
            } catch (SQLException | RuntimeException e) {
                connection.rollback();
                throw e;
            }
        });
    }

    @Override
    public void close() {
        this.pool.close();
    }
}
