package io.github.mohcen.monogate.rules;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.github.mohcen.monogate.support.ConfigException;
import java.util.ArrayList;
import java.util.List;

public final class Rules {

    private static final ObjectMapper JSON = new ObjectMapper();

    private record Rule(Condition condition, List<Action> actions) {
    }

    private final List<Rule> rules;

    private Rules(List<Rule> rules) {
        this.rules = rules;
    }

    public static Rules parse(String json) {
        if (json == null || json.isBlank()) {
            return new Rules(List.of());
        }
        JsonNode root;
        try {
            root = JSON.readTree(json);
        } catch (JsonProcessingException e) {
            throw new ConfigException("rules are not valid JSON: " + e.getOriginalMessage());
        }
        if (!root.isArray()) {
            throw new ConfigException("rules must be a JSON list");
        }
        List<Rule> rules = new ArrayList<>();
        for (JsonNode node : root) {
            if (!node.path("if").isTextual() || !node.path("then").isArray() || node.path("then").isEmpty() || node.size() != 2) {
                throw new ConfigException("a rule needs exactly 'if' and a list 'then'");
            }
            List<Action> actions = new ArrayList<>();
            node.path("then").forEach(a -> actions.add(Action.parse(a.asText())));
            rules.add(new Rule(Condition.parse(node.path("if").asText()), actions));
        }
        return new Rules(rules);
    }

    public List<Action> matching(Facts facts, boolean firstOnly) {
        List<Action> result = new ArrayList<>();
        for (Rule rule : rules) {
            if (rule.condition().test(facts)) {
                rule.actions().forEach(a -> result.add(a.resolve(facts)));
                if (firstOnly) {
                    break;
                }
            }
        }
        return result;
    }
}
