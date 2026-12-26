package io.github.mcbarbatos.mcparty.api;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * A party as it was when it was read.
 *
 * @param id      Its id, which never changes. The account {@code party} with this id owns its items.
 * @param name    Its unique name.
 * @param leader  The UUID of the leader, who is a member too.
 * @param members Every member, by name.
 */
public record Party(UUID id, String name, UUID leader, List<PartyMember> members) {

    /** Copies the members. */
    public Party {
        members = List.copyOf(members);
    }

    /**
     * Finds a member by their player name, upper or lower case.
     *
     * @param playerName The name.
     * @return The member, or empty.
     */
    public Optional<PartyMember> member(String playerName) {
        return this.members.stream().filter(member -> member.name().equalsIgnoreCase(playerName)).findFirst();
    }

    /**
     * Finds a member.
     *
     * @param player The player's UUID.
     * @return The member, or empty.
     */
    public Optional<PartyMember> member(UUID player) {
        return this.members.stream().filter(member -> member.player().equals(player)).findFirst();
    }
}
