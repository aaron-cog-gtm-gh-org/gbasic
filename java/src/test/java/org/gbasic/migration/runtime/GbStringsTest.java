package org.gbasic.migration.runtime;

import java.nio.charset.StandardCharsets;
import java.util.HexFormat;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class GbStringsTest {
    // src/eval.c:2698-2706,18646-18658; src/unicode_case.h:case_upper
    @Test
    void fullUppercaseDoesNotDependOnTheJdkUnicodeVersion() {
        assertEquals("STRASSE CAFÉ I\u1c89", GbStrings.upper("straße café i\u1c8a"));
        assertEquals("A\0B 😀", GbStrings.upper("a\0b 😀"));
        assertEquals("", GbStrings.upper(""));
    }

    @Test
    void countedUtf8PreservesMalformedBytesAndKeepsMappingAroundThem() {
        HexFormat hex = HexFormat.of();
        byte[] input = hex.parseHex("61 00 c0 af 62 ed a0 80 63 f4 90 80 80 64 e2 65 f0 9f"
                .replace(" ", ""));
        byte[] expected = hex.parseHex("41 00 c0 af 42 ed a0 80 43 f4 90 80 80 44 e2 45 f0 9f"
                .replace(" ", ""));
        assertArrayEquals(expected, GbStrings.upperUtf8(input));
        assertArrayEquals("STRASSE CAFÉ 😀".getBytes(StandardCharsets.UTF_8),
                GbStrings.upperUtf8("straße café 😀".getBytes(StandardCharsets.UTF_8)));
    }

    @Test
    void nonStringIsNeverCoerced() {
        GbRuntimeException error = assertThrows(GbRuntimeException.class, () -> GbStrings.upper(false));
        assertEquals(1003, error.code());
        assertEquals("upper expects a string", error.getMessage());
    }
}
