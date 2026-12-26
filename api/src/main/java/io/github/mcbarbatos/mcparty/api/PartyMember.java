package io.github.mcbarbatos.mcparty.api;

import java.util.UUID;

/**
 * A player in a party.
 *
 * @param player The player's UUID.
 * @param name   The name they last joined with.
 */
public record PartyMember(UUID player, String name) {
}
