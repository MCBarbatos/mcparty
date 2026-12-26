package io.github.mcbarbatos.mcparty.common.storage;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import io.github.mcbarbatos.mcparty.api.Party;
import io.github.mcbarbatos.mcparty.api.PartyMember;
import io.github.mcbarbatos.mcparty.api.PartyOutcome;
import io.github.mcbarbatos.mcparty.api.PartyStore;
import io.github.mcengine.mclibs.common.central.CentralHttpClient;
import io.github.mcengine.mclibs.common.text.ErrorText;

import java.net.URLEncoder;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;

/** Keeps parties on the central server ({@code MCEngine/server-axum}), under {@code /api/mcparty}. */
final class CentralPartyStore implements PartyStore {

    private static final String PARTIES = "/api/mcparty/parties";
    private static final String RETURNS = "/api/mcparty/returns";

    private final CentralHttpClient client;

    CentralPartyStore(CentralHttpClient client) {
        this.client = client;
        // Tells about a wrong address, a wrong key or an old central server at the start.
        try {
            search("", 1);
        } catch (PartyStoreException e) {
            client.close();
            throw e;
        }
    }

    // ---- reading ---------------------------------------------------------

    @Override
    public Optional<Party> byPlayer(UUID player) {
        return parties("player=" + player).stream().findFirst();
    }

    @Override
    public Optional<Party> byName(String name) {
        return parties("name=" + encode(name)).stream().findFirst();
    }

    @Override
    public List<Party> search(String part, int limit) {
        return parties("search=" + encode(part) + "&limit=" + limit);
    }

    private List<Party> parties(String query) {
        return join("read the parties", this.client.read(PARTIES + '?' + query, null, json -> {
            List<Party> found = new ArrayList<>();
            json.getAsJsonObject().getAsJsonArray("parties").forEach(row -> found.add(party(row.getAsJsonObject())));
            return found;
        }).thenApply(found -> {
            if (found == null) {
                throw new IllegalStateException("the central server has no parties yet. Update it to 1.2.0 or newer");
            }
            return found;
        }));
    }

    private static Party party(JsonObject row) {
        List<PartyMember> members = new ArrayList<>();
        for (JsonElement member : row.getAsJsonArray("members")) {
            members.add(new PartyMember(id(member.getAsJsonObject(), "player"), member.getAsJsonObject().get("name").getAsString()));
        }
        return new Party(id(row, "id"), row.get("name").getAsString(), id(row, "leader"), members);
    }

    private static UUID id(JsonObject row, String name) {
        return UUID.fromString(row.get(name).getAsString());
    }

    @Override
    public Map<UUID, UUID> returns(Collection<UUID> heirs) {
        JsonObject body = new JsonObject();
        JsonArray list = new JsonArray();
        heirs.forEach(heir -> list.add(heir.toString()));
        body.add("heirs", list);
        return join("read the items to give back", this.client.send("POST", RETURNS, body).thenApply(response -> {
            Map<UUID, UUID> found = new HashMap<>();
            success(response).getAsJsonArray("returns").forEach(row ->
                    found.put(id(row.getAsJsonObject(), "party"), id(row.getAsJsonObject(), "heir")));
            return found;
        }));
    }

    // ---- changing --------------------------------------------------------

    @Override
    public PartyOutcome create(UUID id, String name, PartyMember leader) {
        JsonObject first = body("player", leader.player().toString());
        first.addProperty("name", leader.name());
        JsonObject body = body("id", id.toString());
        body.addProperty("name", name);
        body.add("leader", first);
        return change("create the party", "POST", PARTIES, body);
    }

    @Override
    public PartyOutcome rename(UUID id, UUID leader, String name) {
        JsonObject body = body("leader", leader.toString());
        body.addProperty("name", name);
        return change("rename the party", "PUT", PARTIES + '/' + id + "/name", body);
    }

    @Override
    public PartyOutcome join(UUID id, PartyMember player, int maxMembers) {
        JsonObject body = body("name", player.name());
        body.addProperty("maxMembers", maxMembers);
        return change("add the member", "PUT", PARTIES + '/' + id + "/members/" + player.player(), body);
    }

    @Override
    public PartyOutcome leave(UUID id, UUID player) {
        return change("remove the member", "DELETE", PARTIES + '/' + id + "/members/" + player, null);
    }

    @Override
    public PartyOutcome transfer(UUID id, UUID leader, UUID member) {
        JsonObject body = body("leader", leader.toString());
        body.addProperty("member", member.toString());
        return change("change the leader", "PUT", PARTIES + '/' + id + "/leader", body);
    }

    @Override
    public PartyOutcome disband(UUID id, UUID leader) {
        return change("disband the party", "DELETE", PARTIES + '/' + id, body("leader", leader.toString()));
    }

    @Override
    public void updateName(PartyMember player) {
        join("save the player name", this.client.write("PUT", "/api/mcparty/players/" + player.player(), body("name", player.name())));
    }

    @Override
    public void finishReturn(UUID id) {
        join("finish giving items back", this.client.write("DELETE", RETURNS + '/' + id, null));
    }

    private PartyOutcome change(String task, String method, String path, JsonObject body) {
        return join(task, this.client.send(method, path, body).thenApply(response ->
                PartyOutcome.valueOf(success(response).get("outcome").getAsString().toUpperCase(Locale.ROOT))));
    }

    private static JsonObject success(HttpResponse<String> response) {
        if (response.statusCode() != 200) {
            throw new IllegalStateException("the central server answered " + response.statusCode());
        }
        return JsonParser.parseString(response.body()).getAsJsonObject();
    }

    private static JsonObject body(String name, String value) {
        JsonObject body = new JsonObject();
        body.addProperty(name, value);
        return body;
    }

    private static String encode(String text) {
        return URLEncoder.encode(text, StandardCharsets.UTF_8);
    }

    private static <T> T join(String task, CompletableFuture<T> answer) {
        try {
            return answer.join();
        } catch (CompletionException e) {
            throw new PartyStoreException("Could not " + task + ": " + ErrorText.of(e), e);
        }
    }

    @Override
    public void close() {
        this.client.close();
    }
}
