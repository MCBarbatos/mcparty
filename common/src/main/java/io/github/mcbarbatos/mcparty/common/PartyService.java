package io.github.mcbarbatos.mcparty.common;

import io.github.mcbarbatos.mcparty.api.Party;
import io.github.mcbarbatos.mcparty.api.PartyMember;
import io.github.mcbarbatos.mcparty.api.PartyOutcome;
import io.github.mcbarbatos.mcparty.api.PartyServer;
import io.github.mcbarbatos.mcparty.api.PartyStorage;
import io.github.mcbarbatos.mcparty.api.PartyStore;
import io.github.mcengine.mclibs.api.account.AccountNames;
import io.github.mcengine.mclibs.common.log.PluginLog;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;
import java.util.function.Supplier;

/** The rules of a party. Each method runs its work on the executor and fails with a {@link PartyException} when a rule refuses it. */
final class PartyService {

    private static final String TYPE = "party";
    private static final int MAX_FOUND = 100;

    private final PartyStore store;
    private final PartyServer server;
    private final PartyInvites invites;
    private final PartyItems items;
    private final int maxMembers;
    private final Executor executor;
    private final PluginLog log;

    PartyService(PartyStore store, PartyServer server, PartyInvites invites, PartyItems items, int maxMembers, Executor executor,
                 PluginLog log) {
        this.store = store;
        this.server = server;
        this.invites = invites;
        this.items = items;
        this.maxMembers = maxMembers;
        this.executor = executor;
        this.log = log;
    }

    private <T> CompletableFuture<T> run(Supplier<T> work) {
        return CompletableFuture.supplyAsync(work, this.executor);
    }

    // ---- reading ---------------------------------------------------------

    CompletableFuture<Optional<Party>> byPlayer(UUID player) {
        return run(() -> this.store.byPlayer(player));
    }

    CompletableFuture<Optional<Party>> byName(String name) {
        return run(() -> this.store.byName(AccountNames.of(TYPE, name)));
    }

    CompletableFuture<List<Party>> search(String text, int limit) {
        return run(() -> this.store.search(AccountNames.searchable(TYPE, text), Math.clamp(limit, 1, MAX_FOUND)));
    }

    // ---- changing --------------------------------------------------------

    CompletableFuture<Party> create(UUID leader, String text) {
        return run(() -> {
            String name = AccountNames.of(TYPE, text);
            PartyMember first = online(leader);
            UUID id = UUID.randomUUID();
            require(this.store.create(id, name, first), name);
            this.invites.forget(leader);
            this.items.name(id, name);
            return new Party(id, name, leader, List.of(first));
        });
    }

    CompletableFuture<Party> rename(UUID leader, String text) {
        return run(() -> {
            String name = AccountNames.of(TYPE, text);
            return rename(led(leader), name, leader);
        });
    }

    CompletableFuture<Party> renameAny(String current, String text) {
        return run(() -> {
            String name = AccountNames.of(TYPE, text);
            return rename(named(current), name, null);
        });
    }

    /** @param silent Who needs no message, null to tell every member. */
    private Party rename(Party party, String name, UUID silent) {
        require(this.store.rename(party.id(), party.leader(), name), name);
        this.items.name(party.id(), name);
        tellOthers(party, silent, "Your party is now called " + name + ".");
        return new Party(party.id(), name, party.leader(), party.members());
    }

    CompletableFuture<PartyMember> invite(UUID leader, String playerName) {
        return run(() -> {
            Party party = led(leader);
            PartyMember guest = this.server.online(playerName)
                    .orElseThrow(() -> new PartyException(playerName + " is not online on this server."));
            if (party.member(guest.player()).isPresent()) {
                throw new PartyException(guest.name() + " is in your party already.");
            }
            if (party.members().size() >= this.maxMembers) {
                throw new PartyException(full(party.name()));
            }
            if (!this.invites.add(guest.player(), new PartyInvites.Invite(party.id(), leader))) {
                throw new PartyException(guest.name() + " has your invite already.");
            }
            this.log.record(PartyLogEntries.invited(party.id(), guest.player()));
            this.server.tell(guest.player(), name(party, leader) + " invites you to the party " + party.name()
                    + ". Join with /party accept " + party.name());
            return guest;
        });
    }

    CompletableFuture<Party> accept(UUID player, String partyName) {
        return run(() -> {
            PartyMember guest = online(player);
            Party party = invitedTo(player, partyName);
            require(this.store.join(party.id(), guest, this.maxMembers), party.name());
            this.invites.forget(player);
            tellOthers(party, player, guest.name() + " joined the party.");
            return this.store.byPlayer(player).orElseThrow(PartyService::changed);
        });
    }

