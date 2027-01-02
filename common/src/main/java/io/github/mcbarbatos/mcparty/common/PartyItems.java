package io.github.mcbarbatos.mcparty.common;

import io.github.mcbarbatos.mcparty.api.Party;
import io.github.mcbarbatos.mcparty.api.PartyServer;
import io.github.mcbarbatos.mcparty.api.PartyStorage;
import io.github.mcbarbatos.mcparty.api.PartyStore;
import io.github.mcengine.mclibs.api.account.Account;
import io.github.mcengine.mclibs.api.account.AccountInventories;
import io.github.mcengine.mclibs.common.text.ErrorText;

import java.util.Collection;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;
import java.util.logging.Logger;

/** The inventory and the ender chest of each party, which MCMultiverse or MCRealm keeps under the party's own account. */
final class PartyItems {

    private static final String TYPE = "party";

    private final Supplier<Optional<AccountInventories>> inventories;
    private final PartyStore store;
    private final PartyServer server;
    private final Logger logger;
    /** The party whose items a player opened, until {@link #closeForStrangers} finds them elsewhere. */
    private final Map<UUID, UUID> viewers = new ConcurrentHashMap<>();
    /** Parties whose items are on their way to the heir. */
    private final Set<UUID> returning = ConcurrentHashMap.newKeySet();

    PartyItems(Supplier<Optional<AccountInventories>> inventories, PartyStore store, PartyServer server, Logger logger) {
        this.inventories = inventories;
        this.store = store;
        this.server = server;
        this.logger = logger;
    }

    boolean available() {
        return this.inventories.get().isPresent();
    }

    /** Makes the party findable by name for administrators. The parties work without it, so a failure is only logged. */
    void name(UUID party, String name) {
        this.inventories.get().ifPresent(service -> service.setAccountName(account(party), name).whenComplete((done, error) -> {
            if (error != null) {
                this.logger.warning("The items of party " + party + " could not get the name " + name + ": " + ErrorText.of(error));
            }
        }));
    }

    CompletableFuture<Boolean> open(UUID viewer, Party party, PartyStorage storage, int page) {
        AccountInventories service = this.inventories.get().orElseThrow(() ->
                new PartyException(MCPartyProvider.ITEMS_PLUGIN_MISSING));
        if (!this.server.isStorageEnabled(storage)) {
            throw new PartyException("Parties have no " + storage.key() + " on this server.");
        }
        this.viewers.put(viewer, party.id());
        return storage == PartyStorage.ENDERCHEST ? service.openEnderChest(viewer, account(party.id()), page)
                : service.openInventory(viewer, account(party.id()), page);
    }

    /** Closes the menu of a player who left the party whose items they look at. */
    void closeFor(UUID player, UUID party) {
        if (this.viewers.remove(player, party)) {
            this.server.closeMenu(player);
        }
    }

    /** Does the same for players who were removed on another server. */
    void closeForStrangers() {
        this.viewers.forEach((player, party) -> {
            if (this.server.online(player).isEmpty()) {
                this.viewers.remove(player, party);
            } else if (this.store.byPlayer(player).filter(now -> now.id().equals(party)).isEmpty()) {
                closeFor(player, party);
            }
        });
    }

    /** Gives the items of disbanded parties to those of these players who led them, as far as they can get them where they are. */
    void giveBack(Collection<UUID> players) {
        this.inventories.get().ifPresent(service -> this.store.returns(players).forEach((party, heir) -> giveBack(service, party, heir)));
    }

    private void giveBack(AccountInventories service, UUID party, UUID heir) {
        if (!this.returning.add(party)) {
            return;
        }
        // Without its name first, so a new party can have the name while items wait in another realm.
        service.setAccountName(account(party), null).handle((done, error) -> null)
                .thenCompose(done -> service.deleteAccount(account(party), heir)).whenCompleteAsync((gone, error) -> {
                    try {
                        if (error != null) {
                            this.logger.fine(() -> "The items of party " + party + " wait: " + ErrorText.of(error));
                        } else if (gone) {
                            this.store.finishReturn(party);
                        }
                    } finally {
                        this.returning.remove(party);
                    }
                });
    }

    private static Account account(UUID party) {
        return new Account(TYPE, party);
    }
}
