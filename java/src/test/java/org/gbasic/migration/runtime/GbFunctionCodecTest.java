package org.gbasic.migration.runtime;

import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.Map;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class GbFunctionCodecTest {
    private static final String CORRUPT = "deserialize: corrupt or truncated serialized data";
    private static final GbFunction.Name QUALIFIED_NAME = new GbFunction.Name("fn", "math");
    private static final GbFunction QUALIFIED = new GbFunction(QUALIFIED_NAME, 0, call -> "qualified");
    private static final GbFunction ROOT = new GbFunction(new GbFunction.Name("fn", null), 0, call -> "root");
    private final GbFunctionCodec codec = new GbFunctionCodec(Map.of(QUALIFIED.name(), QUALIFIED, ROOT.name(), ROOT));

    @Test
    void owningLibraryIsPartOfWireIdentityButNotPrintedDisplay() {
        // src/eval.c function_value_equal, builtin_string_value and serialize_value
        byte[] expected = HexFormat.of().parseHex("674253030e02666e01046d617468");
        assertArrayEquals(expected, codec.serialize(QUALIFIED));
        assertSame(QUALIFIED, codec.deserialize(expected));
        assertSame(ROOT, codec.deserialize(codec.serialize(ROOT)));
        assertNotEquals(ROOT, QUALIFIED);
        assertEquals("<function fn>", GbPrint.format(QUALIFIED));
        assertThrows(IllegalArgumentException.class, () -> QUALIFIED.invoke(123));
        assertThrows(IllegalArgumentException.class, () -> GbFunction.invokeMethod(Map.of("fn", "text"), "fn"));
    }

    @Test
    void recordPreservesNestedValuesUtf8AndSignedInt64() {
        // Native gBS v3 lengths are byte counts; exact ints are signed little-endian.
        String text = "é".repeat(70);
        Map<String, Object> nested = new LinkedHashMap<>();
        nested.put("name", text);
        nested.put("balance", GbNumber.integer(Long.MIN_VALUE));
        nested.put("fn", QUALIFIED);
        var record = Map.of("nested", nested);
        var decodedRecord = assertInstanceOf(Map.class, codec.deserialize(codec.serialize(record)));
        var decoded = assertInstanceOf(Map.class, decodedRecord.get("nested"));
        assertEquals(text, decoded.get("name"));
        assertEquals(Long.MIN_VALUE, ((GbNumber) decoded.get("balance")).exactValue().longValueExact());
        assertSame(QUALIFIED, decoded.get("fn"));
        assertNotSame(nested, decoded);
        assertEquals(Map.of(), codec.deserialize(codec.serialize(Map.of())));
    }

    @Test
    void guardsTheWireSubsetAndRejectsMalformedValues() {
        // Additional payload checks for the source-derived FS-V05 corruption paths.
        for (String frame : new String[] {
                "6742530300",                 // unknown tag
                "67425303058080808080",       // unterminated length
                "67425303057f00",             // length greater than remaining bytes
                "674253030501ff",             // invalid UTF-8
                "6742530304000000000000000000", // unsupported number subtype
                "6742530307020161050001610500"  // duplicate field name
        }) {
            assertEquals(CORRUPT, assertThrows(GbFunctionCodec.FrameException.class,
                    () -> codec.deserialize(HexFormat.of().parseHex(frame))).getMessage(), frame);
        }
        assertThrows(GbFunctionCodec.FrameException.class, () -> codec.serialize(Map.of(1, "not a field name")));
        assertThrows(GbFunctionCodec.FrameException.class, () -> codec.serialize(GbNumber.parse("0.25")));
        var cycle = new LinkedHashMap<String, Object>();
        cycle.put("self", cycle);
        assertThrows(GbFunctionCodec.FrameException.class, () -> codec.serialize(cycle));
    }
}
