package io.github.mcbarbatos.mcparty.bukkit.command;

import io.github.mcbarbatos.mcparty.api.Party;
import io.github.mcbarbatos.mcparty.api.PartyStorage;
import io.github.mcbarbatos.mcparty.common.MCPartyProvider;
import io.github.mcbarbatos.mcparty.common.PartyText;
import io.github.mcengine.mclibs.bukkit.message.Messages;
import io.github.mcengine.mclibs.common.text.ErrorText;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabExecutor;
import org.bukkit.entity.Player;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.function.BiFunction;
import java.util.function.Function;
import java.util.stream.Collectors;

/** {@code /mcparty}, also {@code /party}. Every subcommand has its own permission node. */
public final class PartyCommand implements TabExecutor {

    /** What every permission node starts with. */
    public static final String PERMISSION = "mcbarbatos.mcparty";
    private static final int MAX_LISTED = 50;
    private static final String SET = "set";
    private static final List<String> SWITCH = List.of("true", "false");

    /**
     * One subcommand of a player.
     *
     * @param name      The first argument.
     * @param arguments What follows, for the help.
     * @param about     What it does.
     * @param action    Does it for the player and the text after the name, and returns the answer; null for none.
     */
    private record Sub(String name, String arguments, String about,
                       BiFunction<UUID, String, CompletableFuture<String>> action) {

        String permission() {
            return PERMISSION + '.' + this.name;
        }

        /** {@return whether it does nothing without arguments} */
        boolean needsText() {
            return this.arguments.startsWith("<");
        }
    }

    private final MCPartyProvider provider;
    private final Messages messages;
    private final List<Sub> subs;

    /**
     * @param provider The API.
     * @param messages Sends the answers.
     */
    public PartyCommand(MCPartyProvider provider, Messages messages) {
        this.provider = provider;
        this.messages = messages;
        this.subs = List.of(
                sub("create", "<name>", "Create a party", provider::createParty, PartyText::created),
                sub("name", "<name>", "Give your party another name", provider::renameParty, PartyText::renamed),
                sub("invite", "<player>", "Invite a player", provider::invitePlayer, PartyText::invited),
                sub("accept", "[party]", "Join a party that invited you", provider::acceptInvite, PartyText::accepted),
                sub("leave", "", "Leave your party", (player, text) -> provider.leaveParty(player), PartyText::left),
                sub("kick", "<member>", "Remove a member", provider::kickMember, PartyText::kicked),
                sub("transfer", "<member>", "Make a member the leader", provider::transferLeader, PartyText::transferred),
                sub("disband", "", "Delete your party; you get its items", (player, text) -> provider.disbandParty(player), PartyText::disbanded),
                sub("info", "[party]", "Show your party or another one", this::info, Function.identity()),
                sub("list", "[text]", "List the parties", (player, text) -> provider.searchParties(text, MAX_LISTED), PartyCommand::names),
                sub("inventory", "[page]", "Open the inventory of your party",
                        (player, text) -> provider.openInventory(player, page(text)), opened -> null),
                sub("enderchest", "[page]", "Open the ender chest of your party",
                        (player, text) -> provider.openEnderChest(player, page(text)), opened -> null));
    }

    private static <T> Sub sub(String name, String arguments, String about,
                               BiFunction<UUID, String, CompletableFuture<T>> action, Function<T, String> answer) {
        return new Sub(name, arguments, about, (player, text) -> action.apply(player, text).thenApply(answer));
    }

    private CompletableFuture<String> info(UUID player, String text) {
        return (text.isEmpty() ? this.provider.partyOf(player) : this.provider.partyByName(text)).thenApply(found ->
                found.map(PartyText::describe).orElse(text.isEmpty() ? "You are in no party." : "There is no such party."));
    }

    private static String names(List<Party> parties) {
        return parties.isEmpty() ? "No party found." : parties.stream().map(Party::name).collect(Collectors.joining(", "));
    }

