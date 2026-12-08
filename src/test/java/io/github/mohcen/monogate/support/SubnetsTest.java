package io.github.mohcen.monogate.support;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class SubnetsTest {

    @Test
    void groupsAddresses() {
        assertEquals("10.1.2.0/24", Subnets.of("10.1.2.77"));
        assertEquals("2001:db8:1:2::/64", Subnets.of("2001:db8:1:2:aaaa::1"));
        assertEquals("2001:db8:0:0::/64", Subnets.of("2001:db8::5"));
        assertEquals("unknown", Subnets.of("unknown"));
    }
}
