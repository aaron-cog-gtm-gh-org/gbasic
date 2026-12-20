package com.citi.cosmos.gbasic.money;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.citi.cosmos.gbasic.runtime.CurrencySpec;
import com.citi.cosmos.gbasic.runtime.GbFormat;
import com.citi.cosmos.gbasic.runtime.GbMoney;
import com.citi.cosmos.gbasic.runtime.GbMoneyException;
import com.citi.cosmos.gbasic.runtime.MoneyAllocator;
import com.citi.cosmos.gbasic.runtime.MoneyRegistry;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * Source-derived branch and golden-file regression tests for {@link SplittingABillProgram}
 * covering every Test Vector (TV01-TV10) and Rule ID (R01-R11) in
 * {@code docs/specs/04_splitting_a_bill.md}.
 */
class SplittingABillProgramTest {

    // TV01 / 04_splitting_a_bill-R01 (examples/money_cookbook/04_splitting_a_bill.bas:8-9)
    @Test
    void tv01_r01_usdBillInitialization() {
        MoneyRegistry registry = new MoneyRegistry();
        CurrencySpec usd = registry.get("USD");
        GbMoney bill = GbMoney.fromText(usd, "100.00");

        assertEquals("USD", bill.currency().code());
        assertEquals(2, bill.currency().minorExponent());
        assertEquals(6, bill.currency().storageScale());
        assertEquals(100_000_000L, bill.scaledUnits());
        assertEquals("100.00", bill.format());
        assertEquals("100.000000", bill.toFullText());
    }

    // TV02 / 04_splitting_a_bill-R02 (examples/money_cookbook/04_splitting_a_bill.bas:11-12)
    @Test
    void tv02_r02_equalThreeWayUsdAllocation() {
        MoneyRegistry registry = new MoneyRegistry();
        GbMoney bill = GbMoney.fromText(registry.get("USD"), "100.00");

        List<GbMoney> parts = MoneyAllocator.allocate(bill, 3);
        assertEquals(3, parts.size());
        assertEquals("33.34", parts.get(0).format());
        assertEquals("33.33", parts.get(1).format());
        assertEquals("33.33", parts.get(2).format());
        assertEquals("[33.34,33.33,33.33]", GbFormat.formatMoneyList(parts));

        String[] lines = new SplittingABillProgram().execute().split("\n", -1);
        assertEquals("100.00 three ways: [33.34,33.33,33.33]", lines[0]);
    }

    // TV03 / 04_splitting_a_bill-R03 (examples/money_cookbook/04_splitting_a_bill.bas:17-21)
    @Test
    void tv03_r03_equalSplitSumConservation() {
        MoneyRegistry registry = new MoneyRegistry();
        CurrencySpec usd = registry.get("USD");
        GbMoney bill = GbMoney.fromText(usd, "100.00");

        List<GbMoney> parts = MoneyAllocator.allocate(bill, 3);
        GbMoney total = GbMoney.fromText(usd, "0.00");
        for (GbMoney p : parts) {
            total = total.add(p);
        }
        assertTrue(total.sameValue(bill));
        assertEquals(100_000_000L, total.scaledUnits());
        assertEquals("100.00", total.format());

        String[] lines = new SplittingABillProgram().execute().split("\n", -1);
        assertEquals("  they sum to:     100.00", lines[1]);
    }

    // TV04 / 04_splitting_a_bill-R04, R05 (examples/money_cookbook/04_splitting_a_bill.bas:24-26)
    @Test
    void tv04_r04_r05_weightedOneOneTwoAllocation() {
        MoneyRegistry registry = new MoneyRegistry();
        CurrencySpec usd = registry.get("USD");
        GbMoney bill = GbMoney.fromText(usd, "100.00");

        List<GbMoney> shares = MoneyAllocator.allocate(bill, new long[] {1L, 1L, 2L});
        assertEquals(3, shares.size());
        assertEquals("[25.00,25.00,50.00]", GbFormat.formatMoneyList(shares));
        GbMoney sum = shares.stream().reduce(GbMoney.fromText(usd, "0.00"), GbMoney::add);
        assertTrue(sum.sameValue(bill));

        String[] lines = new SplittingABillProgram().execute().split("\n", -1);
        assertEquals("", lines[2]);
        assertEquals("split 1:1:2      : [25.00,25.00,50.00]", lines[3]);
    }