    private static int page(String text) {
        if (text.isEmpty()) {
            return 1;
        }
        if (!text.matches("[1-9][0-9]{0,5}")) {
            throw new IllegalArgumentException("'" + text + "' is no page number.");
        }
        return Integer.parseInt(text);
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        String name = args.length == 0 ? "help" : args[0].toLowerCase(Locale.ROOT);
        Sub sub = this.subs.stream().filter(known -> known.name().equals(name)).findFirst().orElse(null);
        String text = String.join(" ", Arrays.asList(args).subList(Math.min(1, args.length), args.length)).strip();
        if (args.length > 1 && args[1].equalsIgnoreCase(SET) && storage(name).isPresent()) {
            set(sender, label, storage(name).get(), args);
        } else if (sub == null) {
            help(sender, label);
        } else if (!sender.hasPermission(sub.permission())) {
            this.messages.error(sender, "You may not do that.");
        } else if (!(sender instanceof Player player)) {
            this.messages.error(sender, "Only a player can use a party.");
        } else if (sub.needsText() && text.isEmpty()) {
            this.messages.error(sender, "Usage: /" + label + " " + sub.name() + " " + sub.arguments());
        } else {
            run(player, sub, text);
        }
        return true;
    }

    private static Optional<PartyStorage> storage(String name) {
        return Arrays.stream(PartyStorage.values()).filter(storage -> storage.key().equals(name)).findFirst();
    }

    private static String setPermission(PartyStorage storage) {
        return PERMISSION + '.' + storage.key() + '.' + SET;
    }

    /** Switches the storage of every party, which the console may do too. */
    private void set(CommandSender sender, String label, PartyStorage storage, String[] args) {
        String value = args.length == 3 ? args[2].toLowerCase(Locale.ROOT) : "";
        if (!sender.hasPermission(setPermission(storage))) {
            this.messages.error(sender, "You may not do that.");
        } else if (!SWITCH.contains(value)) {
            this.messages.error(sender, "Usage: /" + label + " " + storage.key() + " set <true|false>");
        } else {
            boolean enabled = Boolean.parseBoolean(value);
            this.provider.setStorageEnabled(storage, enabled).whenComplete((done, error) -> {
                if (error != null) {
                    this.messages.error(sender, "It was not saved: " + ErrorText.of(error));
                } else {
                    this.messages.success(sender, enabled ? "Every party has its own " + storage.key() + " now."
                            : "Parties have no " + storage.key() + " anymore. Stored items stay and come back with set true.");
                }
            });
        }
    }

    private void run(Player player, Sub sub, String text) {
        CompletableFuture<String> answer;
        try {
            answer = sub.action().apply(player.getUniqueId(), text);
        } catch (IllegalArgumentException e) {
            answer = CompletableFuture.failedFuture(e);
        }
        answer.whenComplete((message, error) -> {
            if (error != null) {
                this.messages.error(player, ErrorText.of(error));
            } else if (message != null) {
                this.messages.success(player, message);
            }
        });
    }

    private void help(CommandSender sender, String label) {
        this.subs.stream().filter(sub -> sender.hasPermission(sub.permission())).forEach(sub -> this.messages.info(sender,
                "/" + label + " " + sub.name() + (sub.arguments().isEmpty() ? "" : " " + sub.arguments()) + ": " + sub.about()));
        Arrays.stream(PartyStorage.values()).filter(storage -> sender.hasPermission(setPermission(storage)))
                .forEach(storage -> this.messages.info(sender, "/" + label + " " + storage.key()
                        + " set <true|false>: Decide whether parties have one"));
        if (sender.hasPermission(PERMISSION + ".version")) {
            this.messages.info(sender, "/" + label + " version check: Check for a newer version");
        }
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        String typed = args[args.length - 1].toLowerCase(Locale.ROOT);
        if (args.length == 1) {
            return this.subs.stream().filter(sub -> sender.hasPermission(sub.permission())).map(Sub::name)
                    .filter(name -> name.startsWith(typed)).toList();
        }
        Optional<PartyStorage> storage = storage(args[0].toLowerCase(Locale.ROOT));
        if (storage.isPresent()) {
            List<String> words = args.length == 2 ? List.of(SET)
                    : args.length == 3 && args[1].equalsIgnoreCase(SET) ? SWITCH : List.of();
            return sender.hasPermission(setPermission(storage.get()))
                    ? words.stream().filter(word -> word.startsWith(typed)).toList() : List.of();
        }
        // A member can be offline and is then typed; the list of members would need the storage.
        String name = args[0].toLowerCase(Locale.ROOT);
        return args.length == 2 && List.of("invite", "kick", "transfer").contains(name)
                && sender.hasPermission(PERMISSION + '.' + name)
                ? Bukkit.getOnlinePlayers().stream().filter(player -> !(sender instanceof Player self) || self.canSee(player))
                        .map(Player::getName).filter(online -> online.toLowerCase(Locale.ROOT).startsWith(typed)).toList()
                : List.of();
    }
}
