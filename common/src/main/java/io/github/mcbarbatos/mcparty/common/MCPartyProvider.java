package io.github.mcbarbatos.mcparty.common;

import io.github.mcbarbatos.mcparty.api.Party;
import io.github.mcbarbatos.mcparty.api.PartyMember;
import io.github.mcbarbatos.mcparty.api.PartyServer;
import io.github.mcbarbatos.mcparty.api.PartyStorage;
import io.github.mcbarbatos.mcparty.api.PartyStore;
import io.github.mcbarbatos.mcparty.common.agent.PartyTools;
import io.github.mcengine.mclibs.api.account.AccountInventories;
import io.github.mcengine.mclibs.api.agent.AgentTool;
import io.github.mcengine.mclibs.common.log.PluginLog;

import java.time.Duration;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;
import java.util.function.Supplier;
import java.util.logging.Logger;

/**
 * The whole API of MCParty. Another plugin takes it from Bukkit's services manager. Every future runs off the
 * game threads. One that a rule refuses fails with a {@link PartyException}, and a wrong name with an
 * {@link IllegalArgumentException}; both messages are written for the player.
 */
public final class MCPartyProvider {

    /** What a person is told who asks for the items of a party while nothing keeps them. */
    public static final String ITEMS_PLUGIN_MISSING = "Plugin MCRealm or MCMultiverse isn't installed.";

    private final PartyServer server;
    private final PartyService parties;
    private final PartyItems items;

    /**
     * What a party may be.
     *
     * @param maxMembers How many members a party may have, the leader included.
     * @param inviteLife How long an invite is open.
     */
    public record Limits(int maxMembers, Duration inviteLife) {
    }

    /**
     * For MCParty itself. Other plugins take the provider that is registered.
     *
     * @param store       Keeps the parties.
     * @param server      The game server.
     * @param inventories Finds what keeps the items, when MCMultiverse or MCRealm runs.
     * @param limits      The limits of a party.
     * @param executor    Runs work that waits.
     * @param logger      The logger of the plugin.
     * @param log         Gets what the storage does not see, such as an invite.
     */
    public MCPartyProvider(PartyStore store, PartyServer server, Supplier<Optional<AccountInventories>> inventories,
                           Limits limits, Executor executor, Logger logger, PluginLog log) {
        this.server = server;
        this.items = new PartyItems(inventories, store, server, logger);
        this.parties = new PartyService(store, server, new PartyInvites(limits.inviteLife(), System::nanoTime), this.items,
                limits.maxMembers(), executor, log);
    }

    // ---- reading ---------------------------------------------------------

    /**
     * Finds the party of a player, who may be offline.
     *
     * @param player The player's UUID.
     * @return The party, or empty.
     */
    public CompletableFuture<Optional<Party>> partyOf(UUID player) {
        return this.parties.byPlayer(player);
    }

    /**
     * Finds a party by its unique name.
     *
     * @param name The name as a person typed it.
     * @return The party, or empty.
     */
    public CompletableFuture<Optional<Party>> partyByName(String name) {
        return this.parties.byName(name);
    }

    /**
     * Searches parties by a part of their name.
     *
     * @param text  The part; empty finds every party.
     * @param limit The most results, 1 to 100.
     * @return The parties, by name.
     */
    public CompletableFuture<List<Party>> searchParties(String text, int limit) {
        return this.parties.search(text, limit);
    }

    // ---- members ---------------------------------------------------------

    /**
     * Creates a party.
     *
     * @param leader The online player who leads it and is in no party.
     * @param name   The unique name: a-z, 0-9 and -, up to 32 characters. Upper case and spaces are changed to fit.
     * @return The party.
     */
    public CompletableFuture<Party> createParty(UUID leader, String name) {
        return this.parties.create(leader, name);
    }

    /**
     * Gives the party of a leader another name.
     *
     * @param leader The leader.
     * @param name   The unique name.
     * @return The party.
     */
    public CompletableFuture<Party> renameParty(UUID leader, String name) {
        return this.parties.rename(leader, name);
    }

    /**
     * Invites a player who is online on this server. They get a message.
     *
     * @param leader     The leader.
     * @param playerName The name of the player.
     * @return The player.
     */
    public CompletableFuture<PartyMember> invitePlayer(UUID leader, String playerName) {
        return this.parties.invite(leader, playerName);
    }

    /**
     * Takes an open invite.
     *
     * @param player    The invited player.
     * @param partyName The party; may be empty when there is one invite.
     * @return The party they are in now.
     */
    public CompletableFuture<Party> acceptInvite(UUID player, String partyName) {
        return this.parties.accept(player, partyName);
    }

