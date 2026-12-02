package io.github.mohcen.monogate.support;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;
import org.junit.jupiter.api.Test;

class LimitsTest {

    @Test
    void realmCanOnlyTighten() {
        assertEquals(10, Limits.effective(20, 10));
        assertEquals(20, Limits.effective(20, 50));
        assertEquals(20, Limits.effective(20, 0));
        assertEquals(5, Limits.effective(0, 5));
        assertEquals(0, Limits.effective(0, 0));
    }

    @Test
    void readsConfig() {
        assertEquals(7, Limits.intValue(Map.of("n", " 7 "), "n"));
        assertEquals(0, Limits.intValue(Map.of("n", "x"), "n"));
        assertEquals(0, Limits.intValue(null, "n"));
        assertTrue(Limits.flag(Map.of("closed", "TRUE"), "closed"));
        assertFalse(Limits.flag(Map.of(), "closed"));
    }
}
