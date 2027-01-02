package io.github.mcbarbatos.mcparty.common;

import io.github.mcbarbatos.mcparty.api.Party;
import io.github.mcbarbatos.mcparty.api.PartyMember;

import java.util.stream.Collectors;

/** What a player, or the AI, reads after something worked. */
public final class PartyText {

    private PartyText() {
    }

    /**
     * @param party A party.
     * @return Its name, leader and members on one line.
     */
    public static String describe(Party party) {
        return party.name() + ": leader " + party.member(party.leader()).map(PartyMember::name).orElse("unknown") + ", "
                + party.members().size() + (party.members().size() == 1 ? " member: " : " members: ")
                + party.members().stream().map(PartyMember::name).collect(Collectors.joining(", "));
    }

    /**
     * @param party The new party.
     * @return The answer.
     */
    public static String created(Party party) {
        return "You lead the party " + party.name() + " now. Invite players with /party invite.";
    }

    /**
     * @param party The renamed party.
     * @return The answer.
     */
    public static String renamed(Party party) {
        return "Your party is now called " + party.name() + ".";
    }

    /**
     * @param party A party that an operator renamed.
     * @return The answer.
     */
    public static String renamedAny(Party party) {
        return "The party is called " + party.name() + " now.";
    }

    /**
     * @param party A party that an operator disbanded.
     * @return The answer.
     */
    public static String disbandedAny(Party party) {
        return "The party " + party.name() + " is disbanded. Its leader gets the items that were in it.";
    }

    /**
     * @param player The invited player.
     * @return The answer.
     */
    public static String invited(PartyMember player) {
        return player.name() + " got your invite.";
    }

    /**
     * @param party The party that was joined.
     * @return The answer.
     */
    public static String accepted(Party party) {
        return "You joined the party " + party.name() + ".";
    }

    /**
     * @param party The party that was left.
     * @return The answer.
     */
    public static String left(Party party) {
        return "You left the party " + party.name() + ".";
    }

    /**
     * @param member The removed member.
     * @return The answer.
     */
    public static String kicked(PartyMember member) {
        return member.name() + " is out of the party.";
    }

    /**
     * @param member The new leader.
     * @return The answer.
     */
    public static String transferred(PartyMember member) {
        return member.name() + " leads the party now.";
    }

    /**
     * @param party The disbanded party.
     * @return The answer.
     */
    public static String disbanded(Party party) {
        return "The party " + party.name() + " is disbanded. You get the items that were in it.";
    }
}
