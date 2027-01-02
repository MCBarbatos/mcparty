package io.github.mcbarbatos.mcparty.bukkit;

import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Checks {@code plugin.yml} against the code. */
class PluginDescriptorTest {

    private static final String NODE = "mcbarbatos.mcparty.";

    private final YamlConfiguration descriptor = new YamlConfiguration();

    @BeforeEach
    void load() throws IOException, InvalidConfigurationException {
        // Node names have dots, so another character separates the levels.
        this.descriptor.options().pathSeparator('/');
        this.descriptor.load(new InputStreamReader(getClass().getResourceAsStream("/plugin.yml"), StandardCharsets.UTF_8));
    }

    private Object defaultOf(String node) {
        return this.descriptor.get("permissions/" + node + "/default");
    }

    @Test
    void needsOnlyMCLibs() {
        assertEquals(MCPartyPlugin.class.getName(), this.descriptor.getString("main"));
        assertEquals(List.of("MCLibs"), this.descriptor.getStringList("depend"));
        assertEquals(List.of("MCAgents", "MCMultiverse", "MCRealm"), this.descriptor.getStringList("softdepend"));
        assertTrue(this.descriptor.getBoolean("folia-supported"));
    }

    @Test
    void declaresEveryNode() {
        for (String open : Set.of("create", "name", "invite", "accept", "leave", "kick", "transfer", "disband", "info", "list",
                "inventory", "enderchest", "ask", "chat", "tool.*", "tool.mcparty_my_party", "tool.mcparty_find_parties",
                "tool.mcparty_create", "tool.mcparty_rename", "tool.mcparty_invite", "tool.mcparty_accept_invite", "tool.mcparty_leave",
                "tool.mcparty_kick", "tool.mcparty_transfer_leader", "tool.mcparty_disband", "tool.mcparty_open_items")) {
            assertEquals(true, defaultOf(NODE + open), open);
        }
        for (String operator : Set.of("*", "version", "settings", "files", "inventory.set", "enderchest.set",
                "admin.rename", "admin.disband", "tool.mcparty_admin_rename", "tool.mcparty_admin_disband")) {
            assertEquals("op", defaultOf(NODE + operator), operator);
        }
    }
}
