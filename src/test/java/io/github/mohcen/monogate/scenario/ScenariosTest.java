package io.github.mohcen.monogate.scenario;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.mohcen.monogate.scenario.Scenarios.Scenario;
import io.github.mohcen.monogate.support.ConfigException;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class ScenariosTest {

    private static final String JSON = """
            {"guest": {"clients": ["kiosk-*", "web-mobile"], "email-otp": false, "guard": {"maxPerIpPerHour": 5}},
             "partner": {"clients": ["partner"], "rules": {"rules": [{"if": "always", "then": ["join-group:/p"]}]}},
             "default": {"terms": {"version": "2"}}}
            """;

    @Test
    void picksByClient() {
        Scenarios scenarios = Scenarios.parse(JSON);
        assertEquals("guest", scenarios.pick("kiosk-7", null).name());
        assertEquals("guest", scenarios.pick("web-mobile", null).name());
        assertEquals("partner", scenarios.pick("partner", null).name());
        assertEquals("default", scenarios.pick("shop", null).name());
    }

    @Test
    void clientAttributeWins() {
        assertEquals("partner", Scenarios.parse(JSON).pick("kiosk-7", "partner").name());
        assertThrows(ConfigException.class, () -> Scenarios.parse(JSON).pick("shop", "typo"));
    }

    @Test
    void mergesOverStepSettings() {
        Scenario guest = Scenarios.parse(JSON).pick("web-mobile", null);
        assertTrue(guest.skips("email-otp"));
        assertFalse(guest.skips("guard"));
        assertEquals(Map.of("maxPerIpPerHour", "5", "closed", "false"),
                guest.merge("guard", Map.of("maxPerIpPerHour", "20", "closed", "false")));
        assertTrue(Scenarios.parse(JSON).pick("partner", null).merge("rules", null).get("rules").startsWith("["));
    }

    @Test
    void worksWithoutConfig() {
        assertEquals("default", Scenarios.parse(null).pick("any", null).name());
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "[]", "{", "{\"a\": 1}", "{\"a\": {\"clients\": \"x\"}}", "{\"a\": {\"emailotp\": false}}",
            "{\"a\": {\"guard\": 3}}", "{\"a\": {\"email-start\": false}}", "{\"a\": {}, \"a\": {}}"})
    void refusesBrokenConfig(String json) {
        assertThrows(ConfigException.class, () -> Scenarios.parse(json));
    }
}
