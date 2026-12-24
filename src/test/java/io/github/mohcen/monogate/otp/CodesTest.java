package io.github.mohcen.monogate.otp;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class CodesTest {

    @Test
    void lengthStaysInRange() {
        assertTrue(Codes.next(6).matches("[0-9]{6}"));
        assertEquals(4, Codes.next(1).length());
        assertEquals(10, Codes.next(99).length());
    }

    @Test
    void readsPastedAndPersianDigits() {
        assertEquals("123456", Codes.read(" 123-456 "));
        assertEquals("123456", Codes.read("۱۲۳۴۵۶"));
        assertEquals("", Codes.read(null));
    }
}
