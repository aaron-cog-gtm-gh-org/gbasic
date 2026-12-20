package org.gbasic.migration.examples;

import org.gbasic.migration.runtime.GbNumber;
import org.gbasic.migration.runtime.GbStrings;
import org.gbasic.migration.runtime.GbText;
import org.gbasic.migration.runtime.GoldenTestSupport;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;

import static org.gbasic.migration.examples.ComparisonLensTest.Operator.*;
import static org.junit.jupiter.api.Assertions.*;

class SyntaxMissingWave17ParityTest {
    @Test
    void abV01BuiltinsPrintValuesNotRewrittenSource() throws Exception {
        // examples/add_uses_builtins_test.bas:1-5
        Path repo = Path.of(System.getProperty("gbasic.repo.root"));
        GoldenTestSupport.assertStdoutAgainst(
                repo.resolve("java/src/test/resources/wave-0-17/add_uses_builtins_runtime.out"),
                AddUsesBuiltinsTest::main, "ignored");
    }

    @Test
    void auV01UndefinedFunctionStopsBeforePrintingOrApplyingModifier() throws Exception {
        // examples/add_uses_test.bas:1-5
        var builder = new ProcessBuilder(
                Path.of(System.getProperty("java.home"), "bin", "java").toString(), "-cp",
                Path.of(AddUsesTest.class.getProtectionDomain().getCodeSource().getLocation().toURI()).toString(),
                AddUsesTest.class.getName(), "ignored");
        builder.environment().keySet().removeAll(List.of("JDK_JAVA_OPTIONS", "JAVA_TOOL_OPTIONS", "_JAVA_OPTIONS"));
        var command = builder.start();
        assertEquals("", new String(command.getInputStream().readAllBytes(), StandardCharsets.UTF_8));
        assertEquals("runtime error at examples/add_uses_test.bas:2:5: undefined function: add -- "
                        + "no function, library function or builtin of that name is in scope at this call "
                        + "(has_builtin(\"add\") asks without raising)\n",
                new String(command.getErrorStream().readAllBytes(), StandardCharsets.UTF_8));
        assertEquals(1, command.waitFor());
    }

    @Test
    void phV01CallsLensAndAssignmentMatchGolden() throws Exception {
        GoldenTestSupport.assertStdout("examples/comparison_lens_parser_hardening_test.bas",
                ComparisonLensParserHardeningTest::main);
    }

    @Test
    void phV02AllFalseBranchesSkipTheirLines() {
        // examples/comparison_lens_parser_hardening_test.bas:9-27
        var bytes = new ByteArrayOutputStream();
        ComparisonLensParserHardeningTest.run(new PrintStream(bytes), "", "17");
        assertEquals("", bytes.toString(StandardCharsets.UTF_8));
    }

    @Test
    void clV01AllLensesMatchGolden() throws Exception {
        GoldenTestSupport.assertStdout("examples/comparison_lens_test.bas", ComparisonLensTest::main);
    }

    @ParameterizedTest
    @EnumSource(ComparisonLensTest.Operator.class)
    void clV02OrderAndRounding(ComparisonLensTest.Operator op) {
        // examples/comparison_lens_test.bas:1-7,17-41
        var negative = GbNumber.parse("-1.235");
        var positive = GbNumber.parse("1.235");
        var roundNegative = GbNumber.parse("-1.24");
        var roundPositive = GbNumber.parse("1.24");
        assertEquals(new BigDecimal("-1.24"), ComparisonLensTest.round(negative, 2));
        assertEquals(new BigDecimal("1.24"), ComparisonLensTest.round(positive, 2));
        assertEquals(op == NE || op == LT || op == LE || op == NOT_GT,
                ComparisonLensTest.rounded(negative, roundPositive, 2, op));
        assertEquals(op == NE || op == GT || op == GE || op == NOT_LT,
                ComparisonLensTest.rounded(positive, roundNegative, 2, op));
        assertEquals(op != NE && op != LT && op != GT,
                ComparisonLensTest.rounded(positive, roundPositive, 2, op));
    }

    @Test
    void clV03DistinctTextAndReversedCalendarPairsDoNotMatch() {
        // examples/comparison_lens_test.bas:9-15,43-65
        assertFalse(ComparisonLensTest.caseless("Bob", "alice"));
        assertTrue(ComparisonLensTest.caseless("Bob", "bob"));
        var later = ComparisonLensTest.date("2027-06-16");
        var earlier = ComparisonLensTest.date("2026-05-15 14:30:20");
        assertFalse(ComparisonLensTest.day(later).isBefore(ComparisonLensTest.day(earlier)));
        assertFalse(ComparisonLensTest.month(later).isBefore(ComparisonLensTest.month(earlier)));
        assertFalse(ComparisonLensTest.year(later).isBefore(ComparisonLensTest.year(earlier)));
        assertNotEquals(ComparisonLensTest.day(earlier), ComparisonLensTest.day(later));
        assertNotEquals(ComparisonLensTest.month(earlier), ComparisonLensTest.month(later));
        assertNotEquals(ComparisonLensTest.year(earlier), ComparisonLensTest.year(later));
    }

    @Test
    void meV01ClauseAndLiteralOutputsMatchGolden() throws Exception {
        GoldenTestSupport.assertStdout("examples/modifier_escape_test.bas", ModifierEscapeTest::main);
    }

    @Test
    void meV02ByteBoundariesAndUnmatchedReport() {
        // examples/modifier_escape_test.bas:22-44
        assertEquals("", ModifierEscapeTest.codes(""));
        assertEquals("97", ModifierEscapeTest.codes("a"));
        assertEquals("240,159,152,128", ModifierEscapeTest.codes("😀"));
        var bytes = new ByteArrayOutputStream();
        ModifierEscapeTest.report(new PrintStream(bytes), "different", "", "a");
        assertEquals("different clause=[] literal=[97] identical=false\n",
                bytes.toString(StandardCharsets.UTF_8));
    }

