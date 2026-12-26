package io.github.mcbarbatos.mcparty.api;

/** What a party can own. The server switches each on by itself, and both are off at first. */
public enum PartyStorage {

    /** Pages of items that all members share. */
    INVENTORY("inventory"),

    /** An ender chest that all members share. */
    ENDERCHEST("enderchest");

    private final String key;

    PartyStorage(String key) {
        this.key = key;
    }

    /** {@return the name in commands and settings} */
    public String key() {
        return this.key;
    }
}
