package com.citi.cosmos.gbasic.money;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.citi.cosmos.gbasic.runtime.CurrencySpec;
import com.citi.cosmos.gbasic.runtime.GbMoney;
import com.citi.cosmos.gbasic.runtime.GbMoneyException;
import com.citi.cosmos.gbasic.runtime.MoneyRegistry;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

/**
 * Source-derived branch and golden-file parity tests for {@link ArithmeticKeepsTheCentsProgram}
 * against {@code examples/money_cookbook/03_arithmetic_keeps_the_cents.bas} and
 * {@code docs/specs/03_arithmetic_keeps_the_cents.md}.
 */
class ArithmeticKeepsTheCentsProgramTest {

    @Test
    void tv01_r01_r02_hundredDollarsDividedByThreeTimesThreeKeepsCents() {
        // 03_arithmetic_keeps_the_cents.bas:8,11
        MoneyRegistry registry = new MoneyRegistry();
        CurrencySpec usd = registry.get("USD");

        GbMoney h = GbMoney.fromText(usd, "100.00");
        assertEquals(100_000_000L, h.scaledUnits());

        GbMoney third = h.divide(3L);
        assertEquals("33.333333", third.toFullText());

        GbMoney back = third.multiply(3L);
        assertEquals("99.999999", back.toFullText());
        assertEquals("100.00", back.format());
    }

    @Test
    void tv02_r03_r04_oneDollarHelperAndDivideBySevenRoundTrip() {
        // 03_arithmetic_keeps_the_cents.bas:12,49-52
        ArithmeticKeepsTheCentsProgram program = new ArithmeticKeepsTheCentsProgram();
        MoneyRegistry registry = new MoneyRegistry();

        GbMoney oneDollar = program.oneDollar(registry);
        assertEquals("USD", oneDollar.currency().code());
        assertEquals(1_000_000L, oneDollar.scaledUnits());
        assertEquals("1.000000", oneDollar.toFullText());

        GbMoney seventh = oneDollar.divide(7L);
        assertEquals("0.142857", seventh.toFullText());

        GbMoney back = seventh.multiply(7L);
        assertEquals("0.999999", back.toFullText());
        assertEquals("1.00", back.format());
    }

    @Test
    void tv03_r05_thirdOfACentInvisibleOnDisplayButRetainedInGuardDigits() {
        // 03_arithmetic_keeps_the_cents.bas:15-19
        MoneyRegistry registry = new MoneyRegistry();
        CurrencySpec usd = registry.get("USD");

        GbMoney cent = GbMoney.fromText(usd, "0.01");
        GbMoney third = cent.divide(3L);

        assertEquals("0.003333", third.toFullText());
        assertEquals("0.00", third.format());

        GbMoney restored = third.multiply(3L);
        assertEquals("0.009999", restored.toFullText());
        assertEquals("0.01", restored.format());
    }

    @Test
    void tv04_r06_largeExactIntegerMultiplicationAboveDoubleSignificand() {
        // 03_arithmetic_keeps_the_cents.bas:22-24
        MoneyRegistry registry = new MoneyRegistry();
        CurrencySpec usd = registry.get("USD");

        GbMoney big = GbMoney.fromText(usd, "50000000000.01");
        assertEquals(50_000_000_000_010_000L, big.scaledUnits());

        GbMoney tripled = big.multiply(3L);
        assertEquals(150_000_000_000_030_000L, tripled.scaledUnits());
        assertEquals("150000000000.03", tripled.format());
        assertEquals("150000000000.030000", tripled.toFullText());
    }

    @Test
    void tv05_r03_r07_stringDisplayRoundingVsMoneyTextFullSerialization() {
        // 03_arithmetic_keeps_the_cents.bas:30-34,49-52
        ArithmeticKeepsTheCentsProgram program = new ArithmeticKeepsTheCentsProgram();
        MoneyRegistry registry = new MoneyRegistry();

        GbMoney third = program.oneDollar(registry).divide(3L);
        assertEquals("0.33", third.format());
        assertEquals("0.333333", third.toFullText());
        assertEquals("1.00", third.multiply(3L).format());
    }

    @Test
    void tv06_r08_r09_r10a_r11_overflowCeilingRaisesExactOutOfRangeMessage() {
        // 03_arithmetic_keeps_the_cents.bas:38-46
        MoneyRegistry registry = new MoneyRegistry();
        CurrencySpec usd = registry.get("USD");

        GbMoney ceiling = GbMoney.fromText(usd, "9223372036854.77");
        GbMoney cent = GbMoney.fromText(usd, "0.01");
        assertEquals(9_223_372_036_854_770_000L, ceiling.scaledUnits());

        GbMoneyException ex = assertThrows(GbMoneyException.class, () -> ceiling.add(cent));
        assertEquals("money value is out of range", ex.getMessage());

        String output = new ArithmeticKeepsTheCentsProgram().execute();
        assertEquals(
                "\npast the ceiling: money value is out of range\n",
                output.substring(output.length() - "\npast the ceiling: money value is out of range\n".length()));
    }

    @Test
    void tv07_r08_r10b_exactMaxScaledUnitSucceedsAndOneUnitPastOverflows() {
        // 03_arithmetic_keeps_the_cents.bas:38-45 (boundary around Long.MAX_VALUE)
        MoneyRegistry registry = new MoneyRegistry();
        CurrencySpec usd = registry.get("USD");

        GbMoney ceiling = GbMoney.fromText(usd, "9223372036854.77");
        GbMoney atMax = ceiling.add(GbMoney.fromText(usd, "0.005807"));
        assertEquals(Long.MAX_VALUE, atMax.scaledUnits());
        assertEquals("9223372036854.775807", atMax.toFullText());

        GbMoneyException ex =
                assertThrows(
                        GbMoneyException.class,
                        () -> ceiling.add(GbMoney.fromText(usd, "0.005808")));
        assertEquals("money value is out of range", ex.getMessage());
    }

    @Test
    void tv08_r01_through_r11_matchesGoldenOutputByteForByteAndIsIdempotent() throws IOException {
        // 03_arithmetic_keeps_the_cents.bas:1-52 vs examples/money_cookbook/03_arithmetic_keeps_the_cents.out
        Path goldenPath = resolveGoldenPath();
        String expected = Files.readString(goldenPath, StandardCharsets.UTF_8);

        ArithmeticKeepsTheCentsProgram program = new ArithmeticKeepsTheCentsProgram();
        String firstRun = program.execute();
        String secondRun = program.execute();

        assertEquals(expected, firstRun);
        assertEquals(expected, secondRun);

        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        try (PrintStream ps = new PrintStream(baos, true, StandardCharsets.UTF_8)) {
            program.run(ps);
        }
        assertEquals(expected, baos.toString(StandardCharsets.UTF_8));
    }

    private static Path resolveGoldenPath() {
        Path fromJavaDir = Path.of("../examples/money_cookbook/03_arithmetic_keeps_the_cents.out");
        if (Files.exists(fromJavaDir)) {
            return fromJavaDir;
        }
        return Path.of("examples/money_cookbook/03_arithmetic_keeps_the_cents.out");
    }
}
