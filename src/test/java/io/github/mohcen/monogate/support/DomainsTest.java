package io.github.mohcen.monogate.support;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class DomainsTest {

    @Test
    void normalizesAndValidates() {
        assertEquals("ann@example.org", Domains.normalize("  Ann@Example.ORG "));
        assertTrue(Domains.looksValid("ann@example.org"));
        assertFalse(Domains.looksValid("ann@example"));
        assertFalse(Domains.looksValid("ann example.org"));
        assertFalse(Domains.looksValid(""));
    }

    @Test
    void domainPolicy() {
        assertTrue(Domains.allowed("example.org", "", ""));
        assertTrue(Domains.allowed("mail.example.org", "*.example.org", ""));
        assertTrue(Domains.allowed("example.org", "*.example.org", ""));
        assertFalse(Domains.allowed("other.org", "example.org, example.com", ""));
        assertFalse(Domains.allowed("spam.net", "", "spam.net"));
        assertFalse(Domains.allowed("x.spam.net", "*.example.org", "*.spam.net"));
        assertFalse(Domains.allowed("badexample.org", "*.example.org", ""));
    }

    @Test
    void comparesInternationalDomainsAsAscii() {
        String email = Domains.normalize("Ann@B\u00fccher.example");
        assertEquals("ann@xn--bcher-kva.example", email);
        assertTrue(Domains.looksValid(email));
        assertFalse(Domains.allowed(Domains.domainOf(email), "", "b\u00fccher.example"));
    }

    @Test
    void refusesHiddenCharacters() {
        assertFalse(Domains.looksValid("ann\u202e@example.org"));
        assertFalse(Domains.looksValid("ann\u0000@example.org"));
        assertFalse(Domains.looksValid("ann@example.org\nbcc:x@example.org"));
    }
}
