package io.github.mcbarbatos.mcparty.bukkit;

import io.github.mcbarbatos.mcparty.api.PartyStore;
import io.github.mcbarbatos.mcparty.bukkit.command.PartyCommand;
import io.github.mcbarbatos.mcparty.common.MCPartyProvider;
import io.github.mcbarbatos.mcparty.common.PartyLogEntries;
import io.github.mcbarbatos.mcparty.common.PartyText;
import io.github.mcengine.mclibs.api.account.AccountInventories;
import io.github.mcengine.mclibs.bukkit.agent.AgentCommands;
import io.github.mcengine.mclibs.bukkit.agent.AgentServices;
import io.github.mcengine.mclibs.bukkit.agent.PlayerLookupTool;
import io.github.mcengine.mclibs.bukkit.log.PluginLogs;
import io.github.mcengine.mclibs.bukkit.message.Messages;
import io.github.mcengine.mclibs.bukkit.scheduler.PlatformScheduler;
import io.github.mcengine.mclibs.bukkit.scheduler.PlatformSchedulers;
import io.github.mcengine.mclibs.bukkit.scheduler.PlatformTask;
import io.github.mcengine.mclibs.bukkit.settings.PluginSettings;
import io.github.mcengine.mclibs.bukkit.version.PluginVersions;
import io.github.mcengine.mclibs.common.log.LogContext;
import io.github.mcengine.mclibs.common.text.ErrorText;
import org.bukkit.ChatColor;
import org.bukkit.command.PluginCommand;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.plugin.ServicePriority;
import org.bukkit.plugin.java.JavaPlugin;

import java.time.Duration;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.logging.Level;

/** Starts and stops MCParty. */
final class MCPartyLifecycle implements Listener {

    private static final String COMMAND = "mcparty";
    private static final long CHECK_MILLIS = 30_000L;

    private final JavaPlugin plugin;
    // Null until the storage opened.
    private PartyStore store;
    private ExecutorService workers;
    private PlatformTask check;
    private MCPartyProvider provider;

    /**
     * @param plugin The plugin this starts and stops.
     */
    MCPartyLifecycle(JavaPlugin plugin) {
        this.plugin = plugin;
    }

    /** Starts the plugin, or disables it when the storage does not open. */
    void start() {
        try {
            PluginSettings.load(this.plugin, DefaultSettings.YAML);
            this.store = PluginLogs.of(this.plugin).observe(PartyStore.class,
                    PartyStoreFactory.open(this.plugin.getConfig(), this.plugin.getDataFolder().toPath()), PartyLogEntries::describe);
        } catch (RuntimeException e) {
            this.plugin.getLogger().log(Level.SEVERE, "MCParty could not start: " + ErrorText.of(e), e);
            this.plugin.getServer().getPluginManager().disablePlugin(this.plugin);
            return;
        }
        this.workers = Executors.newVirtualThreadPerTaskExecutor();
        PlatformScheduler scheduler = PlatformSchedulers.create(this.plugin);
        Messages messages = Messages.of(ChatColor.LIGHT_PURPLE, "MCParty");
        this.provider = new MCPartyProvider(this.store, new BukkitPartyServer(this.plugin, scheduler, messages), this::inventories,
                limits(this.plugin.getConfig()), work -> this.workers.execute(LogContext.keep(work)), this.plugin.getLogger(),
                PluginLogs.of(this.plugin));
        this.plugin.getServer().getServicesManager()
                .register(MCPartyProvider.class, this.provider, this.plugin, ServicePriority.Normal);
        bindCommand(new PartyCommand(this.provider, messages));
        AgentServices.register(this.plugin, this.provider.agentTools(PartyCommand.PERMISSION + ".tool"));
        AgentServices.register(this.plugin, List.of(PlayerLookupTool.of(this.plugin.getServer(), "mcparty_get_player_party",
                "Read the party one player is in: its name, its leader and its members.", "party",
                PartyCommand.PERMISSION + ".tool.mcparty_get_player_party", player -> this.provider.partyOf(player)
                        .thenApply(party -> party.map(PartyText::describe).orElse("In no party.")))));
        this.plugin.getServer().getPluginManager().registerEvents(this, this.plugin);
        this.check = scheduler.runAsyncTimer(this::check, CHECK_MILLIS, CHECK_MILLIS);
    }

    private static MCPartyProvider.Limits limits(ConfigurationSection config) {
        return new MCPartyProvider.Limits(Math.max(1, config.getInt("party.max_members", 8)),
                Duration.ofSeconds(Math.max(1, config.getInt("party.invite_seconds", 60))));
    }

    /** MCMultiverse or MCRealm, whichever runs. */
    private Optional<AccountInventories> inventories() {
        return Optional.ofNullable(this.plugin.getServer().getServicesManager().load(AccountInventories.class));
    }

    private void bindCommand(PartyCommand executor) {
        PluginCommand command = this.plugin.getCommand(COMMAND);
        command.setExecutor(executor);
        command.setTabCompleter(executor);
        PluginVersions.enable(this.plugin, COMMAND, PartyCommand.PERMISSION + ".version");
        AgentCommands.enable(this.plugin, COMMAND, PartyCommand.PERMISSION);
        PluginLogs.enable(this.plugin, COMMAND, PartyCommand.PERMISSION);
    }

    /** What another server changed, and items that could not be given back at once. */
    private void check() {
        try {
            this.provider.closeItemsForStrangers();
            this.provider.giveBackItems(this.plugin.getServer().getOnlinePlayers().stream().map(Player::getUniqueId).toList());
        } catch (RuntimeException e) {
            this.plugin.getLogger().warning("Could not check the parties: " + ErrorText.of(e));
        }
    }

    /**
     * @param event A player joined.
     */
    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        this.provider.playerJoined(BukkitPartyServer.member(event.getPlayer())).exceptionally(error -> {
            this.plugin.getLogger().warning("Could not read the party of a player: " + ErrorText.of(error));
            return null;
        });
    }

    /** Stops the plugin, also after a failed start. */
    void stop() {
        this.plugin.getServer().getServicesManager().unregisterAll(this.plugin);
        if (this.check != null) {
            this.check.cancel();
        }
        if (this.workers != null) {
            // Waits for changes that still run.
            this.workers.close();
        }
        if (this.store != null) {
            this.store.close();
        }
    }
}
