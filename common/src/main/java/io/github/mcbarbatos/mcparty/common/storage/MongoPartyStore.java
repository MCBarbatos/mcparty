package io.github.mcbarbatos.mcparty.common.storage;

import com.mongodb.ErrorCategory;
import com.mongodb.MongoException;
import com.mongodb.MongoWriteException;
import com.mongodb.client.FindIterable;
import com.mongodb.client.MongoClient;
import com.mongodb.client.MongoClients;
import com.mongodb.client.MongoCollection;
import com.mongodb.client.model.Filters;
import com.mongodb.client.model.IndexOptions;
import com.mongodb.client.model.Indexes;
import com.mongodb.client.model.Sorts;
import com.mongodb.client.model.Updates;
import com.mongodb.client.result.UpdateResult;
import io.github.mcbarbatos.mcparty.api.Party;
import io.github.mcbarbatos.mcparty.api.PartyMember;
import io.github.mcbarbatos.mcparty.api.PartyOutcome;
import io.github.mcbarbatos.mcparty.api.PartyStore;
import org.bson.Document;
import org.bson.conversions.Bson;

import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Function;
import java.util.regex.Pattern;
import java.util.stream.StreamSupport;

/**
 * Keeps each party in one MongoDB document, so every change is atomic without a transaction. A disbanded
 * party keeps only its id and its {@code heir} until the items are given back.
 */
final class MongoPartyStore implements PartyStore {

    private static final String ID = "_id";
    private static final String NAME = "name";
    private static final String LEADER = "leader";
    private static final String MEMBERS = "members";
    private static final String PLAYER = "player";
    private static final String MEMBER_PLAYER = MEMBERS + '.' + PLAYER;
    private static final String HEIR = "heir";

    private final MongoClient client;
    private final MongoCollection<Document> parties;

    MongoPartyStore(String uri, String database) {
        this.client = MongoClients.create(uri);
        this.parties = this.client.getDatabase(database).getCollection("mcparty_party");
        try {
            run("create the indexes", all -> {
                // Documents without the field, which are disbanded parties, are left out.
                all.createIndex(Indexes.ascending(NAME), unique(NAME));
                return all.createIndex(Indexes.ascending(MEMBER_PLAYER), unique(MEMBER_PLAYER));
            });
        } catch (PartyStoreException e) {
            this.client.close();
            throw e;
        }
    }

    private static IndexOptions unique(String field) {
        return new IndexOptions().unique(true).partialFilterExpression(Filters.exists(field));
    }

    // ---- reading ---------------------------------------------------------

    @Override
    public Optional<Party> byPlayer(UUID player) {
        return find(Filters.eq(MEMBER_PLAYER, player.toString()), 1).stream().findFirst();
    }

    @Override
    public Optional<Party> byName(String name) {
        return find(Filters.eq(NAME, name), 1).stream().findFirst();
    }

    @Override
    public List<Party> search(String part, int limit) {
        return find(Filters.regex(NAME, Pattern.quote(part)), limit);
    }

    private List<Party> find(Bson filter, int limit) {
        return run("read the parties", all -> {
            FindIterable<Document> rows = all.find(filter).sort(Sorts.ascending(NAME)).limit(limit);
            return StreamSupport.stream(rows.spliterator(), false).map(MongoPartyStore::party).toList();
        });
    }

    private static Party party(Document row) {
        return new Party(UUID.fromString(row.getString(ID)), row.getString(NAME), UUID.fromString(row.getString(LEADER)),
                row.getList(MEMBERS, Document.class).stream()
                        .map(member -> new PartyMember(UUID.fromString(member.getString(PLAYER)), member.getString(NAME)))
                        .sorted(Comparator.comparing(PartyMember::name)).toList());
    }

    @Override
    public Map<UUID, UUID> returns(Collection<UUID> heirs) {
        return run("read the items to give back", all -> {
            Map<UUID, UUID> found = new HashMap<>();
            for (Document row : all.find(Filters.in(HEIR, heirs.stream().map(UUID::toString).toList()))) {
                found.put(UUID.fromString(row.getString(ID)), UUID.fromString(row.getString(HEIR)));
            }
            return found;
        });
    }

    // ---- changing --------------------------------------------------------

