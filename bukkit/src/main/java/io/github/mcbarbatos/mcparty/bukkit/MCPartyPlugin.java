package io.github.mcbarbatos.mcparty.bukkit;

import org.bukkit.plugin.java.JavaPlugin;

/** What the server starts and stops. Everything else is in {@link MCPartyLifecycle}. */
public final class MCPartyPlugin extends JavaPlugin {

    private MCPartyLifecycle lifecycle;

    @Override
    public void onEnable() {
        this.lifecycle = new MCPartyLifecycle(this);
        this.lifecycle.start();
    }

    @Override
    public void onDisable() {
        this.lifecycle.stop();
    }
}
