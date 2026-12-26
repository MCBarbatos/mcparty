package io.github.mcbarbatos.mcparty.bukkit;

import io.github.mcbarbatos.mcparty.api.PartyMember;
import io.github.mcbarbatos.mcparty.api.PartyServer;
import io.github.mcengine.mclibs.bukkit.message.Messages;
import io.github.mcengine.mclibs.bukkit.scheduler.PlatformScheduler;
import org.bukkit.Bukkit;
import org.bukkit.entity.HumanEntity;
import org.bukkit.entity.Player;

import java.util.Optional;
import java.util.UUID;
import java.util.function.Consumer;

/** The players of this server. */
final class BukkitPartyServer implements PartyServer {

    private final PlatformScheduler scheduler;
    private final Messages messages;

    BukkitPartyServer(PlatformScheduler scheduler, Messages messages) {
        this.scheduler = scheduler;
        this.messages = messages;
    }

    @Override
    public Optional<PartyMember> online(String name) {
        return Optional.ofNullable(Bukkit.getPlayerExact(name)).map(BukkitPartyServer::member);
    }

    @Override
    public Optional<PartyMember> online(UUID player) {
        return Optional.ofNullable(Bukkit.getPlayer(player)).map(BukkitPartyServer::member);
    }

    static PartyMember member(Player player) {
        return new PartyMember(player.getUniqueId(), player.getName());
    }

    @Override
    public void tell(UUID player, String message) {
        withPlayer(player, online -> this.messages.info(online, message));
    }

    @Override
    public void closeMenu(UUID player) {
        withPlayer(player, HumanEntity::closeInventory);
    }

    private void withPlayer(UUID player, Consumer<Player> work) {
        Player online = Bukkit.getPlayer(player);
        if (online != null) {
            this.scheduler.runForEntity(online, () -> work.accept(online));
        }
    }
}