    // TV05 / 04_splitting_a_bill-R06 (examples/money_cookbook/04_splitting_a_bill.bas:27-28)
    @Test
    void tv05_r06_weightedSixAndOneAllocation() {
        MoneyRegistry registry = new MoneyRegistry();
        GbMoney bill = GbMoney.fromText(registry.get("USD"), "100.00");

        List<GbMoney> awkward = MoneyAllocator.allocate(bill, new long[] {1L, 1L, 1L, 1L, 1L, 1L, 7L});
        assertEquals(7, awkward.size());
        assertEquals("[7.70,7.70,7.69,7.69,7.69,7.69,53.84]", GbFormat.formatMoneyList(awkward));

        String[] lines = new SplittingABillProgram().execute().split("\n", -1);
        assertEquals("split six and one: [7.70,7.70,7.69,7.69,7.69,7.69,53.84]", lines[4]);
    }

    // TV06 / 04_splitting_a_bill-R07 (examples/money_cookbook/04_splitting_a_bill.bas:29-33)
    @Test
    void tv06_r07_weightedSumConservationAndExactEquality() {
        MoneyRegistry registry = new MoneyRegistry();
        CurrencySpec usd = registry.get("USD");
        GbMoney bill = GbMoney.fromText(usd, "100.00");

        List<GbMoney> awkward = MoneyAllocator.allocate(bill, new long[] {1L, 1L, 1L, 1L, 1L, 1L, 7L});
        GbMoney t2 = GbMoney.fromText(usd, "0.00");
        for (GbMoney p : awkward) {
            t2 = t2.add(p);
        }
        assertTrue(t2.sameValue(bill));
        assertEquals("true", GbFormat.formatBool(t2.sameValue(bill)));

        String[] lines = new SplittingABillProgram().execute().split("\n", -1);
        assertEquals("  still exact:     true", lines[5]);
    }

    // TV07 / 04_splitting_a_bill-R08, R09 (examples/money_cookbook/04_splitting_a_bill.bas:36-39)
    @Test
    void tv07_r08_r09_zeroDecimalJpyThreeWayAllocation() {
        MoneyRegistry registry = new MoneyRegistry();
        CurrencySpec jpy = registry.get("JPY");
        GbMoney y = GbMoney.fromText(jpy, "100");

        assertEquals(0, y.currency().minorExponent());
        assertEquals(4, y.currency().storageScale());
        assertEquals(1_000_000L, y.scaledUnits());

        List<GbMoney> yenParts = MoneyAllocator.allocate(y, 3);
        assertEquals(3, yenParts.size());
        assertEquals("[34,33,33]", GbFormat.formatMoneyList(yenParts));
        GbMoney sum = yenParts.stream().reduce(GbMoney.fromText(jpy, "0"), GbMoney::add);
        assertTrue(sum.sameValue(y));

        String[] lines = new SplittingABillProgram().execute().split("\n", -1);
        assertEquals("", lines[6]);
        assertEquals("JPY 100 three ways: [34,33,33]", lines[7]);
    }

