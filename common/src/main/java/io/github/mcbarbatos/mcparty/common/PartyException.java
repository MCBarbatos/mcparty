package io.github.mcbarbatos.mcparty.common;

/** A party refused something. The message is written for the player. */
public final class PartyException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    /**
     * @param message Why, for the player.
     */
    public PartyException(String message) {
        super(message, null, false, false);
    }
}
