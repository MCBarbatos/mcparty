package io.github.mcbarbatos.mcparty.common;

import java.time.Duration;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.LongSupplier;

/** The open invites. They are in the memory of this server, because a player is invited where they are. */
final class PartyInvites {

    /**
     * An invite.
     *
     * @param party  The party.
     * @param leader Who invited.
     */
    record Invite(UUID party, UUID leader) {
    }

    private record Key(UUID player, Invite invite) {
    }

    private final long lifeNanos;
    private final LongSupplier clock;
    private final ConcurrentHashMap<Key, Long> made = new ConcurrentHashMap<>();

    PartyInvites(Duration life, LongSupplier clock) {
        this.lifeNanos = life.toNanos();
        this.clock = clock;
    }

    /** {@return whether the invite is new; an open one is not sent again} */
    boolean add(UUID player, Invite invite) {
        long now = this.clock.getAsLong();
        this.made.values().removeIf(at -> now - at >= this.lifeNanos);
        return this.made.putIfAbsent(new Key(player, invite), now) == null;
    }

    /** {@return the open invites of a player} */
    List<Invite> of(UUID player) {
        long now = this.clock.getAsLong();
        return this.made.entrySet().stream()
                .filter(entry -> entry.getKey().player().equals(player) && now - entry.getValue() < this.lifeNanos)
                .map(entry -> entry.getKey().invite()).toList();
    }

    /** Forgets every invite of a player. */
    void forget(UUID player) {
        this.made.keySet().removeIf(key -> key.player().equals(player));
    }
}
