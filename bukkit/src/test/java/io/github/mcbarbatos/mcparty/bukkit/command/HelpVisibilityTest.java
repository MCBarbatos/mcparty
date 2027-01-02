package io.github.mcbarbatos.mcparty.bukkit.command;

import io.github.mcbarbatos.mcparty.common.MCPartyProvider;
import io.github.mcengine.mclibs.bukkit.message.Messages;
import org.bukkit.command.Command;
import org.bukkit.entity.Player;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** Checks that a player hears only about what they may use. */
class HelpVisibilityTest {

    private final Player player = mock(Player.class);
    private final PartyCommand command = new PartyCommand(mock(MCPartyProvider.class), new Messages(""));

    @Test
    void helpNamesOnlyWhatThePlayerMayUse() {
        when(player.hasPermission("mcbarbatos.mcparty.list")).thenReturn(true);

        String help = answerTo("help");

        assertTrue(help.contains("/mcparty list"), help);
        for (String hidden : List.of("invite", "disband", "set <", "version")) {
            assertFalse(help.contains(hidden), help);
        }
    }

    @Test
    void tabOffersOnlyWhatThePlayerMayUse() {
        when(player.hasPermission("mcbarbatos.mcparty.list")).thenReturn(true);

        assertEquals(List.of("list"), command.onTabComplete(player, mock(Command.class), "mcparty", new String[]{""}));
    }

    @Test
    void tabNamesNoPlayerForARefusedSubcommand() {
        when(player.hasPermission("mcbarbatos.mcparty.list")).thenReturn(true);

        assertEquals(List.of(), command.onTabComplete(player, mock(Command.class), "mcparty", new String[]{"kick", ""}));
    }

    @Test
    void itemsAreNotOfferedAndNamedAsMissingWithoutTheirPlugin() {
        when(player.hasPermission(anyString())).thenReturn(true);

        assertFalse(command.onTabComplete(player, mock(Command.class), "mcparty", new String[]{""}).contains("inventory"));
        assertEquals(List.of(), command.onTabComplete(player, mock(Command.class), "mcparty", new String[]{"enderchest", ""}));
        String answer = answerTo("inventory", "set", "true");
        assertTrue(answer.endsWith("Plugin MCRealm or MCMultiverse isn't installed."), answer);
    }

    private String answerTo(String... args) {
        command.onCommand(player, mock(Command.class), "mcparty", args);
        ArgumentCaptor<String> sent = ArgumentCaptor.forClass(String.class);
        verify(player, atLeastOnce()).sendMessage(sent.capture());
        return String.join("\n", sent.getAllValues());
    }
}
