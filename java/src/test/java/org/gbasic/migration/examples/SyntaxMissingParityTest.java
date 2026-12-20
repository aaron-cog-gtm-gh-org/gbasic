package org.gbasic.migration.examples;

import java.io.IOException;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

import org.gbasic.migration.runtime.GbKinds;
import org.gbasic.migration.runtime.GbKinds.Kind;
import org.gbasic.migration.runtime.GbNumber;
import org.gbasic.migration.runtime.GbPrint;
import org.junit.jupiter.api.Test;

import static org.gbasic.migration.runtime.GbPrint.Missing.NOTHING;
import static org.gbasic.migration.runtime.GbPrint.Missing.UNKNOWN;
import static org.gbasic.migration.runtime.GoldenTestSupport.assertStdout;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

class SyntaxMissingParityTest {
    @Test
    void modifierGolden() throws IOException {
        assertStdout("examples/modifier_test.gb", ModifierTest::main);
    }

    @Test
    void modifierV01LoweredComparison() {
        // examples/modifier_test.gb:1-3,13-17
        assertTrue(ModifierTest.caselessEquals("Joe Barnes", "joe barnes"));
        assertFalse(ModifierTest.caselessEquals("Joe Barnes", "joe smith"));
    }

    @Test
    void modifierV02RoundedComparison() {
        // examples/modifier_test.gb:5-11,19-33
        GbNumber a = GbNumber.parse("1.234");
        assertTrue(ModifierTest.roundedEquals(a, GbNumber.parse("1.233"), 2));
        assertFalse(ModifierTest.roundedEquals(a, GbNumber.parse("1.235"), 2));
        assertTrue(ModifierTest.roundedToEquals(a, GbNumber.parse("1.233"), 2));
        assertFalse(ModifierTest.roundedToEquals(a, GbNumber.parse("1.235"), 2));
        int places = 3;
        assertFalse(ModifierTest.roundedEquals(a, GbNumber.parse("1.233"), places));
        assertTrue(ModifierTest.roundedEquals(GbNumber.parse("-1.235"), GbNumber.parse("-1.24"), 2));
        assertEquals(GbNumber.Kind.INTEGER, GbNumber.parse("-1.5").roundExact(-1).kind());
        assertEquals("-2", GbPrint.format(GbNumber.parse("-1.5").roundExact(-1)));
        GbNumber integer = GbNumber.integer(9_007_199_254_740_993L);
        assertSame(integer, integer.roundExact(2));
    }

    @Test
    void nothingV01Golden() throws IOException {
        assertStdout("examples/nothing_test.bas", NothingTest::main);
    }

    @Test
    void nothingV01EqualityAndInequality() {
        // examples/nothing_test.bas:1-22
        assertTrue(NothingTest.equalsNothing(NOTHING));
        assertFalse(NothingTest.differsFromNothing(NOTHING));
        assertFalse(NothingTest.equalsNothing("hello"));
        assertTrue(NothingTest.differsFromNothing("hello"));
    }

    @Test
    void parseGolden() throws IOException {
        assertStdout("examples/parse_test.gb", ParseTest::main);
    }

    @Test
    void parseV01BuiltinNameComparison() {
        // examples/parse_test.gb:1-6
        assertTrue(ParseTest.caselessNameEquals("Joe Barnes", "joe barnes"));
        assertFalse(ParseTest.caselessNameEquals("Joe Barnes", "joe smith"));
    }

    @Test
    void parseV02NumericFoldAndMedian() {
        // examples/parse_test.gb:8-12,18-19
        List<GbNumber> scores = numbers(88, 91, 91, 74, 100);
        GbNumber sum = ParseTest.sum(scores, code -> fail("unexpected warning " + code));
        assertEquals(GbNumber.Kind.INTEGER, sum.kind());
        assertEquals("444", GbPrint.format(sum));
        GbNumber mean = ParseTest.mean(scores);
        assertEquals(GbNumber.Kind.INEXACT, mean.kind());
        assertEquals("88.8", GbPrint.format(mean));
        assertSame(scores.get(1), ParseTest.median(scores));
        GbNumber evenMedian = ParseTest.median(numbers(4, 1, 2, 3));
        assertEquals(GbNumber.Kind.INEXACT, evenMedian.kind());
        assertEquals("2.5", GbPrint.format(evenMedian));
    }

