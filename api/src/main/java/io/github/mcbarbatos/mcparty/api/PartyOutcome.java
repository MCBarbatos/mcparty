package io.github.mcbarbatos.mcparty.api;

/** What the storage did with a change. Anything but {@link #DONE} changed nothing. */
public enum PartyOutcome {
    /** The change is stored. */
    DONE,
    /** Another party has the name. */
    NAME_TAKEN,
    /** The player is in a party already. */
    IN_PARTY,
    /** The party has no free place. */
    FULL,
    /** The party, its leader or its members are not what the change needs, for example because the party is gone. */
    CHANGED
}
