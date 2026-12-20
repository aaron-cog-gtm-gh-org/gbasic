package org.gbasic.migration.examples;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;

import org.gbasic.migration.runtime.GbFunction;
import org.gbasic.migration.runtime.GbFunctionCodec;
import org.gbasic.migration.runtime.GbNumber;
import org.gbasic.migration.runtime.GbPrint;
import org.gbasic.migration.runtime.GbPrint.Missing;
import org.gbasic.migration.runtime.GoldenTestSupport;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ScopeFunctionsParityTest {
    @Test
    void boV01AndV02LocalMeanWinsWithOrWithoutArgs() throws IOException {
        // examples/builtin_override_test.bas:1-7
        String diagnostics = captureStderr(() -> {
            GoldenTestSupport.assertStdout("examples/builtin_override_test.bas", BuiltinOverrideTest::main);
            GoldenTestSupport.assertStdout("examples/builtin_override_test.bas", BuiltinOverrideTest::main, "unused");
        });
        assertEquals(2, diagnostics.lines().count());
        diagnostics.lines().forEach(line -> {
            assertTrue(line.startsWith("note: local function 'mean' has the same name as a built-in; "));
            assertTrue(line.contains("unqualified calls in this file use this function"));
            assertTrue(line.endsWith("[2102]"));
        });
    }

    @Test
    void boV03TheLocalBodyIgnoresEvenAnEmptyArray() {
        // examples/builtin_override_test.bas:2-4
        assertInteger(123, BuiltinOverrideTest.mean(List.of()));
    }

    @Test
    void fcV01FirstClassFunctionsGolden() throws IOException {
        GoldenTestSupport.assertStdout("examples/first_class_function_test.bas", FirstClassFunctionTest::main);
    }

    @Test
    void fcV02CallsAndComparesNamedFunctions() {
        // examples/first_class_function_test.bas:4-24
        GbFunction greet = FirstClassFunctionTest.GREET;
        GbFunction timesTwo = FirstClassFunctionTest.DOUBLE;
        assertEquals("hello, ", greet.invoke(""));
        assertInteger(-6, timesTwo.invoke(integer(-3)));
        GbFunction sameName = new GbFunction(greet.name(), 1, call -> "different body");
        assertEquals(greet, sameName);
        assertEquals(greet.hashCode(), sameName.hashCode());
        assertNotEquals(greet, timesTwo);
        assertNotEquals(greet, new GbFunction(new GbFunction.Name("greet", "other"), 1, call -> ""));
        assertNotEquals(greet, "greet");
    }

    @Test
    void fcV03PassesTheFirstResultIntoTheSecondCall() {
        // examples/first_class_function_test.bas:31-34
        var seen = new ArrayList<Integer>();
        GbFunction plusOne = new GbFunction(new GbFunction.Name("plus_one", null), 1, call -> {
            int input = (int) call.argument(0);
            seen.add(input);
            return input + 1;
        });
        assertEquals(7, FirstClassFunctionTest.applyTwice(plusOne, 5));
        assertEquals(List.of(5, 6), seen);
    }

    @Test
    void fcV04DoesNotInvokeAgainAfterAFailure() {
        // examples/first_class_function_test.bas:31-34
        var seen = new ArrayList<Object>();
        var failure = new IllegalStateException("callback raised");
        GbFunction raises = new GbFunction(new GbFunction.Name("raises", null), 1, call -> {
            seen.add(call.argument(0));
            throw failure;
        });
        assertSame(failure, assertThrows(IllegalStateException.class,
                () -> FirstClassFunctionTest.applyTwice(raises, 5)));
        assertEquals(List.of(5), seen);
    }

    @Test
    void fcV05FunctionsRemainValuesInContainers() {
        // examples/first_class_function_test.bas:27-28,37-40
        var array = FirstClassFunctionTest.functionArray();
        assertEquals(List.of(FirstClassFunctionTest.GREET, FirstClassFunctionTest.DOUBLE), array);
        assertEquals("function", array.get(0).type());
        assertEquals("<function greet>", GbPrint.format(array.get(0)));
        var record = FirstClassFunctionTest.functionRecord();
        assertSame(FirstClassFunctionTest.DOUBLE, record.get("fn"));
        assertEquals("<function double>", GbPrint.format(record.get("fn")));
    }

    @Test
    void ccV01FunctionCallComparisonsGolden() throws IOException {
        GoldenTestSupport.assertStdout("examples/function_call_comparison_test.bas",
                FunctionCallComparisonTest::main);
    }

    @Test
    void ccV02DistinguishesAnIndexZeroHitFromAMiss() {
        // examples/function_call_comparison_test.bas:1-12
        assertFalse(FunctionCallComparisonTest.empty(List.of("key")));
        assertTrue(FunctionCallComparisonTest.empty(List.of()));
        assertSame(Missing.NOTHING, FunctionCallComparisonTest.find(List.of(), "lamp"));
        assertInteger(0, FunctionCallComparisonTest.find(List.of("key"), "key"));
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (PrintStream out = new PrintStream(bytes, false, StandardCharsets.UTF_8)) {
            FunctionCallComparisonTest.printSearches(out, List.of("key"));
        }
        assertEquals("missing\n", bytes.toString(StandardCharsets.UTF_8));
    }

    @Test
    void ccV03MeanIncludesTheBoundaryAndRejectsEmptyScores() {
        // examples/function_call_comparison_test.bas:14-17
        assertFalse(FunctionCallComparisonTest.goodMean(List.of(integer(79))));
        assertTrue(FunctionCallComparisonTest.goodMean(List.of(integer(80))));
        assertTrue(FunctionCallComparisonTest.goodMean(List.of(integer(81))));
        assertInvalid("mean expects a non-empty array", () -> FunctionCallComparisonTest.goodMean(List.of()));
    }

    @Test
    void ccV04UserFunctionReturnsItsArgument() {
        // examples/function_call_comparison_test.bas:19-28
        assertFalse(FunctionCallComparisonTest.fooEqualsOne(integer(2)));
        assertTrue(FunctionCallComparisonTest.fooEqualsOne(integer(1)));
        assertInteger(1, FunctionCallComparisonTest.foo(integer(1)));
    }

    @Test
    void ccV05CaselessComparisonStillDistinguishesDifferentNames() {
        // examples/function_call_comparison_test.bas:30-33
        assertTrue(FunctionCallComparisonTest.caseless("Joe", "joe"));
        assertFalse(FunctionCallComparisonTest.caseless("Joe", "JANE"));
    }

    @Test
    void ccV06RoundsBothOperandsAndPreservesTheOperator() {
        // examples/function_call_comparison_test.bas:35-43
        assertFalse(rounded("1.224", "=", "1.23"));
        assertTrue(rounded("1.235", ">", "1.234"));
        assertTrue(rounded("-1.235", "=", "-1.24"));
        assertTrue(rounded("1.224", "!=", "1.23"));
        assertTrue(rounded("1.224", "<", "1.23"));
        assertTrue(rounded("1.234", "<=", "1.23"));
        assertTrue(rounded("1.234", ">=", "1.23"));
        assertTrue(rounded("1.0e0", "=", "1"));
        assertTrue(rounded("0.001", "=", "0"));
    }

    @Test
    void ccV07RejectsANonnumberOperandForRounding() {
        // examples/function_call_comparison_test.bas:35-37
        assertInvalid("round expects a number",
                () -> FunctionCallComparisonTest.rounded("1.23", "=", GbNumber.parse("1.23"), 2));
        assertInvalid("round expects a number",
                () -> FunctionCallComparisonTest.rounded(GbNumber.parse("1.23"), "=", "1.23", 2));
    }

    @Test
    void fsV01SerializedFunctionsGolden() throws IOException {
        GoldenTestSupport.assertStdout("examples/function_serialize_test.bas", FunctionSerializeTest::main);
    }

    @Test
    void fsV02WireBytesCarryTheNameAndResolveTheReceivingFunction() {
        // examples/function_serialize_test.bas:9-14, include/serialize_tags.h
        byte[] bytes = FunctionSerializeTest.codec().serialize(FunctionSerializeTest.GREET);
        assertArrayEquals(greetFrame(), bytes);
        GbFunction receiving = new GbFunction(FunctionSerializeTest.GREET.name(), 1, call -> "receiver");
        var reader = new GbFunctionCodec(Map.of(receiving.name(), receiving));
        GbFunction decoded = assertInstanceOf(GbFunction.class, reader.deserialize(bytes));
        assertSame(receiving, decoded);
        assertEquals(FunctionSerializeTest.GREET, decoded);
        assertEquals("receiver", decoded.invoke("bob"));
    }

    @Test
    void fsV03RoundTripRecordBindsThisWhenCalled() {
        // examples/function_serialize_test.bas:17-22
        var codec = FunctionSerializeTest.codec();
        var original = FunctionSerializeTest.account("alice", integer(100));
        @SuppressWarnings("unchecked")
        var decoded = (Map<String, Object>) codec.deserialize(codec.serialize(original));
        assertNotSame(original, decoded);
        assertEquals(List.of("name", "balance", "describe"), List.copyOf(decoded.keySet()));
        assertEquals("alice has 100", GbFunction.invokeMethod(decoded, "describe"));
        var second = Map.of("name", "eve", "balance", integer(0), "describe", decoded.get("describe"));
        assertEquals("eve has 0", GbFunction.invokeMethod(second, "describe"));
        assertEquals("alice", decoded.get("name"));
        assertInteger(100, decoded.get("balance"));
        assertEquals("eve", second.get("name"));
        assertInteger(0, second.get("balance"));
        assertEquals("alice", original.get("name"));
        assertInteger(100, original.get("balance"));
    }

    @Test
    void fsV04RejectsAnUnregisteredFunction() {
        // examples/function_serialize_test.bas:9-11, src/eval.c SER_FUNCTION reader
        assertFrameError("deserialize: corrupt or truncated serialized data",
                () -> new GbFunctionCodec(Map.of()).deserialize(greetFrame()));
    }

    @Test
    void fsV05RejectsInvalidTypeHeaderTruncationAndTrailingBytes() {
        // examples/function_serialize_test.bas:9-11,20-21; native deserialize wrapper
        var codec = FunctionSerializeTest.codec();
        assertFrameError("deserialize: argument must be a string", () -> codec.deserialize(integer(0)));
        assertFrameError("deserialize: not a valid serialized value", () -> codec.deserialize(new byte[0]));
        assertFrameError("deserialize: corrupt or truncated serialized data",
                () -> codec.deserialize(HexFormat.of().parseHex("674253030e056772656574")));
        assertFrameError("deserialize: corrupt or truncated serialized data",
                () -> codec.deserialize(HexFormat.of().parseHex("674253030e0567726565740000")));
    }

    @Test
    void fsV06DoesNotSerializeContextOrSupplyThisToABareCall() {
        // examples/function_serialize_test.bas:17-22; native bound-context serialize refusal
        var describe = FunctionSerializeTest.DESCRIBE;
        var bound = describe.bind(FunctionSerializeTest.account("alice", integer(100)));
        assertEquals("alice has 100", bound.invoke());
        assertFrameError("serialize: a function value carrying a bound context cannot be serialized"
                        + " -- the name would travel and the context would not",
                () -> FunctionSerializeTest.codec().serialize(bound));
        assertEquals("this is only bound inside a method call",
                assertThrows(IllegalStateException.class, describe::invoke).getMessage());
    }

    @Test
    void ftV01FunctionGoldenUsesOriginalGbExtension() throws IOException {
        GoldenTestSupport.assertStdout("examples/function_test.gb", FunctionTest::main);
    }

    @Test
    void ftV02AddsExactIntegers() {
        // examples/function_test.gb:1-3
        assertInteger(0, FunctionTest.add(integer(-2), integer(2)));
        assertInteger(9007199254740993L, FunctionTest.add(integer(9007199254740992L), integer(1)));
    }

    @Test
    void ftV03GreetingRetainsTheSpaceWithAnEmptyName() {
        // examples/function_test.gb:5-7
        assertEquals("Hello, ", FunctionTest.greet(""));
    }

    @Test
    void hfV01HelperFunctionsGolden() throws IOException {
        GoldenTestSupport.assertStdout("examples/helper_functions_test.bas", HelperFunctionsTest::main);
    }

    @Test
    void hfV02RemovesOnlyTheFirstMatchAndLeavesMissesUnchanged() {
        // examples/helper_functions_test.bas:1-12
        var inventory = new ArrayList<>(List.of("lamp", "lamp", "key"));
        HelperFunctionsTest.removeValue(inventory, "lamp");
        assertEquals(List.of("lamp", "key"), inventory);
        assertTrue(HelperFunctionsTest.contains(inventory, "lamp"));
        HelperFunctionsTest.removeValue(inventory, "coin");
        assertEquals(List.of("lamp", "key"), inventory);
        var empty = new ArrayList<>();
        HelperFunctionsTest.removeValue(empty, "lamp");
        assertTrue(empty.isEmpty());
        assertTrue(HelperFunctionsTest.contains(List.of(integer(1)), GbNumber.parse("1.0")));
    }

    @Test
    void hfV03FindByReturnsTheFirstMatchingIndexOrNothing() {
        // examples/helper_functions_test.bas:14-17
        var key = Map.of("name", "key");
        assertInteger(1, HelperFunctionsTest.findBy(List.of(Map.of(), key, key), "name", "key"));
        assertInteger(0, HelperFunctionsTest.findBy(List.of(key), "name", "key"));
        assertInteger(1, HelperFunctionsTest.findBy(List.of("not a record", key), "name", "key"));
        assertSame(Missing.NOTHING, HelperFunctionsTest.findBy(List.of(), "name", "key"));
    }

    @Test
    void hfV04JoinsSuffixAndAnswersEmptyOnBothSidesOfTheRange() {
        // examples/helper_functions_test.bas:19-22
        var words = List.of("take", "brass", "key");
        assertEquals("", HelperFunctionsTest.joinFrom(words, integer(-1), " "));
        assertEquals("key", HelperFunctionsTest.joinFrom(words, integer(2), " "));
        assertEquals("", HelperFunctionsTest.joinFrom(words, integer(3), " "));
        assertEquals("", HelperFunctionsTest.joinFrom(words, integer(5), " "));
        assertEquals(List.of("take", "brass", "key"), words);
    }

    @Test
    void hfV05FirstAndRestLeaveInputUnchanged() {
        // examples/helper_functions_test.bas:24-35
        var empty = List.of();
        var one = List.of("solo");
        var words = new ArrayList<>(List.of("take", "brass", "key"));
        assertSame(Missing.NOTHING, HelperFunctionsTest.first(empty));
        assertEquals("solo", HelperFunctionsTest.first(one));
        assertEquals("take", HelperFunctionsTest.first(words));
        assertEquals(List.of(), HelperFunctionsTest.rest(empty));
        assertEquals(List.of(), HelperFunctionsTest.rest(one));
        var rest = HelperFunctionsTest.rest(words);
        assertEquals(List.of("brass", "key"), rest);
        rest.remove(0);
        assertEquals(List.of("take", "brass", "key"), words);
        assertEquals(List.of("solo"), one);
        assertTrue(empty.isEmpty());
    }

    @Test
    void hfV06InvalidArgumentsAreRefusedNotTreatedAsMisses() {
        // examples/helper_functions_test.bas:7,15,20,24,27; runtime input checks
        GbNumber badArray = integer(42);
        assertInvalid("remove_value expects an array", () -> HelperFunctionsTest.removeValue(badArray, "key"));
        assertInvalid("find_by expects array, string, value", () -> HelperFunctionsTest.findBy(badArray, "name", ""));
        assertInvalid("find_by expects array, string, value", () -> HelperFunctionsTest.findBy(List.of(), badArray, ""));
        assertInvalid("join_from expects array, number, string", () -> HelperFunctionsTest.joinFrom(badArray, integer(0), " "));
        assertInvalid("join_from expects array, number, string", () -> HelperFunctionsTest.joinFrom(List.of(), "0", " "));
        assertInvalid("join_from index must be an integer",
                () -> HelperFunctionsTest.joinFrom(List.of("key"), GbNumber.parse("0.5"), " "));
        assertInvalid("first expects an array", () -> HelperFunctionsTest.first(badArray));
        assertInvalid("rest expects an array", () -> HelperFunctionsTest.rest(badArray));
    }

    @Test
    void ltV01LibraryMainIsSilent() throws IOException {
        GoldenTestSupport.assertStdout("examples/library_test.bas", LibraryTest::main);
    }

    @Test
    void ltV02LibraryExportAddsWithoutPrinting() throws IOException {
        // examples/library_test.bas:1-5; examples/use_search_test.bas:2-4
        GoldenTestSupport.assertStdout("examples/library_test.bas",
                args -> assertInteger(15, LibraryTest.add(integer(10), integer(5))));
    }

    @Test
    void ltV03LibraryExportKeepsExactIntegerAndDecimalResults() {
        // examples/library_test.bas:2-4
        assertInteger(0, LibraryTest.add(integer(-5), integer(5)));
        GbNumber sum = LibraryTest.add(GbNumber.parse("0.1"), GbNumber.parse("0.2"));
        assertEquals(GbNumber.Kind.DECIMAL, sum.kind());
        assertEquals("0.3", sum.toString());
    }

    private static boolean rounded(String left, String operator, String right) {
        return FunctionCallComparisonTest.rounded(GbNumber.parse(left), operator, GbNumber.parse(right), 2);
    }

    private static byte[] greetFrame() {
        return HexFormat.of().parseHex("674253030e05677265657400");
    }

    private static GbNumber integer(long value) {
        return GbNumber.integer(value);
    }

    private static void assertInteger(long expected, Object actual) {
        GbNumber number = assertInstanceOf(GbNumber.class, actual);
        assertEquals(GbNumber.Kind.INTEGER, number.kind());
        assertEquals(expected, number.exactValue().longValueExact());
    }

    private static void assertInvalid(String message, Runnable operation) {
        assertEquals(message, assertThrows(IllegalArgumentException.class, operation::run).getMessage());
    }

    private static void assertFrameError(String message, Runnable operation) {
        var error = assertThrows(GbFunctionCodec.FrameException.class, operation::run);
        assertEquals(1003, error.code());
        assertEquals(message, error.getMessage());
    }

    @FunctionalInterface
    private interface IoAction {
        void run() throws IOException;
    }

    private static String captureStderr(IoAction action) throws IOException {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        PrintStream saved = System.err;
        try (PrintStream capture = new PrintStream(bytes, false, StandardCharsets.UTF_8)) {
            System.setErr(capture);
            action.run();
        } finally {
            System.setErr(saved);
        }
        return bytes.toString(StandardCharsets.UTF_8);
    }
}
