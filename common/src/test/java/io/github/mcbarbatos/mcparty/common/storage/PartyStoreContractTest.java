package io.github.mcbarbatos.mcparty.common.storage;

import io.github.mcbarbatos.mcparty.api.Party;
import io.github.mcbarbatos.mcparty.api.PartyMember;
import io.github.mcbarbatos.mcparty.api.PartyOutcome;
import io.github.mcbarbatos.mcparty.api.PartyStore;
import org.junit.jupiter.api.DynamicTest;
import org.junit.jupiter.api.TestFactory;
import org.junit.jupiter.api.io.TempDir;

import java.net.URI;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Supplier;
import java.util.stream.IntStream;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Every storage keeps the same promises. SQLite always runs. The others run when their address is set:
 * MCPARTY_TEST_MYSQL, MCPARTY_TEST_MARIADB and MCPARTY_TEST_POSTGRES as {@code db://user:password@host:port/database},
 * MCPARTY_TEST_MONGO as a connection string, MCPARTY_TEST_CENTRAL as {@code http://key@host:port}.
 */
class PartyStoreContractTest {

    private static final int ROOM = 3;

    @TempDir
    Path folder;

    private final PartyMember steve = player("Steve");
    private final PartyMember alex = player("alex");
    private final UUID id = UUID.randomUUID();
    /** Not the same in each run, because a server keeps its tables. */
    private final String name = "p" + UUID.randomUUID().toString().substring(0, 8);

    private static PartyMember player(String name) {
        return new PartyMember(UUID.randomUUID(), name);
    }

    @TestFactory
    Stream<DynamicTest> everyStorage() {
        Map<String, Supplier<PartyStore>> stores = new LinkedHashMap<>();
        stores.put("SQLite", () -> PartyStores.sqlite(this.folder.resolve(UUID.randomUUID() + ".db")));
        add(stores, "MCPARTY_TEST_MYSQL", address -> PartyStores.mysql(server(address)));
        add(stores, "MCPARTY_TEST_MARIADB", address -> PartyStores.mysql(server(address)));
        add(stores, "MCPARTY_TEST_POSTGRES", address -> PartyStores.postgresql(server(address)));
        add(stores, "MCPARTY_TEST_MONGO", address -> PartyStores.mongodb(address, "mcparty_test"));
        add(stores, "MCPARTY_TEST_CENTRAL", address -> {
            URI uri = URI.create(address);
            return PartyStores.central("http://" + uri.getHost() + ':' + uri.getPort(), uri.getUserInfo(), Duration.ofSeconds(10));
        });
        Map<String, Consumer<PartyStore>> promises = new LinkedHashMap<>();
        promises.put("reads and searches", store -> new PartyStoreContractTest().readsAndSearches(store));
        promises.put("keeps names and players unique", store -> new PartyStoreContractTest().keepsUnique(store));
        promises.put("adds and removes members", store -> new PartyStoreContractTest().members(store));
        promises.put("leads by a member only", store -> new PartyStoreContractTest().leader(store));
        promises.put("disbands", store -> new PartyStoreContractTest().disbands(store));
        promises.put("never holds too many", store -> new PartyStoreContractTest().race(store));
        return stores.entrySet().stream().flatMap(kind -> promises.entrySet().stream().map(promise ->
                DynamicTest.dynamicTest(kind.getKey() + " " + promise.getKey(), () -> {
                    try (PartyStore store = kind.getValue().get()) {
                        promise.getValue().accept(store);
                    }
                })));
    }

    private static void add(Map<String, Supplier<PartyStore>> stores, String variable, Function<String, PartyStore> open) {
        String address = System.getenv(variable);
        if (address != null) {
            stores.put(variable, () -> open.apply(address));
        }
    }

    private static PartyStores.Server server(String address) {
        URI uri = URI.create(address);
        String[] login = uri.getUserInfo().split(":", 2);
        return new PartyStores.Server(uri.getHost(), uri.getPort(), uri.getPath().substring(1), login[0], login[1], false);
    }

    private void readsAndSearches(PartyStore store) {
        assertTrue(store.byPlayer(this.steve.player()).isEmpty());
        assertTrue(store.byName(this.name).isEmpty());
        assertEquals(PartyOutcome.DONE, store.create(this.id, this.name, this.steve));
        assertEquals(PartyOutcome.DONE, store.create(UUID.randomUUID(), this.name + "-b", this.alex));
        Party party = new Party(this.id, this.name, this.steve.player(), List.of(this.steve));
        assertEquals(party, store.byPlayer(this.steve.player()).orElseThrow());
        assertEquals(party, store.byName(this.name).orElseThrow());
        assertEquals(List.of(this.name, this.name + "-b"), store.search(this.name.substring(1), 9).stream().map(Party::name).toList());
        assertEquals(List.of(party), store.search(this.name, 1));
        assertEquals(List.of(), store.search(this.name + "%", 9));
        assertEquals(List.of(), store.search(this.name.replace('p', '_'), 9));
        store.updateName(new PartyMember(this.steve.player(), "Stéve"));
        assertEquals("Stéve", store.byName(this.name).orElseThrow().members().getFirst().name());
        store.updateName(player("nobody"));
    }

    private void keepsUnique(PartyStore store) {
        store.create(this.id, this.name, this.steve);
        assertEquals(PartyOutcome.NAME_TAKEN, store.create(UUID.randomUUID(), this.name, this.alex));
        assertTrue(store.byPlayer(this.alex.player()).isEmpty());
        assertEquals(PartyOutcome.IN_PARTY, store.create(UUID.randomUUID(), this.name + "-x", this.steve));
        assertTrue(store.byName(this.name + "-x").isEmpty());
        UUID other = UUID.randomUUID();
        store.create(other, this.name + "-b", this.alex);
        assertEquals(PartyOutcome.NAME_TAKEN, store.rename(other, this.alex.player(), this.name));
        assertEquals(PartyOutcome.CHANGED, store.rename(other, this.steve.player(), this.name + "-c"));
        assertEquals(PartyOutcome.DONE, store.rename(other, this.alex.player(), this.name + "-c"));
        assertEquals(PartyOutcome.DONE, store.rename(other, this.alex.player(), this.name + "-c"));
        assertEquals(other, store.byName(this.name + "-c").orElseThrow().id());
        assertEquals(PartyOutcome.IN_PARTY, store.join(this.id, this.alex, ROOM));
    }

    private void members(PartyStore store) {
        store.create(this.id, this.name, this.steve);
        assertEquals(PartyOutcome.CHANGED, store.join(UUID.randomUUID(), this.alex, ROOM));
        assertEquals(PartyOutcome.DONE, store.join(this.id, this.alex, ROOM));
        assertEquals(PartyOutcome.IN_PARTY, store.join(this.id, this.alex, ROOM));
        assertEquals(PartyOutcome.DONE, store.join(this.id, player("Zoe"), ROOM));
        assertEquals(PartyOutcome.FULL, store.join(this.id, player("Max"), ROOM));
        assertEquals(ROOM, store.byName(this.name).orElseThrow().members().size());
        assertEquals(PartyOutcome.CHANGED, store.leave(this.id, this.steve.player()), "the leader stays");
        assertEquals(PartyOutcome.CHANGED, store.leave(this.id, UUID.randomUUID()));
        assertEquals(PartyOutcome.DONE, store.leave(this.id, this.alex.player()));
        assertTrue(store.byPlayer(this.alex.player()).isEmpty());
        assertEquals(ROOM - 1, store.byName(this.name).orElseThrow().members().size());
    }

    private void leader(PartyStore store) {
        store.create(this.id, this.name, this.steve);
        assertEquals(PartyOutcome.CHANGED, store.transfer(this.id, this.steve.player(), this.alex.player()), "not a member");
        store.join(this.id, this.alex, ROOM);
        assertEquals(PartyOutcome.CHANGED, store.transfer(this.id, this.alex.player(), this.alex.player()), "not the leader");
        assertEquals(PartyOutcome.DONE, store.transfer(this.id, this.steve.player(), this.alex.player()));
        assertEquals(this.alex.player(), store.byName(this.name).orElseThrow().leader());
        assertEquals(PartyOutcome.DONE, store.leave(this.id, this.steve.player()));
    }

    private void disbands(PartyStore store) {
        store.create(this.id, this.name, this.steve);
        store.join(this.id, this.alex, ROOM);
        assertEquals(PartyOutcome.CHANGED, store.disband(this.id, this.alex.player()));
        assertEquals(Map.of(), store.returns(List.of(this.steve.player())));
        assertEquals(PartyOutcome.DONE, store.disband(this.id, this.steve.player()));
        assertEquals(PartyOutcome.CHANGED, store.disband(this.id, this.steve.player()));
        assertEquals(PartyOutcome.CHANGED, store.join(this.id, this.alex, ROOM));
        assertTrue(store.byName(this.name).isEmpty());
        assertEquals(List.of(), store.search(this.name, 9));
        assertTrue(store.byPlayer(this.alex.player()).isEmpty());
        assertEquals(PartyOutcome.DONE, store.create(UUID.randomUUID(), this.name, this.alex), "the name is free");
        assertEquals(Map.of(), store.returns(List.of()));
        assertEquals(Map.of(this.id, this.steve.player()), store.returns(List.of(this.alex.player(), this.steve.player())));
        store.finishReturn(this.id);
        assertEquals(Map.of(), store.returns(List.of(this.steve.player())));
    }

    private void race(PartyStore store) {
        store.create(this.id, this.name, this.steve);
        List<PartyOutcome> outcomes = new ArrayList<>(IntStream.range(0, 12).parallel()
                .mapToObj(i -> store.join(this.id, player("p" + i), ROOM)).toList());
        assertEquals(ROOM - 1, outcomes.stream().filter(PartyOutcome.DONE::equals).count(), outcomes::toString);
        assertEquals(ROOM, store.byName(this.name).orElseThrow().members().size());
    }
}
