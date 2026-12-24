package io.github.mohcen.monogate.invite;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.github.mohcen.monogate.support.ConfigException;
import io.github.mohcen.monogate.support.Hashes;
import java.time.DateTimeException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class Invites {

    private static final ObjectMapper JSON = new ObjectMapper();

    private final List<Invite> invites;

    private Invites(List<Invite> invites) {
        this.invites = invites;
    }

    public record Invite(String code, int maxUses, LocalDate expires, Map<String, String> values) {

        public String id() {
            return Hashes.of("invite", code).substring(0, 16);
        }

        public boolean expired(LocalDate today) {
            return expires != null && today.isAfter(expires);
        }
    }

    public static Invites parse(String json) {
        if (json == null || json.isBlank()) {
            return new Invites(List.of());
        }
        try {
            JsonNode root = JSON.readTree(json);
            if (!root.isObject()) {
                throw new ConfigException("invite codes must be a JSON object");
            }
            List<Invite> invites = new ArrayList<>();
            root.properties().forEach(e -> invites.add(invite(e.getKey(), e.getValue())));
            return new Invites(invites);
        } catch (JsonProcessingException e) {
            throw new ConfigException("invite codes are not valid JSON");
        }
    }

    private static Invite invite(String code, JsonNode node) {
        if (code.length() < 6 || !node.isObject()) {
            throw new ConfigException("an invite code needs at least 6 characters and an object as value");
        }
        Map<String, String> values = new HashMap<>();
        node.properties().forEach(v -> values.put(v.getKey(), v.getValue().asText()));
        String expires = values.remove("expires");
        String uses = values.remove("maxUses");
        try {
            return new Invite(code, uses == null ? 0 : Integer.parseInt(uses),
                    expires == null ? null : LocalDate.parse(expires), Map.copyOf(values));
        } catch (DateTimeException | NumberFormatException e) {
            throw new ConfigException("an invite code has a wrong expires date or maxUses number");
        }
    }

    public Invite find(String typed) {
        Invite found = null;
        for (Invite invite : invites) {
            if (Hashes.same(invite.code(), typed)) {
                found = invite;
            }
        }
        return found;
    }

    public Invite byId(String id) {
        return invites.stream().filter(i -> i.id().equals(id)).findFirst().orElse(null);
    }
}