    @Test
    void parseV03ListsOfModes() {
        // examples/parse_test.gb:13-17
        Object single = ParseTest.mode(numbers(88, 91, 91, 74, 100));
        assertEquals("[91]", GbPrint.format(single));
        assertEquals("91", GbPrint.format(ParseTest.firstMode(single)));
        Object tie = ParseTest.mode(numbers(2, 2, 1, 1));
        assertEquals("[1,2]", GbPrint.format(tie));
        assertEquals("1", GbPrint.format(ParseTest.firstMode(tie)));
        Object noMode = ParseTest.mode(numbers(1, 2, 3));
        assertSame(UNKNOWN, noMode);
        assertThrows(IllegalArgumentException.class, () -> ParseTest.firstMode(noMode));
        assertSame(NOTHING, ParseTest.firstMode(List.of()));
    }

    @Test
    void parserHardeningGolden() throws IOException {
        assertStdout("examples/parser_hardening_test.bas", ParserHardeningTest::main);
    }

    @Test
    void parserHardeningV01FindUsesCodepointIndexes() {
        // examples/parser_hardening_test.bas:9-16,28-29
        assertSame(NOTHING, ParserHardeningTest.find("banana", "zz"));
        assertEquals("2", GbPrint.format(ParserHardeningTest.find("banana", "na")));
        assertEquals("0", GbPrint.format(ParserHardeningTest.find("banana", "ba")));
        assertEquals("1", GbPrint.format(ParserHardeningTest.find("🍌na", "na")));
    }

    @Test
    void parserHardeningV02CompareModifiers() {
        // examples/parser_hardening_test.bas:1-3,17-26
        assertTrue(ParseTest.caselessNameEquals("Joe", "joe"));
        assertFalse(ParseTest.caselessNameEquals("Joe", "Joey"));
        assertTrue(ModifierTest.roundedEquals(GbNumber.parse("1.234"), GbNumber.parse("1.23"), 2));
        assertFalse(ModifierTest.roundedEquals(GbNumber.parse("1.234"), GbNumber.parse("1.235"), 2));
    }

    @Test
    void parserHardeningV03AssignmentDoesNotSplit() {
        // examples/parser_hardening_test.bas:5-7,31-32
        assertEquals("a,b,c", ParserHardeningTest.split(",", "a,b,c"));
        assertEquals("a|b", ParserHardeningTest.split("|", "a|b"));
    }

    @Test
    void typeBuiltinV02Golden() throws IOException {
        assertStdout("examples/type_builtin_test.bas", TypeBuiltinTest::main);
    }

    @Test
    void typeBuiltinV01TypeNames() {
        // examples/type_builtin_test.bas:1-7
        List<Object> values = List.of(GbNumber.integer(55), "hello", true, numbers(1, 2),
                Map.of("x", GbNumber.integer(1)), NOTHING, UNKNOWN, GbNumber.parse("1.25"), GbNumber.inexact(1.25));
        assertEquals(List.of("number", "string", "boolean", "array", "record", "nothing", "unknown", "number", "number"),
                values.stream().map(GbKinds::type).toList());
    }

    @Test
    void unknownNothingV01Golden() throws IOException {
        assertStdout("examples/unknown_nothing_distinction_integration_test.bas",
                UnknownNothingDistinctionIntegrationTest::main);
    }

    @Test
    void unknownNothingV01ComparisonAndKinds() {
        // examples/unknown_nothing_distinction_integration_test.bas:1-7
        assertSame(UNKNOWN, GbKinds.notEqualsMissing(UNKNOWN, NOTHING));
        assertSame(UNKNOWN, GbKinds.notEqualsMissing(NOTHING, UNKNOWN));
        assertTrue(UnknownNothingDistinctionIntegrationTest.containsMissing(List.of(UNKNOWN), UNKNOWN));
        assertFalse(UnknownNothingDistinctionIntegrationTest.containsMissing(List.of(UNKNOWN), NOTHING));
        assertTrue(UnknownNothingDistinctionIntegrationTest.distinctKinds(UNKNOWN, NOTHING));
        assertFalse(UnknownNothingDistinctionIntegrationTest.distinctKinds(NOTHING, UNKNOWN));
        assertFalse(UnknownNothingDistinctionIntegrationTest.distinctKinds(UNKNOWN, UNKNOWN));
    }

    @Test
    void unknownV01Golden() throws IOException {
        assertStdout("examples/unknown_test.bas", UnknownTest::main);
    }

    @Test
    void unknownV01KindPredicatesAndPropagation() {
        // examples/unknown_test.bas:1-23
        assertTrue(GbKinds.is(UNKNOWN, Kind.UNKNOWN));
        assertFalse(GbKinds.is(NOTHING, Kind.UNKNOWN));
        assertFalse(GbKinds.is("hello", Kind.UNKNOWN));
        assertSame(UNKNOWN, GbKinds.notEqualsMissing(UNKNOWN, UNKNOWN));
    }

    private static List<GbNumber> numbers(long... values) {
        return Arrays.stream(values).mapToObj(GbNumber::integer).toList();
    }
}
