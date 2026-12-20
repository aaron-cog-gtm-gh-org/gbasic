package org.gbasic.migration.examples;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.util.List;

import org.gbasic.migration.runtime.GbNumber;
import org.gbasic.migration.runtime.GoldenTestSupport;
import org.gbasic.migration.runtime.Money;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** Golden and branch parity tests for money_test, number_string_modifier_test, print_parens_test, and round_test. */
class NumbersDisplayBatchTest {
    @Test
    void mtestV01MatchesGolden() throws IOException {
        GoldenTestSupport.assertStdout("examples/money_test.bas", MoneyTest::main);
    }

    @Test
    void mtestV02AndV03FalseBranchesOfGreaterCheck() {
        Money price = Money.of("USD", "19.95");
        assertEquals("19.95\n0.00\n19.95\n", capture(out -> MoneyTest.run(price, GbNumber.integer(0), out)));
        assertEquals("19.95\n-1.00\n18.95\n", capture(out -> MoneyTest.run(price, GbNumber.parse("-0.05"), out)));
    }

    @Test
    void modV01MatchesGolden() throws IOException {
        GoldenTestSupport.assertStdout(
                "examples/number_string_modifier_test.bas",
                NumberStringModifierTest::main);
    }

    @Test
    void modV02NumberModifierRefusalBranches() {
        assertThrows(NumberFormatException.class, () -> NumberStringModifierTest.toNumber(""));
        assertThrows(NumberFormatException.class, () -> NumberStringModifierTest.toNumber("   "));
        assertThrows(NumberFormatException.class, () -> NumberStringModifierTest.toNumber("abc"));
        assertThrows(IllegalArgumentException.class, () -> NumberStringModifierTest.toNumber(true));
    }

    @Test
    void pparV01MatchesGolden() throws IOException {
        GoldenTestSupport.assertStdout("examples/print_parens_test.gbas", PrintParensTest::main);
    }

    @Test
    void pparV02AndV03MeanBoundaries() {
        assertThrows(IllegalArgumentException.class, () -> PrintParensTest.mean(List.of()));
        assertThrows(IllegalArgumentException.class, () -> PrintParensTest.mean(null));
        assertEquals("42", PrintParensTest.mean(List.of(GbNumber.integer(42))).toString());
    }

    @Test
    void rndV01MatchesGolden() throws IOException {
        GoldenTestSupport.assertStdout("examples/round_test.bas", RoundTest::main);
    }

    @Test
    void rndV02AndV03CheckMismatchAndRoundEdgeCases() {
        // Mismatch branch of check() (round_test.bas:15-17).
        assertEquals("MISMATCH bad: got 4, want 5\n",
                capture(out -> RoundTest.check("bad", GbNumber.integer(4), GbNumber.integer(5), out)));

        // Exact decimal half-away-from-zero where binary64 2.675 would round down.
        GbNumber roundedDecimal = GbNumber.parse("2.675").round(2);
        assertEquals(GbNumber.Kind.DECIMAL, roundedDecimal.kind());
        assertEquals("2.68", roundedDecimal.toString());

        // Decimal with places >= scale is unchanged; negative places clamped to 0.
        assertEquals("3.14", GbNumber.parse("3.14").round(5).toString());
        assertEquals("4", GbNumber.parse("3.7").round(-2).toString());

        // Large exact integer > 2^53 stays exact.
        GbNumber big = GbNumber.integer(9007199254740993L);
        assertEquals(GbNumber.Kind.INTEGER, big.round(2).kind());
        assertEquals("9007199254740993", big.round(2).toString());

        // Inexact double paths (0 places -> exact integer; positive places -> inexact).
        GbNumber inexactWhole = GbNumber.inexact(-2.5).round();
        assertEquals(GbNumber.Kind.INTEGER, inexactWhole.kind());
        assertEquals("-3", inexactWhole.toString());
        GbNumber inexactPlaces = GbNumber.inexact(3.14159).round(2);
        assertEquals(GbNumber.Kind.INEXACT, inexactPlaces.kind());
        assertEquals("3.14", inexactPlaces.toString());
    }

    private static String capture(java.util.function.Consumer<PrintStream> action) {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (PrintStream out = new PrintStream(bytes, true, StandardCharsets.UTF_8)) {
            action.accept(out);
        }
        return bytes.toString(StandardCharsets.UTF_8);
    }
}
