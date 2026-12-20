package org.gbasic.migration.runtime;

import static org.gbasic.migration.runtime.GbPrint.Missing.NOTHING;
import static org.gbasic.migration.runtime.GbPrint.Missing.UNKNOWN;
import static org.gbasic.migration.runtime.GbValues.array;
import static org.gbasic.migration.runtime.GbValues.num;
import static org.gbasic.migration.runtime.GbValues.record;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Instant;
import java.util.List;

import org.junit.jupiter.api.Test;

/** Expected values were observed from the gBASIC interpreter (src/eval.c encode/decode). */
class GbCodecTest {
    @Test
    void encodeEscapesAsTheSourceDoes() {
        String text = "tab\there\nnl\r" + (char) 1 + (char) 31 + (char) 127 + " caf\u00e9 / \\ \"" + (char) 8 + (char) 12;
        String want = "\"tab\\there\\nnl\\r\\u0001\\u001f\u007f caf\u00e9 / \\\\ \\\"\\u0008\\u000c\"";
        assertEquals(want, GbCodec.encode(text));
        assertEquals(want, GbCodec.jsonEncode(text));
    }

    @Test
    void numbersUseTheDisplayFormatter() {
        List<Object> values = array(num(1), GbNumber.parse("1.50"), GbNumber.inexact(0.1), GbNumber.inexact(1e300),
                GbNumber.inexact(-0.0), GbNumber.inexact(1e-7), GbNumber.inexact(1.2345678901234568e20));
        assertEquals("[1,1.5,0.1,1e+300,-0,1e-07,1.2345678901234568e+20]", GbCodec.encode(values));
        assertEquals("{\"a\":{\"b\":[]},\"c\":{}}", GbCodec.encode(record("a", record("b", array()), "c", record())));
    }

    @Test
    void strictJsonRefusesByName() {
        GbError unknown = assertThrows(GbError.class, () -> GbCodec.jsonEncode(record("a", UNKNOWN)));
        assertEquals("json_encode: `unknown` has no JSON representation; omit the field or replace it with nothing (null)",
                unknown.getMessage());
        GbError inf = assertThrows(GbError.class, () -> GbCodec.jsonEncode(GbValues.number("inf")));
        assertEquals("json_encode: NaN and infinity have no JSON representation", inf.getMessage());
        GbError date = assertThrows(GbError.class, () -> GbCodec.jsonEncode(GbDateTime.utc(Instant.EPOCH)));
        assertTrue(date.getMessage().startsWith("json_encode supports numbers, strings, booleans, nothing, arrays"));
        GbError encodeDate = assertThrows(GbError.class, () -> GbCodec.encode(GbDateTime.utc(Instant.EPOCH)));
        assertEquals("encode supports numbers, strings, booleans, nothing, unknown, arrays, and records",
                encodeDate.getMessage());
        assertFalse(GbCodec.jsonEncodable(GbDateTime.utc(Instant.EPOCH)));
        assertTrue(GbCodec.jsonEncodable(array(NOTHING, "x", true, record("n", num(1)))));
    }

    @Test
    void decodeReadsTheDialect() {
        Object x = GbCodec.decode("  { \"a\" : [ 1 , 2.50 , -3, 1e2, true, nothing ] , \"b\":\"\\u00e9\\n\\t\\/\" } ");
        assertEquals("{\"a\":[1,2.5,-3,100,true,nothing],\"b\":\"\u00e9\\n\\t/\"}", GbPrint.format(x));
        assertEquals("A\uD83D\uDE00", GbCodec.decode("\"\\u0041\\ud83d\\ude00\""));
        assertEquals("{\"a\":inf,\"b\":-nan,\"c\":nan}", GbPrint.format(GbCodec.decode("{\"a\":inf, \"b\": -nan, \"c\": nan}")));
        assertEquals(GbNumber.Kind.DECIMAL, ((GbNumber) GbCodec.decode("12.50")).kind());
        assertEquals(GbNumber.Kind.INEXACT, ((GbNumber) GbCodec.decode("1.0e0")).kind());
        assertEquals("0", GbPrint.format(GbCodec.decode("-0")));
        assertEquals(Boolean.TRUE, GbCodec.decode("\uFEFF true "));
        assertEquals(UNKNOWN, GbCodec.decode("unknown"));
    }

    @Test
    void decodeErrorsNameTheByte() {
        assertDecodeError("[1,", "decode error: expected value at byte 3");
        assertDecodeError("[INF]", "decode error: expected value at byte 1");
        assertDecodeError("[1, 2] x", "decode error: unexpected trailing text at byte 7");
        assertDecodeError("{\"a\":1,}", "decode error: expected string at byte 7");
        assertDecodeError("{\"a\":1,\"a\":2}", "decode error: the key \"a\" is written twice in one object at byte 7");
        assertDecodeError("{\"a\" 1}", "decode error: expected ':' at byte 5");
        assertDecodeError("[1 2]", "decode error: expected ',' or ']' at byte 3");
        assertDecodeError("{\"a\":1 \"b\"}", "decode error: expected ',' or '}' at byte 7");
        assertDecodeError("\"abc", "decode error: unterminated string at byte 4");
        assertDecodeError("\"\\q\"", "decode error: invalid escape sequence at byte 3");
        assertDecodeError("\"\\u00zz\"", "decode error: invalid unicode escape at byte 6");
        assertDecodeError("\"\\ud83d\"", "decode error: invalid unicode surrogate pair at byte 7");
        assertDecodeError("\"\\ude00\"", "decode error: invalid unicode surrogate pair at byte 7");
        assertDecodeError("1e999", "decode error: invalid number at byte 0");
        assertDecodeError("-x", "decode error: invalid number at byte 0");
    }

    @Test
    void strictWireReaderRefusesTheDialect() {
        assertEquals("expected value at byte 0", GbCodec.decodeJson("nothing").why());
        assertEquals("expected value at byte 1", GbCodec.decodeJson("[inf]").why());
        assertEquals("invalid JSON number at byte 1", GbCodec.decodeJson("01").why());
        assertEquals("invalid JSON number at byte 2", GbCodec.decodeJson("1.").why());
        assertEquals("invalid JSON number at byte 2", GbCodec.decodeJson("1e").why());
        assertEquals("unescaped control character at byte 2", GbCodec.decodeJson("\"\u0001\"").why());
        assertEquals("text after the JSON value at byte 2", GbCodec.decodeJson("1 2").why());
        assertEquals("a NUL byte at byte 1; JSON text holds none", GbCodec.decodeJson("[\u0000]").why());
        assertEquals("[1,-2.5,100,null]", GbPrint.format(
                GbCodec.decodeJson("[1,-2.5,1E2,null]").value()).replace("nothing", "null"));
        assertTrue(GbCodec.decodeJson("{\"a\":[true,false,\"x\"]}").ok());
    }

    private static void assertDecodeError(String text, String message) {
        assertEquals(message, assertThrows(GbError.class, () -> GbCodec.decode(text)).getMessage());
    }
}
