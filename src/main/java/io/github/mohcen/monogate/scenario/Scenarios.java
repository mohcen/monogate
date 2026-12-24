package io.github.mohcen.monogate.scenario;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.StreamReadFeature;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.json.JsonMapper;
import io.github.mohcen.monogate.support.ConfigException;
import io.github.mohcen.monogate.support.Globs;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

public final class Scenarios {

    public static final String DEFAULT = "default";
    public static final Set<String> STEPS = Set.of(
            "guard", "email-start", "email-otp", "invite", "profile-lock", "terms", "rules", "approval", "broker-rules", "access");

    private static final ObjectMapper JSON = JsonMapper.builder()
            .enable(StreamReadFeature.STRICT_DUPLICATE_DETECTION)
            .build();
    private static final Scenario NONE = new Scenario(DEFAULT, List.of(), Set.of(), Map.of());

    private final Map<String, Scenario> byName;

    private Scenarios(Map<String, Scenario> byName) {
        this.byName = byName;
    }

    public record Scenario(String name, List<String> clients, Set<String> skipped, Map<String, Map<String, String>> settings) {

        public boolean skips(String step) {
            return skipped.contains(step);
        }

        public Map<String, String> merge(String step, Map<String, String> own) {
            Map<String, String> merged = new HashMap<>(own == null ? Map.of() : own);
            merged.putAll(settings.getOrDefault(step, Map.of()));
            return merged;
        }
    }

    public static Scenarios parse(String json) {
        if (json == null || json.isBlank()) {
            return new Scenarios(Map.of());
        }
        try {
            JsonNode root = JSON.readTree(json);
            require(root.isObject(), "scenarios must be a JSON object");
            Map<String, Scenario> result = new LinkedHashMap<>();
            root.properties().forEach(e -> result.put(e.getKey(), scenario(e.getKey(), e.getValue())));
            return new Scenarios(result);
        } catch (JsonProcessingException e) {
            throw new ConfigException("scenarios are not valid JSON: " + e.getOriginalMessage());
        }
    }

    public Scenario pick(String clientId, String assigned) {
        if (assigned != null && !assigned.isBlank()) {
            Scenario scenario = byName.get(assigned.trim());
            require(scenario != null, "client " + clientId + " uses unknown scenario " + assigned);
            return scenario;
        }
        for (Scenario scenario : byName.values()) {
            if (scenario.clients().stream().anyMatch(p -> Globs.matches(p, clientId))) {
                return scenario;
            }
        }
        return byName.getOrDefault(DEFAULT, NONE);
    }

    private static Scenario scenario(String name, JsonNode node) {
        require(node.isObject(), "scenario " + name + " must be an object");
        List<String> clients = new ArrayList<>();
        Set<String> skipped = new java.util.HashSet<>();
        Map<String, Map<String, String>> settings = new HashMap<>();
        node.properties().forEach(e -> {
            String key = e.getKey();
            JsonNode value = e.getValue();
            if (key.equals("clients")) {
                require(value.isArray(), "clients of scenario " + name + " must be a list");
                value.forEach(c -> clients.add(c.asText()));
                return;
            }
            require(STEPS.contains(key), "scenario " + name + " has unknown step " + key);
            if (value.isBoolean()) {
                if (!value.booleanValue()) {
                    skipped.add(key);
                }
                return;
            }
            require(value.isObject(), "step " + key + " of scenario " + name + " must be an object or false");
            Map<String, String> values = new HashMap<>();
            value.properties().forEach(v -> values.put(v.getKey(), v.getValue().isValueNode() ? v.getValue().asText() : v.getValue().toString()));
            settings.put(key, values);
        });
        require(!skipped.contains("email-start") || skipped.contains("email-otp"),
                "scenario " + name + " skips email-start but not email-otp");
        return new Scenario(name, List.copyOf(clients), Set.copyOf(skipped), settings);
    }

    private static void require(boolean ok, String message) {
        if (!ok) {
            throw new ConfigException(message);
        }
    }
}