    // TV08 / 04_splitting_a_bill-R10 (src/eval.c:40017-40064)
    @Test
    void tv08_r10_allocationEdgeCasesZeroWeightNegativeAndGuardFraction() {
        MoneyRegistry registry = new MoneyRegistry();
        CurrencySpec usd = registry.get("USD");

        // (a) Zero-weight slot is skipped when distributing remainder cents
        GbMoney bill = GbMoney.fromText(usd, "100.00");
        List<GbMoney> withZero = MoneyAllocator.allocate(bill, new long[] {0L, 1L, 1L, 1L});
        assertEquals("[0.00,33.34,33.33,33.33]", GbFormat.formatMoneyList(withZero));
        assertTrue(withZero.stream().reduce(GbMoney.fromText(usd, "0.00"), GbMoney::add).sameValue(bill));

        // (b) Negative amount preserves sign and exact sum conservation
        GbMoney negBill = GbMoney.fromText(usd, "-100.00");
        List<GbMoney> negParts = MoneyAllocator.allocate(negBill, 3);
        assertEquals("[-33.34,-33.33,-33.33]", GbFormat.formatMoneyList(negParts));
        assertTrue(negParts.stream().reduce(GbMoney.fromText(usd, "0.00"), GbMoney::add).sameValue(negBill));

        // (c) Unpayable guard-digit fraction rides on index 0 so sum remains exact
        GbMoney fractional = GbMoney.fromText(usd, "100.0005");
        List<GbMoney> fracParts = MoneyAllocator.allocate(fractional, 3);
        assertEquals("33.340500", fracParts.get(0).toFullText());
        assertEquals("33.330000", fracParts.get(1).toFullText());
        assertEquals("33.330000", fracParts.get(2).toFullText());
        assertTrue(fracParts.stream().reduce(GbMoney.fromText(usd, "0.00"), GbMoney::add).sameValue(fractional));
    }

    // TV09 / 04_splitting_a_bill-R11 (src/eval.c:39961-40013)
    @Test
    void tv09_r11_allocationInvalidSpecsThrowGbMoneyException() {
        MoneyRegistry registry = new MoneyRegistry();
        GbMoney bill = GbMoney.fromText(registry.get("USD"), "100.00");

        GbMoneyException eZeroParts = assertThrows(GbMoneyException.class, () -> MoneyAllocator.allocate(bill, 0));
        assertFalse(eZeroParts.getMessage().isEmpty());

        GbMoneyException eNegParts = assertThrows(GbMoneyException.class, () -> MoneyAllocator.allocate(bill, -2));
        assertFalse(eNegParts.getMessage().isEmpty());

        GbMoneyException eEmpty = assertThrows(GbMoneyException.class, () -> MoneyAllocator.allocate(bill, new long[] {}));
        assertFalse(eEmpty.getMessage().isEmpty());

        GbMoneyException eNegWeight =
                assertThrows(GbMoneyException.class, () -> MoneyAllocator.allocate(bill, new long[] {1L, -1L}));
        assertEquals("money.allocate weights must be whole numbers of 0 or more", eNegWeight.getMessage());

        GbMoneyException eAllZero =
                assertThrows(GbMoneyException.class, () -> MoneyAllocator.allocate(bill, new long[] {0L, 0L}));
        assertEquals("money.allocate weights must not all be zero", eAllZero.getMessage());

        GbMoneyException eOverflow = assertThrows(
                GbMoneyException.class, () -> MoneyAllocator.allocate(bill, new long[] {Long.MAX_VALUE, 1L}));
        assertEquals("money.allocate weights are too large", eOverflow.getMessage());
    }

    // TV10 / 04_splitting_a_bill-R01..R09 (byte-exact golden regression)
    @Test
    void tv10_r01ToR09_goldenFileByteExactRegression() throws IOException {
        Path goldenPath = resolveGoldenPath("examples/money_cookbook/04_splitting_a_bill.out");
        String expectedGolden = Files.readString(goldenPath, StandardCharsets.UTF_8);

        SplittingABillProgram program = new SplittingABillProgram();
        String actual = program.execute();
        assertEquals(expectedGolden, actual);
        assertEquals(218, actual.getBytes(StandardCharsets.UTF_8).length);

        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        program.run(new PrintStream(baos, true, StandardCharsets.UTF_8));
        assertEquals(expectedGolden, baos.toString(StandardCharsets.UTF_8));
    }

    private static Path resolveGoldenPath(String relativeFromRepoRoot) {
        Path fromJavaDir = Path.of("..").resolve(relativeFromRepoRoot);
        if (Files.exists(fromJavaDir)) {
            return fromJavaDir;
        }
        return Path.of(relativeFromRepoRoot);
    }
}
