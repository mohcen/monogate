package io.github.mohcen.monogate.invite;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.mohcen.monogate.invite.Invites.Invite;
import io.github.mohcen.monogate.support.ConfigException;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class InvitesTest {

    @Test
    void findsCode() {
        Invites invites = Invites.parse("{\"PARTNER-1\": {\"group\": \"/p\", \"maxUses\": 2, \"expires\": \"2027-01-31\"}}");
        Invite invite = invites.find("PARTNER-1");
        assertEquals("/p", invite.values().get("group"));
        assertEquals(2, invite.maxUses());
        assertFalse(invite.expired(LocalDate.of(2027, 1, 31)));
        assertTrue(invite.expired(LocalDate.of(2027, 2, 1)));
        assertEquals(invite, invites.byId(invite.id()));
        assertFalse(invite.id().contains("PARTNER"));
        assertNull(invites.find("partner-1"));
        assertNull(invites.find(""));
    }

    @ParameterizedTest
    @ValueSource(strings = {"[]", "{\"abc\": {}}", "{\"LONGCODE\": 1}", "{\"LONGCODE\": {\"expires\": \"soon\"}}", "{\"LONGCODE\": {\"maxUses\": \"x\"}}"})
    void refusesBrokenConfig(String json) {
        assertThrows(ConfigException.class, () -> Invites.parse(json));
    }
}
