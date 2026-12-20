package com.citi.cosmos.gbasic.money;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.citi.cosmos.gbasic.runtime.CurrencySpec;
import com.citi.cosmos.gbasic.runtime.GbFormat;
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
 * Source-derived JUnit 5 tests for {@link CurrenciesProgram} covering every Test Vector
 * ({@code TV-01}..{@code TV-13}) and Rule ID ({@code 02_CURRENCIES-R01}..{@code R18}) in
 * {@code docs/specs/02_currencies.md}.
 */
class CurrenciesProgramTest {

    private static Path resolveGoldenPath() {
        Path fromJavaDir = Path.of("..", "examples", "money_cookbook", "02_currencies.out");
        if (Files.isRegularFile(fromJavaDir)) {
            return fromJavaDir;
        }
        return Path.of("examples", "money_cookbook", "02_currencies.out");
    }

    @Test
    void tv01_r01_r05_usdConstructionAndFormatting() {
        // examples/money_cookbook/02_currencies.bas:8,13
        MoneyRegistry registry = new MoneyRegistry();
        CurrencySpec usd = registry.get("USD");
        assertEquals(2, usd.minorExponent());
        assertEquals(6, usd.storageScale());

        GbMoney u = GbMoney.fromText(usd, "19.95");
        assertEquals(19_950_000L, u.scaledUnits());
        assertEquals("19.95", u.format());

        String[] lines = new CurrenciesProgram().execute().split("\n", -1);
        assertEquals("USD 19.95", lines[0]);
    }

    @Test
    void tv02_r02_r06_eurConstructionAndFormatting() {
        // examples/money_cookbook/02_currencies.bas:9,14
        MoneyRegistry registry = new MoneyRegistry();
        CurrencySpec eur = registry.get("EUR");
        assertEquals(2, eur.minorExponent());
        assertEquals(6, eur.storageScale());

        GbMoney e = GbMoney.fromText(eur, "19.95");
        assertEquals(19_950_000L, e.scaledUnits());
        assertEquals("19.95", e.format());

        String[] lines = new CurrenciesProgram().execute().split("\n", -1);
        assertEquals("EUR 19.95", lines[1]);
    }

    @Test
    void tv03_r03_r07_jpyZeroMinorUnitFormattingAndAlignment() {
        // examples/money_cookbook/02_currencies.bas:10,15
        MoneyRegistry registry = new MoneyRegistry();
        CurrencySpec jpy = registry.get("JPY");
        assertEquals(0, jpy.minorExponent());
        assertEquals(4, jpy.storageScale());

        GbMoney j = GbMoney.fromText(jpy, "1995");
        assertEquals(19_950_000L, j.scaledUnits());
        assertEquals("1995", j.format());

        String[] lines = new CurrenciesProgram().execute().split("\n", -1);
        assertEquals("JPY 1995     <- no decimal places", lines[2]);
    }

    @Test
    void tv04_r04_r08_kwdThreeMinorUnitsFormattingAndAlignment() {
        // examples/money_cookbook/02_currencies.bas:11,16
        MoneyRegistry registry = new MoneyRegistry();
        CurrencySpec kwd = registry.get("KWD");
        assertEquals(3, kwd.minorExponent());
        assertEquals(7, kwd.storageScale());

        GbMoney k = GbMoney.fromText(kwd, "19.950");
        assertEquals(199_500_000L, k.scaledUnits());
        assertEquals("19.950", k.format());

        String[] lines = new CurrenciesProgram().execute().split("\n", -1);
        assertEquals("KWD 19.950  <- three", lines[3]);
    }

    @Test
    void tv05_r09_r14_blankSeparatorLines() {
        // examples/money_cookbook/02_currencies.bas:19,40
        String[] lines = new CurrenciesProgram().execute().split("\n", -1);
        assertEquals("", lines[4]);
        assertEquals("", lines[8]);
    }

    @Test
    void tv06_r10_crossCurrencyAdditionRaisesAndIsTrapped() {
        // examples/money_cookbook/02_currencies.bas:20-25
        MoneyRegistry registry = new MoneyRegistry();
        GbMoney u = GbMoney.fromText(registry.get("USD"), "19.95");
        GbMoney e = GbMoney.fromText(registry.get("EUR"), "19.95");

        GbMoneyException ex = assertThrows(GbMoneyException.class, () -> u.add(e));
        assertEquals("cannot add money in different currencies (USD and EUR)", ex.getMessage());

        String[] lines = new CurrenciesProgram().execute().split("\n", -1);
        assertEquals("USD + EUR : cannot add money in different currencies (USD and EUR)", lines[5]);
    }

