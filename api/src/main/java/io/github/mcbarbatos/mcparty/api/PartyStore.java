package io.github.mcbarbatos.mcparty.api;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * Keeps the parties. Every method blocks, so none may run on a game thread. Each change is atomic, also when
 * several servers share the storage. A method throws a {@link RuntimeException} when the storage fails.
 */
public interface PartyStore extends AutoCloseable {

    /**
     * @param player A player's UUID.
     * @return The party they are in, or empty.
     */
    Optional<Party> byPlayer(UUID player);

    /**
     * @param name A stored party name.
     * @return The party, or empty.
     */
    Optional<Party> byName(String name);

    /**
     * @param part  A part of a stored name; empty finds every party.
     * @param limit The most results.
     * @return The parties, by name.
     */
    List<Party> search(String part, int limit);

    /**
     * Creates a party with its leader as the only member.
     *
     * @param id     The new id.
     * @param name   The unique name.
     * @param leader The leader.
     * @return {@code DONE}, {@code NAME_TAKEN} or {@code IN_PARTY}.
     */
    PartyOutcome create(UUID id, String name, PartyMember leader);

    /**
     * Gives a party another name.
     *
     * @param id     The party.
     * @param leader Who must be its leader.
     * @param name   The new unique name.
     * @return {@code DONE}, {@code NAME_TAKEN} or {@code CHANGED}.
     */
    PartyOutcome rename(UUID id, UUID leader, String name);

    /**
     * Adds a member.
     *
     * @param id         The party.
     * @param player     The new member.
     * @param maxMembers How many members the party may have, the leader included.
     * @return {@code DONE}, {@code IN_PARTY}, {@code FULL} or {@code CHANGED}.
     */
    PartyOutcome join(UUID id, PartyMember player, int maxMembers);

    /**
     * Takes a member out.
     *
     * @param id     The party.
     * @param player The member, not its leader.
     * @return {@code DONE} or {@code CHANGED}.
     */
    PartyOutcome leave(UUID id, UUID player);

    /**
     * Makes a member the leader.
     *
     * @param id     The party.
     * @param leader Who must be the leader now.
     * @param member The member who becomes it.
     * @return {@code DONE} or {@code CHANGED}.
     */
    PartyOutcome transfer(UUID id, UUID leader, UUID member);

    /**
     * Deletes a party, so its name is free, and remembers who gets its items.
     *
     * @param id     The party.
     * @param leader Who must be its leader, and gets the items.
     * @return {@code DONE} or {@code CHANGED}.
     */
    PartyOutcome disband(UUID id, UUID leader);

    /**
     * Remembers the name a player joined with, when they are in a party.
     *
     * @param player The player.
     */
    void updateName(PartyMember player);

    /**
     * Lists the disbanded parties whose items are not all given back.
     *
     * @param heirs The players to look for.
     * @return The heir by party id.
     */
    Map<UUID, UUID> returns(Collection<UUID> heirs);

    /**
     * Forgets a disbanded party, because its heir has every item.
     *
     * @param id The party.
     */
    void finishReturn(UUID id);

    @Override
    void close();
}
