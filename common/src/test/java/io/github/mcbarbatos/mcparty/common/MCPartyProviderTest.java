package io.github.mcbarbatos.mcparty.common;

import io.github.mcbarbatos.mcparty.api.Party;
import io.github.mcbarbatos.mcparty.api.PartyMember;
import io.github.mcbarbatos.mcparty.api.PartyServer;
import io.github.mcbarbatos.mcparty.api.PartyStorage;
import io.github.mcbarbatos.mcparty.api.PartyStore;
import io.github.mcbarbatos.mcparty.common.storage.PartyStores;
import io.github.mcengine.mclibs.api.account.Account;
import io.github.mcengine.mclibs.api.account.AccountInventories;
import io.github.mcengine.mclibs.api.agent.AgentTool;
import io.github.mcengine.mclibs.api.agent.ToolCaller;
import io.github.mcengine.mclibs.api.log.LogEntry;
import io.github.mcengine.mclibs.common.log.PluginLog;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.lang.reflect.Proxy;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.locks.LockSupport;
import java.util.function.BooleanSupplier;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MCPartyProviderTest {

    private static final UUID STEVE = UUID.randomUUID();
    private static final UUID ALEX = UUID.randomUUID();
    private static final UUID ZOE = UUID.randomUUID();

    @TempDir
    Path folder;

    private final Map<UUID, String> online = new HashMap<>(Map.of(STEVE, "Steve", ALEX, "Alex", ZOE, "Zoe"));
    private final List<String> events = new ArrayList<>();
    private final List<LogEntry> logged = new ArrayList<>();
    private final Set<PartyStorage> enabled = EnumSet.allOf(PartyStorage.class);
    /** What the inventories answer to a delete with an heir. */
    private CompletableFuture<Boolean> deleted = CompletableFuture.completedFuture(true);
    private PartyStore store;
    private MCPartyProvider provider;

    @BeforeEach
    void setUp() {
        this.store = PartyStores.sqlite(this.folder.resolve("test.db"));
        this.provider = provider(Optional.of(inventories()));
    }

    @AfterEach
    void tearDown() {
        this.store.close();
    }

    private MCPartyProvider provider(Optional<AccountInventories> inventories) {
        return new MCPartyProvider(this.store, new Server(), () -> inventories,
                new MCPartyProvider.Limits(2, Duration.ofMinutes(1)), Runnable::run, Logger.getAnonymousLogger(),
                PluginLog.to(this.logged::add));
    }

    private final class Server implements PartyServer {
        @Override
        public Optional<PartyMember> online(String name) {
            return online.entrySet().stream().filter(player -> player.getValue().equalsIgnoreCase(name))
                    .map(player -> new PartyMember(player.getKey(), player.getValue())).findFirst();
        }

        @Override
        public Optional<PartyMember> online(UUID player) {
            return Optional.ofNullable(online.get(player)).map(name -> new PartyMember(player, name));
        }

        @Override
        public void tell(UUID player, String message) {
            events.add(online.get(player) + " reads: " + message);
        }

        @Override
        public void closeMenu(UUID player) {
            events.add("closed for " + online.get(player));
        }

        @Override
        public boolean isStorageEnabled(PartyStorage storage) {
            return enabled.contains(storage);
        }

        @Override
        public CompletableFuture<Void> setStorageEnabled(PartyStorage storage, boolean on) {
            if (on) {
                enabled.add(storage);
            } else {
                enabled.remove(storage);
            }
            return CompletableFuture.completedFuture(null);
        }
    }

    private AccountInventories inventories() {
        return (AccountInventories) Proxy.newProxyInstance(getClass().getClassLoader(), new Class<?>[]{AccountInventories.class},
                (proxy, method, args) -> switch (method.getName()) {
                    case "setAccountName" -> {
                        this.events.add("named " + ((Account) args[0]).type() + " " + args[1]);
                        yield CompletableFuture.completedFuture(args[1]);
                    }
                    case "deleteAccount" -> {
                        this.events.add("items to " + this.online.get(args[1]));
                        yield this.deleted;
                    }
                    case "openInventory", "openEnderChest" -> {
                        this.events.add(method.getName() + " " + args[2]);
                        yield CompletableFuture.completedFuture(true);
                    }
                    default -> throw new AssertionError(method);
                });
    }

    private void partyOfSteveAndAlex() {
        this.provider.createParty(STEVE, "Red Team").join();
        this.provider.invitePlayer(STEVE, "alex").join();
        this.provider.acceptInvite(ALEX, "").join();
        this.events.clear();
    }

    private static void refused(String message, CompletableFuture<?> answer) {
        assertEquals(message, assertThrows(CompletionException.class, answer::join).getCause().getMessage());
    }

    @Test
    void makesANameThatFits() {
        Party party = this.provider.createParty(STEVE, "Red Team").join();
        assertEquals("red-team", party.name());
        assertEquals(List.of("named party red-team"), this.events);
        assertEquals(party, this.provider.partyByName("RED team").join().orElseThrow());
        refused("A name has only the letters a-z, the numbers 0-9 and single - between them", this.provider.createParty(ALEX, "red_team"));
        refused("Another party is called red-team.", this.provider.createParty(ALEX, "red-team"));
        refused("You are in a party already.", this.provider.createParty(STEVE, "blue"));
    }

    @Test
    void aPlayerJoinsOnlyWithAnInvite() {
        this.provider.createParty(STEVE, "red").join();
        refused("You have no open invite.", this.provider.acceptInvite(ALEX, ""));
        refused("Nobody is not online on this server.", this.provider.invitePlayer(STEVE, "Nobody"));
        this.provider.invitePlayer(STEVE, "ALEX").join();
        refused("Alex has your invite already.", this.provider.invitePlayer(STEVE, "Alex"));
        this.provider.invitePlayer(STEVE, "Zoe").join();
        refused("You have no open invite to blue.", this.provider.acceptInvite(ALEX, "blue"));
        assertEquals(2, this.provider.acceptInvite(ALEX, "Red").join().members().size());
        refused("The party red is full. It has room for 2 players.", this.provider.acceptInvite(ZOE, "red"));
        refused("Only the leader of the party can do that.", this.provider.invitePlayer(ALEX, "Zoe"));
    }

    @Test
    void anInviteEndsWithItsLeader() {
        this.provider.createParty(STEVE, "red").join();
        this.provider.invitePlayer(STEVE, "Alex").join();
        this.provider.disbandParty(STEVE).join();
        refused("You have no open invite to red.", this.provider.acceptInvite(ALEX, "red"));
    }

    @Test
    void onlyAMemberBecomesTheLeader() {
        partyOfSteveAndAlex();
        refused("Zoe is not a member of your party.", this.provider.transferLeader(STEVE, "Zoe"));
        refused("That is you. Name another member.", this.provider.transferLeader(STEVE, "Steve"));
        refused("Only the leader of the party can do that.", this.provider.transferLeader(ALEX, "Alex"));
        refused("You lead the party. Make another member the leader first, or disband it.", this.provider.leaveParty(STEVE));
        this.online.remove(ALEX);
        assertEquals(ALEX, this.provider.transferLeader(STEVE, "ALEX").join().player(), "also while offline");
        assertEquals(ALEX, this.provider.partyOf(STEVE).join().orElseThrow().leader());
        this.provider.leaveParty(STEVE).join();
        assertTrue(this.provider.partyOf(STEVE).join().isEmpty());
    }

    @Test
    void anOperatorRenamesAndDisbandsAnyPartyAndInvitesAreLogged() {
        partyOfSteveAndAlex();
        assertEquals(List.of("party.invited"), this.logged.stream().map(LogEntry::type).toList());
        String name = this.provider.partyOf(STEVE).join().orElseThrow().name();

        assertEquals("diggers", this.provider.renameAnyParty(name, "Diggers").join().name());
        this.provider.disbandAnyParty("diggers").join();

        assertTrue(this.provider.partyOf(ALEX).join().isEmpty());
        assertThrows(CompletionException.class, () -> this.provider.disbandAnyParty("diggers").join());
    }

    @Test
    void theAiTransfersForTheLeaderOnly() {
        partyOfSteveAndAlex();
        AgentTool tool = this.provider.agentTools("node").stream()
                .filter(found -> found.getName().equals("mcparty_transfer_leader")).findFirst().orElseThrow();
        assertTrue(tool.needsConfirmation());
        assertEquals("node.mcparty_transfer_leader", tool.getPermission());
        assertEquals("It did not work: Only the leader of the party can do that.",
                tool.execute(Map.of("player", "Alex"), ToolCaller.player(ALEX)).join());
        assertEquals("It did not work: Zoe is not a member of your party.",
                tool.execute(Map.of("player", "Zoe"), ToolCaller.player(STEVE)).join());
        assertEquals("It did not work: Only a player can use a party.", tool.execute(Map.of("player", "Alex"), ToolCaller.SERVER).join());
        assertEquals("Alex leads the party now.", tool.execute(Map.of("player", "alex"), ToolCaller.player(STEVE)).join());
    }

    @Test
    void aRemovedMemberLosesTheOpenItems() {
        partyOfSteveAndAlex();
        assertTrue(this.provider.openInventory(ALEX, 2).join());
        this.provider.closeItemsForStrangers();
        this.provider.kickMember(STEVE, "Alex").join();
        assertEquals(List.of("openInventory 2", "closed for Alex", "Alex reads: You were removed from the party red-team."), this.events);
        refused("You are in no party.", this.provider.openEnderChest(ALEX, 1));
    }

    @Test
    void aMemberRemovedOnAnotherServerLosesThemToo() {
        partyOfSteveAndAlex();
        this.provider.openEnderChest(ALEX, 1).join();
        this.store.leave(this.store.byPlayer(ALEX).orElseThrow().id(), ALEX);
        this.provider.closeItemsForStrangers();
        this.provider.closeItemsForStrangers();
        assertEquals(List.of("openEnderChest 1", "closed for Alex"), this.events);
    }

    @Test
    void theLeaderGetsTheItems() {
        partyOfSteveAndAlex();
        refused("Only the leader of the party can do that.", this.provider.disbandParty(ALEX));
        this.deleted = CompletableFuture.completedFuture(false);
        this.provider.disbandParty(STEVE).join();
        assertEquals(List.of("Alex reads: The party red-team was disbanded.", "named party null", "items to Steve"), this.events);
        assertFalse(this.store.returns(List.of(STEVE)).isEmpty(), "items wait in another realm");
        assertEquals("red-team", this.provider.createParty(ALEX, "red-team").join().name());

        this.deleted = CompletableFuture.failedFuture(new IllegalStateException("in use"));
        this.provider.giveBackItems(List.of(STEVE));
        this.deleted = CompletableFuture.completedFuture(true);
        // The failed try above may still be ending on its pool, and a party has one try at a time. So join until it worked.
        waitFor(() -> {
            this.provider.playerJoined(new PartyMember(STEVE, "Steve2")).join();
            return this.store.returns(List.of(STEVE)).isEmpty();
        });
    }

    /** The last step of giving back runs on a pool. */
    private static void waitFor(BooleanSupplier done) {
        for (int i = 0; i < 100 && !done.getAsBoolean(); i++) {
            LockSupport.parkNanos(20_000_000);
        }
        assertTrue(done.getAsBoolean());
    }

    @Test
    void eachStorageHasItsOwnSwitch() {
        partyOfSteveAndAlex();
        this.provider.setStorageEnabled(PartyStorage.INVENTORY, false).join();
        assertFalse(this.provider.isStorageEnabled(PartyStorage.INVENTORY));
        refused("Parties have no inventory on this server.", this.provider.openInventory(ALEX, 1));
        AgentTool tool = this.provider.agentTools("node").stream()
                .filter(found -> found.getName().equals("mcparty_open_items")).findFirst().orElseThrow();
        assertEquals("It did not work: Parties have no inventory on this server.",
                tool.execute(Map.of("kind", "inventory"), ToolCaller.player(ALEX)).join());
        assertTrue(this.provider.openEnderChest(ALEX, 1).join());
        assertEquals(List.of("openEnderChest 1"), this.events);
        this.provider.disbandParty(STEVE).join();
        assertTrue(this.events.contains("items to Steve"), "a switch never keeps items from the leader");
    }

    @Test
    void worksWithoutInventories() {
        MCPartyProvider alone = provider(Optional.empty());
        alone.createParty(STEVE, "red").join();
        refused("Plugin MCRealm or MCMultiverse isn't installed.", alone.openInventory(STEVE, 1));
        alone.disbandParty(STEVE).join();
        assertEquals(1, this.store.returns(List.of(STEVE)).size(), "another server may have the items");
    }
}
