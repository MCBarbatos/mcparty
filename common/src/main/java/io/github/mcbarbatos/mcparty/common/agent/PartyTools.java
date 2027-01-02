package io.github.mcbarbatos.mcparty.common.agent;

import io.github.mcbarbatos.mcparty.api.Party;
import io.github.mcbarbatos.mcparty.common.MCPartyProvider;
import io.github.mcbarbatos.mcparty.common.PartyText;
import io.github.mcengine.mclibs.api.agent.AgentTool;
import io.github.mcengine.mclibs.common.agent.FunctionTool;
import io.github.mcengine.mclibs.common.agent.ToolArguments;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.function.BiFunction;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * The AI tools for parties. Each acts as the player who asks, so the rules of the commands hold here too, except the
 * two of operators.
 */
public final class PartyTools {

    private static final int MAX_FOUND = 25;
    private static final String PARTY = text("party", "The unique name of the party: a-z, 0-9 and -.");
    private static final String MEMBER = text("player", "The player name of a member of the party.");

    private final MCPartyProvider provider;
    private final String permission;

    /**
     * @param provider   The API.
     * @param permission What each permission node starts with.
     */
    public PartyTools(MCPartyProvider provider, String permission) {
        this.provider = provider;
        this.permission = permission;
    }

    /** {@return every party tool} */
    public List<AgentTool> all() {
        return List.of(
                tool("my_party", false, "Read the party of the player who asks: its name, its leader and its members.", schema(""),
                        (player, arguments) -> this.provider.partyOf(player).thenApply(party ->
                                party.map(PartyText::describe).orElse("They are in no party."))),
                tool("find_parties", false, "Find parties by a part of their name. Shows the leader and the members of each.",
                        schema("", PARTY), (player, arguments) -> this.provider.searchParties(party(arguments), MAX_FOUND).thenApply(found ->
                                found.isEmpty() ? "No party found." : found.stream().map(PartyText::describe).collect(Collectors.joining("\n")))),
                tool("create", false, "Create a party that the player who asks leads.", schema("\"party\"", PARTY),
                        (player, arguments) -> this.provider.createParty(player, party(arguments)).thenApply(PartyText::created)),
                tool("rename", true, "Give the party of the player who asks another name. Only its leader can.", schema("\"party\"", PARTY),
                        (player, arguments) -> this.provider.renameParty(player, party(arguments)).thenApply(PartyText::renamed)),
                tool("invite", false, "Invite an online player to the party. Only its leader can.",
                        schema("\"player\"", text("player", "The player name.")),
                        (player, arguments) -> this.provider.invitePlayer(player, name(arguments)).thenApply(PartyText::invited)),
                tool("accept_invite", false, "Join a party that invited the player who asks.", schema("", PARTY),
                        (player, arguments) -> this.provider.acceptInvite(player, party(arguments)).thenApply(PartyText::accepted)),
                tool("leave", true, "Take the player who asks out of their party. Its leader cannot leave.", schema(""),
                        (player, arguments) -> this.provider.leaveParty(player).thenApply(PartyText::left)),
                tool("kick", true, "Remove a member from the party. Only its leader can.", schema("\"player\"", MEMBER),
                        (player, arguments) -> this.provider.kickMember(player, name(arguments)).thenApply(PartyText::kicked)),
                tool("transfer_leader", true, "Make another member the leader of the party. Only its leader can, and only to a member.",
                        schema("\"player\"", MEMBER),
                        (player, arguments) -> this.provider.transferLeader(player, name(arguments)).thenApply(PartyText::transferred)),
                tool("disband", true, "Delete the party. Its leader gets every item of it. Only its leader can.", schema(""),
                        (player, arguments) -> this.provider.disbandParty(player).thenApply(PartyText::disbanded)),
                operatorTool("admin_rename", "Operators only: give any party another name.",
                        schema("\"party\",\"name\"", PARTY, text("name", "The new unique name.")),
                        arguments -> this.provider.renameAnyParty(party(arguments), ToolArguments.text(arguments, "name"))
                                .thenApply(PartyText::renamedAny)),
                operatorTool("admin_disband", "Operators only: delete any party. Its leader gets the items.",
                        schema("\"party\"", PARTY),
                        arguments -> this.provider.disbandAnyParty(party(arguments)).thenApply(PartyText::disbandedAny)),
                tool("open_items", false, "Open the inventory or the ender chest of the party for the player who asks.",
                        schema("\"kind\"", "\"kind\":{\"type\":\"string\",\"enum\":[\"inventory\",\"enderchest\"],\"description\":\"Which one.\"}",
                                "\"page\":{\"type\":\"integer\",\"description\":\"The page, 1 when left out.\"}"), this::open));
    }

    private CompletableFuture<String> open(UUID player, Map<String, Object> arguments) {
        int page = ToolArguments.integer(arguments, "page", 1, 1, Integer.MAX_VALUE);
        if (!this.provider.areItemsAvailable()) {
            return CompletableFuture.completedFuture(MCPartyProvider.ITEMS_PLUGIN_MISSING);
        }
        return switch (ToolArguments.text(arguments, "kind")) {
            case "inventory" -> this.provider.openInventory(player, page).thenApply(PartyTools::opened);
            case "enderchest" -> this.provider.openEnderChest(player, page).thenApply(PartyTools::opened);
            default -> throw new IllegalArgumentException("kind is inventory or enderchest.");
        };
    }

    private static String opened(boolean open) {
        return open ? "It is open." : "It did not open. The player was told why.";
    }

    private AgentTool tool(String action, boolean confirmed, String description, String schema,
                           BiFunction<UUID, Map<String, Object>, CompletableFuture<String>> work) {
        String name = "mcparty_" + action;
        return new FunctionTool(name, description, schema, "party", this.permission + '.' + name, confirmed,
                (arguments, caller) -> work.apply(caller.playerUuid().orElseThrow(() ->
                        new IllegalArgumentException("Only a player can use a party.")), arguments));
    }

    /** Acts on any party, also for the console. Its node is for operators, and it always asks first. */
    private AgentTool operatorTool(String action, String description, String schema,
                                   Function<Map<String, Object>, CompletableFuture<String>> work) {
        String name = "mcparty_" + action;
        return new FunctionTool(name, description, schema, "party", this.permission + '.' + name, true,
                (arguments, caller) -> work.apply(arguments));
    }

    private static String party(Map<String, Object> arguments) {
        return ToolArguments.text(arguments, "party");
    }

    private static String name(Map<String, Object> arguments) {
        return ToolArguments.text(arguments, "player");
    }

    private static String schema(String required, String... properties) {
        return "{\"type\":\"object\",\"properties\":{" + String.join(",", properties) + "},\"required\":[" + required + "]}";
    }

    private static String text(String name, String description) {
        return "\"" + name + "\":{\"type\":\"string\",\"description\":\"" + description + "\"}";
    }
}