    /** An invite counts while the player who made it leads the party. */
    private Party invitedTo(UUID player, String partyName) {
        String wanted = AccountNames.searchable(TYPE, partyName);
        List<Party> open = this.invites.of(player).stream()
                .flatMap(invite -> this.store.byPlayer(invite.leader())
                        .filter(party -> party.id().equals(invite.party()) && party.leader().equals(invite.leader())).stream())
                .filter(party -> wanted.isEmpty() || party.name().equals(wanted)).distinct().toList();
        if (open.isEmpty()) {
            throw new PartyException(wanted.isEmpty() ? "You have no open invite." : "You have no open invite to " + wanted + ".");
        }
        if (open.size() > 1) {
            throw new PartyException("You have more than one invite. Name the party: "
                    + String.join(", ", open.stream().map(Party::name).toList()));
        }
        return open.getFirst();
    }

    CompletableFuture<Party> leave(UUID player) {
        return run(() -> {
            Party party = of(player);
            if (party.leader().equals(player)) {
                throw new PartyException("You lead the party. Make another member the leader first, or disband it.");
            }
            require(this.store.leave(party.id(), player), party.name());
            this.items.closeFor(player, party.id());
            tellOthers(party, player, name(party, player) + " left the party.");
            return party;
        });
    }

    CompletableFuture<PartyMember> kick(UUID leader, String playerName) {
        return run(() -> {
            Party party = led(leader);
            PartyMember member = otherMember(party, leader, playerName);
            require(this.store.leave(party.id(), member.player()), party.name());
            this.items.closeFor(member.player(), party.id());
            this.server.tell(member.player(), "You were removed from the party " + party.name() + ".");
            party.members().stream().map(PartyMember::player).filter(player -> !Set.of(leader, member.player()).contains(player))
                    .forEach(player -> this.server.tell(player, member.name() + " was removed from the party."));
            return member;
        });
    }

    CompletableFuture<PartyMember> transfer(UUID leader, String playerName) {
        return run(() -> {
            Party party = led(leader);
            PartyMember member = otherMember(party, leader, playerName);
            require(this.store.transfer(party.id(), leader, member.player()), party.name());
            tellOthers(party, leader, member.name() + " leads the party now.");
            return member;
        });
    }

    CompletableFuture<Party> disband(UUID leader) {
        return run(() -> disband(led(leader), leader));
    }

    CompletableFuture<Party> disbandAny(String name) {
        return run(() -> disband(named(name), null));
    }

    private Party disband(Party party, UUID silent) {
        require(this.store.disband(party.id(), party.leader()), party.name());
        tellOthers(party, silent, "The party " + party.name() + " was disbanded.");
        this.items.giveBack(Set.of(party.leader()));
        return party;
    }

    CompletableFuture<Boolean> open(UUID player, PartyStorage storage, int page) {
        return run(() -> this.items.open(player, of(player), storage, page)).thenCompose(opened -> opened);
    }

    CompletableFuture<Void> joined(PartyMember player) {
        return run(() -> {
            this.store.updateName(player);
            this.items.giveBack(Set.of(player.player()));
            return null;
        });
    }

    // ---- rules -----------------------------------------------------------

    private PartyMember online(UUID player) {
        return this.server.online(player).orElseThrow(() -> new PartyException("Only an online player can do that."));
    }

    private Party of(UUID player) {
        return this.store.byPlayer(player).orElseThrow(() -> new PartyException("You are in no party."));
    }

    private Party named(String name) {
        return this.store.byName(AccountNames.of(TYPE, name)).orElseThrow(() -> new PartyException("There is no such party."));
    }

    private Party led(UUID player) {
        Party party = of(player);
        if (!party.leader().equals(player)) {
            throw new PartyException("Only the leader of the party can do that.");
        }
        return party;
    }

    private static PartyMember otherMember(Party party, UUID leader, String playerName) {
        PartyMember member = party.member(playerName)
                .orElseThrow(() -> new PartyException(playerName + " is not a member of your party."));
        if (member.player().equals(leader)) {
            throw new PartyException("That is you. Name another member.");
        }
        return member;
    }

    private void require(PartyOutcome outcome, String partyName) {
        switch (outcome) {
            case DONE -> { }
            case NAME_TAKEN -> throw new PartyException("Another party is called " + partyName + ".");
            case IN_PARTY -> throw new PartyException("You are in a party already.");
            case FULL -> throw new PartyException(full(partyName));
            case CHANGED -> throw changed();
        }
    }

    private String full(String partyName) {
        return "The party " + partyName + " is full. It has room for " + this.maxMembers + " players.";
    }

    private static PartyException changed() {
        return new PartyException("The party changed at the same moment. Try again.");
    }

    private static String name(Party party, UUID player) {
        return party.member(player).map(PartyMember::name).orElse("A player");
    }

    private void tellOthers(Party party, UUID except, String message) {
        party.members().stream().map(PartyMember::player).filter(player -> !player.equals(except))
                .forEach(player -> this.server.tell(player, message));
    }
}
