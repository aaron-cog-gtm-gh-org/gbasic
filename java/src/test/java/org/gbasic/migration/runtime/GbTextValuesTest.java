package org.gbasic.migration.runtime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** Expected values observed from the gBASIC interpreter's builtins. */
class GbTextValuesTest {
    @Test
    void textIsCodepointIndexedAndClamped() {
        assertEquals(1, GbText.len("\u00e9"));
        assertEquals("\u00e9l", GbText.mid("h\u00e9llo", 1, 2));
        assertEquals("bc", GbText.mid("abc", 1, 5));
        assertEquals("", GbText.mid("abc", 9, 1));
        assertEquals("c", GbText.mid("abc", 2));
        assertEquals("ab", GbText.left("abc", 2));
        assertEquals("abc", GbText.left("abc", 9));
        assertEquals("bc", GbText.right("abc", 2));
        assertEquals("abc", GbText.right("abc", 5));
        assertEquals("", GbText.repeat("x", 0));
        assertEquals("a b", GbText.trim(" \t a b \r\n"));
        assertEquals("x", GbText.trim("\u000bx\f"));
        assertEquals("\u00e9a", GbText.lower("\u00c9A"));
        assertEquals("xunknown", GbText.concat("x", GbPrint.Missing.UNKNOWN));
        assertEquals("n 5 2.5", GbText.concat("n ", GbNumber.integer(5), " ", GbNumber.parse("2.50")));
        assertEquals("a-b", GbText.join(java.util.List.of("a", "b"), "-"));
    }

    @Test
    void numberConversion() {
        assertEquals("inf", GbValues.number("inf").toString());
        assertEquals("-inf", GbValues.number("-inf").toString());
        assertEquals("nan", GbValues.number("nan").toString());
        assertEquals("-nan", GbValues.number("-nan").toString());
        assertEquals("2.5", GbValues.number("2.5").toString());
        assertEquals(GbNumber.Kind.INTEGER, GbValues.number("18").kind());
        assertEquals("number conversion failed: invalid numeric string",
                assertThrows(GbError.class, () -> GbValues.number("abc")).getMessage());
        assertTrue(GbValues.numEquals(GbValues.number("inf"), GbValues.number("inf")));
        assertFalse(GbValues.numEquals(GbValues.number("nan"), GbValues.number("nan")));
        assertThrows(IllegalArgumentException.class, () -> GbValues.record("a"));
        assertEquals("{\"a\":1}", GbPrint.format(GbValues.record("a", GbValues.num(1))));
    }
}
