package org.gbasic.migration.examples;

import java.util.List;
import java.util.Map;

import org.gbasic.migration.runtime.GbBitwise;
import org.gbasic.migration.runtime.GbConversions;
import org.gbasic.migration.runtime.GbNumber;
import org.gbasic.migration.runtime.GbPrint;
import org.junit.jupiter.api.Test;

import static org.gbasic.migration.runtime.GbBitwise.*;
import static org.gbasic.migration.runtime.GoldenTestSupport.assertStdout;
import static org.junit.jupiter.api.Assertions.*;

class NumbersDisplayParityTest {
    @Test
    void arithmeticV01() throws Exception {
        assertStdout("examples/arithmetic_number_modifier_test.bas", ArithmeticNumberModifierTest::main);
    }

    @Test
    void arithmeticV02() {
        // examples/arithmetic_number_modifier_test.bas:1–3
        assertEquals("2028.5", ArithmeticNumberModifierTest.birthYear(" -2.5 ").toString());
        assertEquals("number modifier expects a valid number string",
                assertThrows(IllegalArgumentException.class,
                        () -> ArithmeticNumberModifierTest.birthYear("forty-two")).getMessage());
    }

    @Test
    void bitwiseV01() throws Exception {
        assertStdout("examples/bitwise_test.bas", BitwiseTest::main);
    }

    @Test
    void bitwiseV02() {
        // examples/bitwise_test.bas:12–35; tests/negative_bitwise_*.err
        assertEquals(4294967295L, ROTL.apply(4294967295L, 0));
        assertEquals(4294967295L, ROTR.apply(4294967295L, 0));
        assertEquals(2147483648L, SHL.apply(1, 31));
        assertEquals(1L, SHR.apply(2147483648L, 31));
        assertEquals("bnot: operand must be an integer in [0, 2^32)", failure(BNOT, -1));
        assertEquals("band: operands must be integers in [0, 2^32)", failure(BAND, 1.5, 3));
        assertEquals("band: operands must be integers in [0, 2^32)", failure(BAND, 1, 4294967296L));
        assertEquals("shl: value must be an integer in [0, 2^32)", failure(SHL, -1, 32));
        assertEquals("shl: shift/rotate count must be an integer in [0, 31]", failure(SHL, 1, 32));
        assertEquals("band expects 2 arguments", failure(BAND, 1));
    }

    private static String failure(GbBitwise op, double... args) {
        return assertThrows(IllegalArgumentException.class, () -> op.apply(args)).getMessage();
    }

    @Test
    void conversionV01() throws Exception {
        assertStdout("examples/conversion_builtin_test.bas", ConversionBuiltinTest::main);
    }

    @Test
    void conversionV02() {
        // examples/conversion_builtin_test.bas:1–11; src/eval.c:43305–43467
        assertEquals("9007199254740993", GbConversions.number("9007199254740993").toString());
        assertSame(GbNumber.Kind.DECIMAL, GbConversions.number("55.5").kind());
        assertSame(GbNumber.Kind.INEXACT, GbConversions.number(" 55.5").kind());
        assertThrows(IllegalArgumentException.class, () -> GbConversions.number("55 "));
        assertThrows(IllegalArgumentException.class, () -> GbConversions.number("no"));
        assertThrows(IllegalArgumentException.class, () -> GbConversions.bool("TRUE"));
        assertThrows(IllegalArgumentException.class, () -> GbConversions.array(1));
        assertThrows(IllegalArgumentException.class, () -> GbConversions.record(true));
        assertEquals("array conversion failed: decoded value is not an array",
                assertThrows(IllegalArgumentException.class, () -> GbConversions.array("true")).getMessage());
        assertEquals("record conversion failed: decoded value is not a record",
                assertThrows(IllegalArgumentException.class, () -> GbConversions.record("[]")).getMessage());
        assertTrue(assertThrows(IllegalArgumentException.class,
                () -> GbConversions.array("[1,")).getMessage().startsWith("decode error: "));
        assertEquals("[{},[],true,false,nothing,unknown,-10.5,1,\"a\\n\\t\\r\\u0008\\u000c\\\\/\"]",
                GbPrint.format(GbConversions.array("[{},[],true,false,null,unknown,-10.5,1e0,\"\\u0061\\n\\t\\r\\b\\f\\\\\\/\"]")));
        assertEquals(Map.of(), GbConversions.record("{}"));
        assertThrows(IllegalArgumentException.class, () -> GbConversions.record("{\"x\":1,\"x\":2}"));
        assertThrows(IllegalArgumentException.class, () -> GbConversions.array("[]x"));
        assertThrows(IllegalArgumentException.class, () -> GbConversions.array("[\"\\z\"]"));
        assertThrows(IllegalArgumentException.class, () -> GbConversions.array("[\"\\u00zz\"]"));
        assertThrows(IllegalArgumentException.class, () -> GbConversions.array("[\"abc"));
    }

    @Test
    void hexV01() throws Exception {
        assertStdout("examples/hex_literal_test.bas", HexLiteralTest::main);
    }

    @Test
    void hexV02() {
        // examples/hex_literal_test.bas:9–31
        assertEquals("3735928559", GbPrint.format(GbNumber.integer(0xDEADBEEFL)));
        assertEquals("-2000000000", GbPrint.format(GbNumber.integer(0)
                .calculate(GbNumber.Operator.SUBTRACT, GbNumber.integer(2000000000L),
                        warning -> fail("Unexpected warning " + warning))));
        assertSame(GbNumber.Kind.DECIMAL, GbNumber.parse("0.001").kind());
        assertEquals("[[4294967295],0.001]",
                GbPrint.format(List.of(List.of(GbNumber.integer(0xFFFFFFFFL)), GbNumber.parse("0.001"))));
    }
}
