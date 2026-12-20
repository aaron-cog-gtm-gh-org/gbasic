package org.gbasic.migration.examples.libs;

import org.gbasic.migration.runtime.GbNumber;
import org.gbasic.migration.runtime.GbRuntimeException;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class TextTest {
    @Test
    void shoutPreservesPunctuationAndSpace() {
        assertEquals("  CAFÉ!  ", Text.shout("  café!  "));
    }

    // examples/libs/text.bas:1-5
    @Test
    void txV01_shoutTransformsTheAssignedValue() {
        assertEquals("HELLO", Text.shout("hello"));
    }

    // examples/libs/text.bas:2-4
    @Test
    void txV02_shoutHandlesEmptyTextAndUnicodeExpansion() {
        assertEquals("", Text.shout(""));
        assertEquals("STRASSE CAFÉ", Text.shout("straße café"));
    }

    // examples/libs/text.bas:2-4
    @Test
    void txV03_shoutCarriesEmbeddedNul() {
        assertArrayEquals(new byte[] {0x41, 0, 0x42}, Text.shoutUtf8(new byte[] {0x61, 0, 0x62}));
    }

    // examples/libs/text.bas:3
    @Test
    void txV04_shoutRefusesANumber() {
        GbRuntimeException error = assertThrows(GbRuntimeException.class, () -> Text.shout(GbNumber.integer(42)));
        assertEquals(1003, error.code());
        assertEquals("upper expects a string", error.getMessage());
    }
}
