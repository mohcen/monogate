package io.github.mohcen.monogate.rules;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import io.github.mohcen.monogate.support.ConfigException;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

class RulesTest {

    private static final Map<String, List<String>> VALUES = Map.of(
            "client", List.of("web-mobile"),
            "domain", List.of("mail.example.org"),
            "attr(userType)", List.of("2"),
            "claim(groups)", List.of("staff", "admins"),
            "invite(group)", List.of("/partners"));

    private static final Facts FACTS = (name, argument) ->
            VALUES.getOrDefault(argument == null ? name : name + "(" + argument + ")", List.of());

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
            "always | true",
            "client == web-* | true",
            "client != web-mobile | false",
            "domain in [example.com, *.example.org] | true",
            "attr(userType) == 2 and not client == shop | true",
            "attr(missing) | false",
            "attr(missing) != x | true",
            "invite(group) exists | true",
            "claim(groups) == admins | true",
            "client == shop or client == web-mobile and attr(userType) == 3 | false",
            "(client == shop or client == web-mobile) and attr(userType) == 2 | true",
            "client == \"web-mobile\" | true",
            "not (always) | false"})
    void conditions(String text, boolean expected) {
        assertEquals(expected, Condition.parse(text).test(FACTS));
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "foo == 1", "client ==", "client = a", "(always", "always always", "client in [a", "attr == 1",
            "client(x) == 1", "domain in a", "client == )"})
    void refusesBrokenConditions(String text) {
        assertThrows(ConfigException.class, () -> Condition.parse(text));
    }

    @Test
    void collectsActionsInOrder() {
        String json = """
                [{"if": "attr(userType) == 2", "then": ["join-group:/guests", "set-attr:from=${client}"]},
                 {"if": "invite(group)", "then": ["join-group:${invite(group)}"]},
                 {"if": "client == other", "then": ["reject"]}]""";
        List<Action> all = Rules.parse(json).matching(FACTS, false);
        assertEquals(List.of(
                new Action(Action.Type.JOIN_GROUP, "/guests"),
                new Action(Action.Type.SET_ATTR, "from=web-mobile"),
                new Action(Action.Type.JOIN_GROUP, "/partners")), all);
        assertEquals(2, Rules.parse(json).matching(FACTS, true).size());
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "{}", "[1]", "[{\"if\": \"always\"}]", "[{\"if\": \"always\", \"then\": []}]",
            "[{\"if\": \"always\", \"then\": [\"fly\"]}]", "[{\"if\": \"always\", \"then\": [\"join-group\"]}]",
            "[{\"if\": \"always\", \"then\": [\"reject:x\"]}]", "[{\"if\": \"always\", \"then\": [\"set-attr:x\"]}]",
            "[{\"if\": \"always\", \"then\": [\"join-group:/${attr(team)}\"]}]",
            "[{\"if\": \"always\", \"then\": [\"set-attr:a=${foo}\"]}]",
            "[{\"if\": \"always\", \"then\": [\"reject\"], \"else\": []}]"})
    void refusesBrokenRules(String json) {
        assertThrows(ConfigException.class, () -> Rules.parse(json));
    }
}
