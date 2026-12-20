package com.citi.cosmos.gbasic.money;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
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
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * Source-derived unit and golden-file regression tests for {@link ExactByConstructionProgram}.
 *
 * <p>Covers every Test Vector (TV01-TV11) and Rule ID (R01-R12) from
 * {@code docs/specs/01_exact_by_construction.md} and
 * {@code examples/money_cookbook/01_exact_by_construction.bas}.
 */
class ExactByConstructionProgramTest {

    private CurrencySpec usd;

    @BeforeEach
    void setUp() {
        usd = new MoneyRegistry().get("USD");
    }

    @Test
    void tv01_r01_fromTextParsesExactDecimalToStorageScale() {
        // examples/money_cookbook/01_exact_by_construction.bas:9-10
        GbMoney price = GbMoney.fromText(usd, "19.95");
        assertEquals(19_950_000L, price.scaledUnits());
        assertEquals("19.950000", price.toFullText());
        assertEquals("19.95", price.format());
    }

    @Test
    void tv02_r02_fromLiteralParsesExactDecimal() {
        // examples/money_cookbook/01_exact_by_construction.bas:14-15
        GbMoney same = GbMoney.fromLiteral(usd, new BigDecimal("19.95"));
        assertEquals(19_950_000L, same.scaledUnits());
        assertEquals("19.950000", same.toFullText());
        assertEquals("19.95", same.format());
    }

    @Test
    void tv03_r03_textAndLiteralConstructionAreIdentical() {
        // examples/money_cookbook/01_exact_by_construction.bas:16
        GbMoney price = GbMoney.fromText(usd, "19.95");
        GbMoney same = GbMoney.fromLiteral(usd, new BigDecimal("19.95"));
        assertTrue(price.sameValue(same));
        assertEquals("true", GbFormat.formatBool(price.sameValue(same)));
    }

    @Test
    void tv04_r04_r05_addingOneCentOneThousandTimesIsExactTenDollars() {
        // examples/money_cookbook/01_exact_by_construction.bas:19-27
        GbMoney total = ExactByConstructionProgram.accumulateExactCents(usd, 1000);
        assertEquals(10_000_000L, total.scaledUnits());
        assertEquals("10.000000", total.toFullText());
        assertEquals("10.00", total.format());
    }

    @Test
    void tv05_r06_binary64DoubleLoopExhibitsExpectedDrift() {
        // examples/money_cookbook/01_exact_by_construction.bas:29-35
        double approx = ExactByConstructionProgram.accumulateDoubleDrift(1000);
        assertNotEquals(10.0, approx);
        assertEquals("9.999999999999831", GbFormat.formatDouble(approx));
    }

    @Test
    void tv06_r07_subCentGuardDigitsStoredExactlyWhileDisplayRoundsHalfEven() {
        // examples/money_cookbook/01_exact_by_construction.bas:42-43
        GbMoney fuel = GbMoney.fromText(usd, "3.459");
        assertEquals(3_459_000L, fuel.scaledUnits());
        assertEquals("3.459000", fuel.toFullText());
        assertEquals("3.46", fuel.format());
    }

    @Test
    void tv07_r08_scalarMultiplicationPreservesGuardDigits() {
        // examples/money_cookbook/01_exact_by_construction.bas:44
        GbMoney fuel = GbMoney.fromText(usd, "3.459");
        GbMoney tenGallons = fuel.multiply(10);
        assertEquals(34_590_000L, tenGallons.scaledUnits());
        assertEquals("34.590000", tenGallons.toFullText());
        assertEquals("34.59", tenGallons.format());
    }

    @Test
    void tv08_r09_r10_r11_excessAuthoredPrecisionIsRejectedAndTrapped() {
        // examples/money_cookbook/01_exact_by_construction.bas:51-57
        String expectedMessage =
                "USD: money text has more decimal places than the currency can store (USD stores 6)";

        GbMoneyException ex = assertThrows(
                GbMoneyException.class, () -> GbMoney.fromText(usd, "1.23456789"));
        assertEquals(expectedMessage, ex.getMessage());

        String trapped = ExactByConstructionProgram.tryAuthoredText(usd, "1.23456789");
        assertEquals(expectedMessage, trapped);
    }

    @Test
    void tv09_r09_r10_boundaryAtSixDecimalPlacesAcceptedAndSevenRejected() {
        // examples/money_cookbook/01_exact_by_construction.bas:51-56 (boundary & false branch)
        assertNull(ExactByConstructionProgram.tryAuthoredText(usd, "1.234567"));
        GbMoney atLimit = GbMoney.fromText(usd, "1.234567");
        assertEquals(1_234_567L, atLimit.scaledUnits());
        assertEquals("1.234567", atLimit.toFullText());
        assertEquals("1.23", atLimit.format());

        String sevenDigitsError = ExactByConstructionProgram.tryAuthoredText(usd, "1.2345678");
        assertEquals(
                "USD: money text has more decimal places than the currency can store (USD stores 6)",
                sevenDigitsError);
    }

    @Test
    void tv10_r12_computedExpressionRoundsHalfEvenToStorageAndDisplayScale() {
        // examples/money_cookbook/01_exact_by_construction.bas:58-59
        GbMoney computed = ExactByConstructionProgram.computeFromProduct(
                usd, new BigDecimal("19.95"), new BigDecimal("1.08"));
        assertEquals(21_546_000L, computed.scaledUnits());
        assertEquals("21.546000", computed.toFullText());
        assertEquals("21.55", computed.format());

        GbMoney roundedExcess = GbMoney.fromComputed(usd, new BigDecimal("1.23456789"));
        assertEquals("1.234568", roundedExcess.toFullText());
        assertEquals("1.23", roundedExcess.format());
    }

    @Test
    void tv11_r01ToR12_matchesNativeGoldenFileByteForByte() throws IOException {
        // examples/money_cookbook/01_exact_by_construction.out
        Path goldenPath = resolveGoldenPath();
        String expectedGolden = Files.readString(goldenPath, StandardCharsets.UTF_8);

        ExactByConstructionProgram program = new ExactByConstructionProgram();
        assertEquals(expectedGolden, program.execute());

        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        program.run(new PrintStream(baos, true, StandardCharsets.UTF_8));
        assertEquals(expectedGolden, baos.toString(StandardCharsets.UTF_8));
    }

    private static Path resolveGoldenPath() {
        Path fromJavaDir = Path.of("../examples/money_cookbook/01_exact_by_construction.out");
        if (Files.exists(fromJavaDir)) {
            return fromJavaDir;
        }
        return Path.of("examples/money_cookbook/01_exact_by_construction.out");
    }
}