    @Test
    void tv07_r11_crossCurrencyOrderingRaisesAndIsTrapped() {
        // examples/money_cookbook/02_currencies.bas:26-30
        MoneyRegistry registry = new MoneyRegistry();
        GbMoney u = GbMoney.fromText(registry.get("USD"), "19.95");
        GbMoney e = GbMoney.fromText(registry.get("EUR"), "19.95");

        GbMoneyException ex = assertThrows(GbMoneyException.class, () -> u.compareTo(e));
        assertEquals("cannot order money in different currencies (USD and EUR)", ex.getMessage());

        String[] lines = new CurrenciesProgram().execute().split("\n", -1);
        assertEquals("USD < EUR : cannot order money in different currencies (USD and EUR)", lines[6]);
    }

    @Test
    void tv08_r12_r13_crossCurrencyEqualityReturnsFalseWithoutThrowing() {
        // examples/money_cookbook/02_currencies.bas:31,36
        MoneyRegistry registry = new MoneyRegistry();
        GbMoney u = GbMoney.fromText(registry.get("USD"), "19.95");
        GbMoney e = GbMoney.fromText(registry.get("EUR"), "19.95");
        GbMoney uSame = GbMoney.fromText(registry.get("USD"), "19.95");

        assertFalse(u.sameValue(e));
        assertFalse(u.equals(e));
        assertTrue(u.sameValue(uSame));
        assertEquals("false", GbFormat.formatBool(u.sameValue(e)));

        String[] lines = new CurrenciesProgram().execute().split("\n", -1);
        assertEquals("USD = EUR : false", lines[7]);
    }

    @Test
    void tv09_r15_registerWithdrawnCurrencyItlIncreasesCountFrom178To179() {
        // examples/money_cookbook/02_currencies.bas:41
        MoneyRegistry registry = new MoneyRegistry();
        assertEquals(178, registry.currencies().size());
        assertThrows(GbMoneyException.class, () -> registry.get("ITL"));

        CurrencySpec itl = registry.register("ITL", 0);
        assertEquals("ITL", itl.code());
        assertEquals(0, itl.minorExponent());
        assertEquals(4, itl.storageScale());
        assertEquals(179, registry.currencies().size());

        // Re-registering ITL updates in place without duplicating entries
        registry.register("ITL", 0);
        assertEquals(179, registry.currencies().size());
    }

    @Test
    void tv10_r16_r17_registeredItlMoneyConstructionAndFormatting() {
        // examples/money_cookbook/02_currencies.bas:42-43
        MoneyRegistry registry = new MoneyRegistry();
        registry.register("ITL", 0);
        GbMoney lira = GbMoney.fromText(registry.get("ITL"), "1000");

        assertEquals(10_000_000L, lira.scaledUnits());
        assertEquals("1000", lira.format());

        String[] lines = new CurrenciesProgram().execute().split("\n", -1);
        assertEquals("registered ITL: 1000", lines[9]);
    }

    @Test
    void tv11_r18_currenciesKnownCountIs179() {
        // examples/money_cookbook/02_currencies.bas:44-45
        String[] lines = new CurrenciesProgram().execute().split("\n", -1);
        assertEquals("currencies known: 179", lines[10]);
        assertEquals(12, lines.length); // 11 lines + trailing empty element from final LF
        assertEquals("", lines[11]);
    }

    @Test
    void tv12_r15_r18_repeatedExecutionsUseFreshRegistryAndStayDeterministic() {
        // CONVENTIONS.md §2 — fresh MoneyRegistry per execute() call
        CurrenciesProgram program = new CurrenciesProgram();
        String first = program.execute();
        String second = program.execute();

        assertEquals(first, second);
        assertTrue(second.endsWith("currencies known: 179\n"));
    }

    @Test
    void tv13_goldenFileByteExactParity() throws IOException {
        // examples/money_cookbook/02_currencies.bas:1-45 vs 02_currencies.out
        Path goldenPath = resolveGoldenPath();
        String expectedGolden = Files.readString(goldenPath, StandardCharsets.UTF_8);

        CurrenciesProgram program = new CurrenciesProgram();
        assertEquals(expectedGolden, program.execute());

        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        try (PrintStream ps = new PrintStream(baos, true, StandardCharsets.UTF_8)) {
            program.run(ps);
        }
        assertEquals(expectedGolden, baos.toString(StandardCharsets.UTF_8));
    }
}
