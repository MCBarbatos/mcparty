package io.github.mcbarbatos.mcparty.common;

import io.github.mcbarbatos.mcparty.api.PartyMember;
import io.github.mcbarbatos.mcparty.api.PartyOutcome;
import io.github.mcbarbatos.mcparty.api.PartyStore;
import io.github.mcengine.mclibs.api.log.LogEntry;
import io.github.mcengine.mclibs.common.log.PluginLog;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** Checks which changes reach the log, and that nothing secret does. */
class PartyLogEntriesTest {

    private static final UUID PLAYER = new UUID(0, 1);
    private static final UUID OTHER = new UUID(0, 2);
    private static final UUID PARTY = new UUID(0, 3);

    private final List<String> written = new ArrayList<>();
    private final PartyStore storage = PluginLog.to(this::write).observe(PartyStore.class, fake(), PartyLogEntries::describe);
    private Object answer;

    @Test
    void changesAreWrittenAndReadsAreNot() {
        answer = PartyOutcome.DONE;
        storage.create(PARTY, "miners", new PartyMember(PLAYER, "Ann"));
        answer = PartyOutcome.NAME_TAKEN;
        storage.rename(PARTY, PLAYER, "diggers");
        answer = PartyOutcome.DONE;
        storage.join(PARTY, new PartyMember(OTHER, "Bob"), 5);
        storage.leave(PARTY, OTHER);
        storage.transfer(PARTY, PLAYER, OTHER);
        storage.disband(PARTY, OTHER);
        answer = null;
        storage.finishReturn(PARTY);
        answer = Optional.empty();
        storage.byPlayer(PLAYER);

        assertEquals(String.join("\n",
            "party.created player {party=00000000-0000-0000-0000-000000000003, name=miners, result=done}",
            "party.renamed {party=00000000-0000-0000-0000-000000000003, result=name_taken, name=diggers}",
            "party.joined other {party=00000000-0000-0000-0000-000000000003, result=done}",
            "party.left other {party=00000000-0000-0000-0000-000000000003, result=done}",
            "party.leader_changed other {party=00000000-0000-0000-0000-000000000003, before=00000000-0000-0000-0000-000000000001, result=done}",
            "party.disbanded {party=00000000-0000-0000-0000-000000000003, result=done}",
            "party.items_returned {party=00000000-0000-0000-0000-000000000003, result=done}"), String.join("\n", written));
    }

    /** A storage that answers every call with {@link #answer}. */
    private PartyStore fake() {
        return (PartyStore) Proxy.newProxyInstance(getClass().getClassLoader(), new Class<?>[]{PartyStore.class},
            (proxy, method, arguments) -> method.getReturnType() == CompletableFuture.class
                ? CompletableFuture.completedFuture(answer) : answer);
    }

    private void write(LogEntry entry) {
        String player = PLAYER.equals(entry.playerId()) ? " player" : OTHER.equals(entry.playerId()) ? " other" : "";
        written.add(entry.type() + player + " " + entry.attributes());
    }
}