    /**
     * Takes a player out of their party. Its leader cannot leave.
     *
     * @param player The player.
     * @return The party they left.
     */
    public CompletableFuture<Party> leaveParty(UUID player) {
        return this.parties.leave(player);
    }

    /**
     * Removes a member, who may be offline.
     *
     * @param leader     The leader.
     * @param playerName The name of the member.
     * @return The removed member.
     */
    public CompletableFuture<PartyMember> kickMember(UUID leader, String playerName) {
        return this.parties.kick(leader, playerName);
    }

    /**
     * Makes a member the leader. Only a member of the party can become it; they may be offline.
     *
     * @param leader     The leader now, who stays a member.
     * @param playerName The name of the member.
     * @return The new leader.
     */
    public CompletableFuture<PartyMember> transferLeader(UUID leader, String playerName) {
        return this.parties.transfer(leader, playerName);
    }

    /**
     * Deletes a party. Its name is free at once. The items go into the inventory of the leader, then into their
     * ender chest, and the rest drops where they stand. Items the leader cannot get now, such as those of another
     * realm, wait until they can.
     *
     * @param leader The leader.
     * @return The party as it was.
     */
    public CompletableFuture<Party> disbandParty(UUID leader) {
        return this.parties.disband(leader);
    }

    // ---- for operators ---------------------------------------------------

    /**
     * Gives any party another name. Check first that the caller is an operator.
     *
     * @param partyName The party.
     * @param newName   The new unique name.
     * @return The party.
     */
    public CompletableFuture<Party> renameAnyParty(String partyName, String newName) {
        return this.parties.renameAny(partyName, newName);
    }

    /**
     * Deletes any party as {@link #disbandParty} does: its leader gets the items. Check first that the caller is an operator.
     *
     * @param partyName The party.
     * @return The party as it was.
     */
    public CompletableFuture<Party> disbandAnyParty(String partyName) {
        return this.parties.disbandAny(partyName);
    }

    // ---- items -----------------------------------------------------------

    /**
     * Reports whether a plugin that keeps the items of parties runs now.
     *
     * @return True when MCMultiverse or MCRealm runs.
     */
    public boolean areItemsAvailable() {
        return this.items.available();
    }

    /**
     * Reports whether parties own an inventory or an ender chest.
     *
     * @param storage Which of the two.
     * @return True when the server switched it on. Both are off at first.
     */
    public boolean isStorageEnabled(PartyStorage storage) {
        return this.server.isStorageEnabled(storage);
    }

    /**
     * Switches the inventory or the ender chest of every party on or off. It counts at once on this server, and after
     * a restart on others that share its settings. No item is deleted. Call it on the server thread.
     *
     * @param storage Which of the two.
     * @param enabled Whether parties have it.
     * @return Completes when it is saved.
     */
    public CompletableFuture<Void> setStorageEnabled(PartyStorage storage, boolean enabled) {
        return this.server.setStorageEnabled(storage, enabled);
    }

    /**
     * Shows a player an inventory page of their party. Needs MCMultiverse or MCRealm, and fails when it is switched off.
     *
     * @param player The online player.
     * @param page   The page, from 1.
     * @return True when it opened; otherwise the player was told why.
     */
    public CompletableFuture<Boolean> openInventory(UUID player, int page) {
        return this.parties.open(player, PartyStorage.INVENTORY, page);
    }

    /**
     * Shows a player an ender chest page of their party. Needs MCMultiverse or MCRealm, and fails when it is switched off.
     *
     * @param player The online player.
     * @param page   The page, from 1.
     * @return True when it opened; otherwise the player was told why.
     */
    public CompletableFuture<Boolean> openEnderChest(UUID player, int page) {
        return this.parties.open(player, PartyStorage.ENDERCHEST, page);
    }

    // ---- for MCParty itself ----------------------------------------------

    /**
     * Learns the name of a player who joined, and gives them items that wait for them.
     *
     * @param player The player.
     * @return Completes when it is stored.
     */
    public CompletableFuture<Void> playerJoined(PartyMember player) {
        return this.parties.joined(player);
    }

    /**
     * Gives waiting items to these players. It blocks.
     *
     * @param players The online players.
     */
    public void giveBackItems(Collection<UUID> players) {
        this.items.giveBack(players);
    }

    /** Closes the items of a party for players who are no member any more. It blocks. */
    public void closeItemsForStrangers() {
        this.items.closeForStrangers();
    }

    /**
     * Lists the AI tools.
     *
     * @param permission What each permission node starts with.
     * @return The tools.
     */
    public List<AgentTool> agentTools(String permission) {
        return new PartyTools(this, permission).all();
    }
}
