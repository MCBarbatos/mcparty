package io.github.mcbarbatos.mcparty.common;

import io.github.mcbarbatos.mcparty.api.PartyMember;
import io.github.mcbarbatos.mcparty.api.PartyOutcome;
import io.github.mcengine.mclibs.common.log.LogDraft;

import java.util.Locale;
import java.util.UUID;

/** Says what a change of a party writes to the log. */
public final class PartyLogEntries {

    private PartyLogEntries() {
    }

    /**
     * Describes a call of the storage.
     *
     * @param method    The function of the storage.
     * @param arguments What it was called with.
     * @param answer    What it answered; null when it answered nothing or failed.
     * @return What changed, or null when the call only reads.
     */
    public static LogDraft describe(String method, Object[] arguments, Object answer) {
        return switch (method) {
            case "create" -> of("party.created", arguments, answer).with("name", arguments[1])
                    .player(((PartyMember) arguments[2]).player());
            case "rename" -> of("party.renamed", arguments, answer).with("name", arguments[2]);
            case "join" -> of("party.joined", arguments, answer).player(((PartyMember) arguments[1]).player());
            // The actor of the entry says whether the player left or was removed.
            case "leave" -> of("party.left", arguments, answer).player((UUID) arguments[1]);
            case "transfer" -> of("party.leader_changed", arguments, answer).player((UUID) arguments[2]).with("before", arguments[1]);
            case "disband" -> of("party.disbanded", arguments, answer);
            case "finishReturn" -> of("party.items_returned", arguments, answer);
            default -> null;
        };
    }

    /** An invite is only in memory, so no call of the storage shows it. */
    static LogDraft invited(UUID party, UUID guest) {
        return LogDraft.activity("party.invited").player(guest).with("party", party);
    }

    private static LogDraft of(String type, Object[] arguments, Object answer) {
        return LogDraft.audit(type).with("party", arguments[0])
                .with("result", answer == null || answer == PartyOutcome.DONE ? null : answer.toString().toLowerCase(Locale.ROOT));
    }
}
