package stellartome.core;

/** What the client can ask the server to do with the tome in the player's hand. Sent by ordinal. */
public enum TomeAction {
    /** Turn the tome into the book stored under the key. */
    MORPH,
    /** Take the book stored under the key out of the tome and give it to the player. */
    EXTRACT,
    /** Turn a turned tome back into the tome. */
    REVERT;

    public static TomeAction byId(int id) {
        return id >= 0 && id < values().length ? values()[id] : REVERT;
    }
}