    @Override
    public PartyOutcome create(UUID id, String name, PartyMember leader) {
        return run("create the party", all -> {
            try {
                all.insertOne(new Document(ID, id.toString()).append(NAME, name).append(LEADER, leader.player().toString())
                        .append(MEMBERS, List.of(member(leader))));
                return PartyOutcome.DONE;
            } catch (MongoWriteException e) {
                requireDuplicate(e);
                return byPlayer(leader.player()).isPresent() ? PartyOutcome.IN_PARTY : PartyOutcome.NAME_TAKEN;
            }
        });
    }

    @Override
    public PartyOutcome rename(UUID id, UUID leader, String name) {
        return run("rename the party", all -> {
            try {
                return done(all.updateOne(led(id, leader), Updates.set(NAME, name)));
            } catch (MongoWriteException e) {
                requireDuplicate(e);
                return PartyOutcome.NAME_TAKEN;
            }
        });
    }

    @Override
    public PartyOutcome join(UUID id, PartyMember player, int maxMembers) {
        return run("add the member", all -> {
            Bson free = Filters.and(Filters.eq(ID, id.toString()), Filters.exists(NAME),
                    Filters.ne(MEMBER_PLAYER, player.player().toString()),
                    // The list has no such place yet, so there is room.
                    Filters.exists(MEMBERS + '.' + (maxMembers - 1), false));
            try {
                if (all.updateOne(free, Updates.push(MEMBERS, member(player))).getMatchedCount() > 0) {
                    return PartyOutcome.DONE;
                }
            } catch (MongoWriteException e) {
                requireDuplicate(e);
                return PartyOutcome.IN_PARTY;
            }
            if (byPlayer(player.player()).isPresent()) {
                return PartyOutcome.IN_PARTY;
            }
            return find(Filters.and(Filters.eq(ID, id.toString()), Filters.exists(NAME)), 1).isEmpty()
                    ? PartyOutcome.CHANGED : PartyOutcome.FULL;
        });
    }

    @Override
    public PartyOutcome leave(UUID id, UUID player) {
        return run("remove the member", all -> done(all.updateOne(Filters.and(Filters.eq(ID, id.toString()),
                        Filters.ne(LEADER, player.toString()), Filters.eq(MEMBER_PLAYER, player.toString())),
                Updates.pull(MEMBERS, new Document(PLAYER, player.toString())))));
    }

    @Override
    public PartyOutcome transfer(UUID id, UUID leader, UUID member) {
        return run("change the leader", all -> done(all.updateOne(
                Filters.and(led(id, leader), Filters.eq(MEMBER_PLAYER, member.toString())),
                Updates.set(LEADER, member.toString()))));
    }

    @Override
    public PartyOutcome disband(UUID id, UUID leader) {
        return run("disband the party", all -> done(all.updateOne(led(id, leader), Updates.combine(
                Updates.set(HEIR, leader.toString()), Updates.unset(NAME), Updates.unset(LEADER), Updates.unset(MEMBERS)))));
    }

    @Override
    public void updateName(PartyMember player) {
        run("save the player name", all -> all.updateOne(Filters.eq(MEMBER_PLAYER, player.player().toString()),
                Updates.set(MEMBERS + ".$." + NAME, player.name())));
    }

    @Override
    public void finishReturn(UUID id) {
        run("finish giving items back", all ->
                all.deleteOne(Filters.and(Filters.eq(ID, id.toString()), Filters.exists(HEIR))));
    }

    private static Document member(PartyMember member) {
        return new Document(PLAYER, member.player().toString()).append(NAME, member.name());
    }

    private static Bson led(UUID id, UUID leader) {
        return Filters.and(Filters.eq(ID, id.toString()), Filters.eq(LEADER, leader.toString()));
    }

    private static PartyOutcome done(UpdateResult result) {
        return result.getMatchedCount() == 0 ? PartyOutcome.CHANGED : PartyOutcome.DONE;
    }

    private static void requireDuplicate(MongoWriteException error) {
        if (error.getError().getCategory() != ErrorCategory.DUPLICATE_KEY) {
            throw error;
        }
    }

    private <T> T run(String task, Function<MongoCollection<Document>, T> work) {
        try {
            return work.apply(this.parties);
        } catch (MongoException e) {
            throw new PartyStoreException("Could not " + task + ": " + e.getMessage(), e);
        }
    }

    @Override
    public void close() {
        this.client.close();
    }
}
