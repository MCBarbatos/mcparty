package io.github.mcbarbatos.mcparty.api;

import java.util.Optional;
import java.util.UUID;

/** What the parties need of the game server. Every method may run on any thread. */
public interface PartyServer {

    /**
     * @param name A player name, upper or lower case.
     * @return The player when they are online on this server.
     */
    Optional<PartyMember> online(String name);

    /**
     * @param player A player's UUID.
     * @return The player when they are online on this server.
     */
    Optional<PartyMember> online(UUID player);

    /**
     * Sends a chat message; does nothing when the player is not online here.
     *
     * @param player  Who reads it.
     * @param message The text.
     */
    void tell(UUID player, String message);

    /**
     * Closes the menu a player looks at; does nothing when the player is not online here.
     *
     * @param player The player.
     */
    void closeMenu(UUID player);
}