    @Test
    void meV03RawClauseAndDecodedSeparatorsAreEquivalent() {
        // examples/modifier_escape_test.bas:51-76,81-100
        String clause = ModifierEscapeTest.decodeClause("\\\"\\\\\\n\\t\\u{263A}");
        assertEquals("\"\\\n\t☺", clause);
        assertEquals(List.of("first", "second"), GbText.split("first" + clause + "second", clause));
        assertEquals(List.of("one", "two", "three"),
                GbText.split("one\ntwo\nthree", ModifierEscapeTest.decodeClause("\\n")));
        assertEquals("\r\f", ModifierEscapeTest.decodeClause("\\r\\f"));
        assertThrows(IllegalArgumentException.class, () -> ModifierEscapeTest.decodeClause("\\"));
        assertThrows(IllegalArgumentException.class, () -> ModifierEscapeTest.decodeClause("\\u{D800}"));
        assertThrows(IllegalArgumentException.class, () -> ModifierEscapeTest.decodeClause("\\u{no}"));
        assertEquals("\\x", ModifierEscapeTest.decodeClause("\\x"));
    }

    @Test
    void mlV01LibraryResolutionMatchesGoldenAndWarnings() throws Exception {
        GoldenTestSupport.assertStdout("examples/modifier_library_regression_test.bas",
                ModifierLibraryRegressionTest::main);
        var diagnostics = new ByteArrayOutputStream();
        ModifierLibraryRegressionTest.run(new PrintStream(new ByteArrayOutputStream()), new PrintStream(diagnostics));
        assertEquals("warning: local modifier 'marker' overrides modifier from library 'imported_base'"
                        + " at examples/modifier_library_regression_test.bas:63:5 [2102]\n"
                        + "warning: modifier 'pick' from library 'second_mods' overrides modifier from library "
                        + "'first_mods' at examples/modifier_library_regression_test.bas:70:5 [2102]\n",
                diagnostics.toString(StandardCharsets.UTF_8));
    }

    @Test
    void mlV02PrivateFirstLastQualifiedAndLocalAssignmentResolution() {
        // examples/modifier_library_regression_test.bas:1-29,44-71
        var diagnostics = new ByteArrayOutputStream();
        var mods = new ModifierLibraryRegressionTest.Assignments(new PrintStream(diagnostics));
        mods.load("private_mods", "whisper", false, s -> s.toLowerCase(Locale.ROOT));
        assertThrows(ModifierLibraryRegressionTest.MissingModifier.class,
                () -> mods.apply(null, "whisper", "HELLO", 53));
        mods.load("exported_mods", "shout", true, s -> s.toUpperCase(Locale.ROOT));
        assertEquals("HELLO", mods.apply(null, "shout", "hello", 60));
        mods.load("imported_base", "marker", true, s -> s.toUpperCase(Locale.ROOT));
        mods.load("first_mods", "pick", true, ignored -> "first");
        assertEquals("first", mods.apply(null, "pick", "ignored", 70));
        mods.load("second_mods", "pick", true, ignored -> "second");
        assertEquals("LOCAL", mods.apply("imported_base", "marker", "local", 67));
        mods.local("marker", s -> s.toLowerCase(Locale.ROOT), 63);
        assertEquals("local", mods.apply(null, "marker", "LOCAL", 67));
        assertEquals("first", mods.apply("first_mods", "pick", "ignored", 70));
        assertEquals("second", mods.apply(null, "pick", "ignored", 70));
        assertEquals("second", mods.apply(null, "pick", "ignored", 70));
        assertEquals(2, diagnostics.toString(StandardCharsets.UTF_8).lines().count());
    }

    @Test
    void mlV03LibraryComparisonsAreDistinct() {
        // examples/modifier_library_regression_test.bas:31-41,73-79
        assertTrue(ModifierLibraryRegressionTest.matches("text", "Joe", "joe"));
        assertFalse(ModifierLibraryRegressionTest.matches("stricttext", "Joe", "joe"));
        assertTrue(ModifierLibraryRegressionTest.matches("stricttext", "Joe", "Joe"));
        assertFalse(ModifierLibraryRegressionTest.matches("text", "Joe", "Bob"));
    }

    @Test
    void msV01StringHelpersMatchGolden() throws Exception {
        GoldenTestSupport.assertStdout("examples/modifier_string_helpers_test.bas",
                ModifierStringHelpersTest::main);
    }

    @Test
    void msV02WhitespaceVersusExplicitSeparatorAndUnicodeLength() {
        // examples/modifier_string_helpers_test.bas:1-9,14-15
        assertEquals("x\u0000", GbText.trim(" \tx\u0000 "));
        assertEquals(List.of("apple", "banana"), GbText.split(" \tapple  banana\n"));
        assertEquals(List.of(), GbText.split(" \t\n"));
        assertEquals(List.of("", "a", "", ""), GbText.split(",a,,", ","));
        assertThrows(IllegalArgumentException.class, () -> GbText.split("a", ""));
        assertEquals(1, GbStrings.codepointLength("😀"));
    }

    @Test
    void msV03JoinOnlyInsertsSeparatorsBetweenElements() {
        // examples/modifier_string_helpers_test.bas:11-12
        assertEquals("", GbText.join(List.of(), ", "));
        assertEquals("apple", GbText.join(List.of("apple"), ", "));
        assertEquals("apple, banana", GbText.join(List.of("apple", "banana"), ", "));
    }
}
