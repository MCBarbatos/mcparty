package io.github.mcbarbatos.mcparty.common.storage;

/** The storage of the parties failed. */
public final class PartyStoreException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    /**
     * @param message What did not work.
     * @param cause   Why.
     */
    public PartyStoreException(String message, Throwable cause) {
        super(message, cause);
    }
}
