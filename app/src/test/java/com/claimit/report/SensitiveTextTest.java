package com.claimit.report;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class SensitiveTextTest {

    @Test
    void findsIdentityAndCardNumbers() {
        assertTrue(SensitiveText.isPresentIn("Aadhaar 1234 5678 9012 inside"));
        assertTrue(SensitiveText.isPresentIn("card 4111-1111-1111-1111"));
        assertTrue(SensitiveText.isPresentIn("PAN abcde1234f"));
    }

    @Test
    void allowsOrdinaryDescriptions() {
        assertFalse(SensitiveText.isPresentIn(null));
        assertFalse(SensitiveText.isPresentIn("Blue bag, 2 keys, bus number KA20 1234"));
        assertFalse(SensitiveText.isPresentIn("Call 9876543210"));
    }
}
