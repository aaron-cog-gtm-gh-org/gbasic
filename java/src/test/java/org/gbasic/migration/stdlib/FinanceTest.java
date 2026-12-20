package org.gbasic.migration.stdlib;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import org.gbasic.migration.runtime.GbDateTime;
import org.gbasic.migration.runtime.GbError;
import org.gbasic.migration.runtime.GbNumber;
import org.gbasic.migration.runtime.Money;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class FinanceTest {
    private static Money usd(String value) {
        return Money.of("USD", value);
    }

    private static void assertInexact(String expected, GbNumber value) {
        assertEquals(GbNumber.Kind.INEXACT, value.kind());
        assertEquals(expected, value.toString());
    }

    private static void assertLocated(String expected, Runnable operation) {
        var failure = assertThrows(GbError.class, operation::run);
        assertEquals("stdlib/finance.bas:" + expected,
                failure.source() + ":" + failure.line() + ":" + failure.column() + ": " + failure.getMessage());
    }

    @Test
    void widePeriodsUseNativeNumbersAndMoneyRefusals() {
        long wide = 2_147_483_648L;
        var annual = GbNumber.parse("0.12");
        var rate = GbNumber.parse("0.005");
        var principal = usd("250000");
        var payment = usd("-1498.88");
        var cost = usd("1000");
        var salvage = usd("200");
        assertInexact("5.587935450294956e-11", Finance.periodic(annual, wide - 1));
        assertInexact("5.587935447692871e-11", Finance.periodic(annual, wide));
        assertInexact("1.3322676295501878e-17", Finance.periodic(annual, 9_007_199_254_740_993L));
        assertInexact("1.2e-21", Finance.periodic(annual, GbNumber.parse("1e20")));
        assertInexact("0.12749672254382816", Finance.effective(annual, wide));
        assertInexact("0.11332845687866211", Finance.nominal(annual, wide));
        assertInexact("10", Finance.rate(wide, payment, principal));
        assertEquals(usd("0"), Finance.sln(cost, salvage, wide));
        assertEquals(usd("0.000001"), Finance.syd(cost, salvage, wide, 1));
        assertEquals(usd("0.000001"), Finance.ddb(cost, salvage, wide, 1));
        assertLocated("700:13: finance.syd: the period is past the asset's life",
                () -> Finance.syd(cost, salvage, wide, wide + 1));
        assertLocated("117:26: money scale factor is not a number", () -> Finance.pmt(rate, wide, principal));
        assertLocated("127:26: money scale factor is not a number", () -> Finance.pv(rate, wide, payment));
        assertLocated("141:26: money scale factor is not a number", () -> Finance.fv(rate, wide, 0, principal));
        assertLocated("117:26: money scale factor is not a number", () -> Finance.schedule(rate, wide, principal));
        var negative = GbNumber.parse("-0.005");
        assertEquals(usd("0"), Finance.pmt(negative, wide, principal));
        assertEquals(usd("0"), Finance.fv(negative, wide, 0, principal));
        assertLocated("127:42: division by zero", () -> Finance.pv(negative, wide, payment));
    }

    @Test
    void rejectsZeroBinaryDivisorsButKeepsNativeNonfiniteResults() {
        var tiny = GbNumber.parse("0.00000000000000001");
        var principal = usd("250000");
        assertLocated("166:35: division by zero", () -> Finance.nper(tiny, usd("-1498.88"), principal));
        var amounts = List.of(usd("1000"), usd("200"));
        var dates = List.of(GbDateTime.parseCivil("2000-01-01"), GbDateTime.parseCivil("2100-01-01"));
        assertLocated("487:37: division by zero", () -> Finance.xirr(amounts, dates));
        assertLocated("629:40: division by zero",
                () -> Finance.xnpv(GbNumber.parse("-0.99999999999999999"), amounts, dates));
        assertLocated("431:32: money scale factor is not a number",
                () -> Finance.npv(GbNumber.parse("1e309"), List.of(principal)));
        assertInexact("inf", Finance.fromContinuous(1000));
        assertInexact("inf", Finance.effective(GbNumber.parse("1e308"), 2));
    }

    @Test
    void wideSydWarnsAtNativeIntegerOverflowSites() {
        var stderr = new ByteArrayOutputStream();
        var original = System.err;
        try (var capture = new PrintStream(stderr, true, StandardCharsets.UTF_8)) {
            System.setErr(capture);
            assertEquals(usd("0"), Finance.syd(usd("1000"), usd("200"), 9_007_199_254_740_993L, 1));
            assertEquals(usd("0"), Finance.syd(usd("1000"), usd("200"), Long.MAX_VALUE, 1));
        } finally {
            System.setErr(original);
        }
        String tail = " of two exact integers does not fit a whole number the runtime can hold,"
                + " so the answer is approximate from here on at stdlib/finance.bas:705:";
        assertEquals("warning: this product" + tail + "23 [2112]\n" + "warning: this sum" + tail + "31 [2112]\n",
                stderr.toString(StandardCharsets.UTF_8));
    }

    @Test
    void presentValueRetainsTinyExactRateForMoney() {
        assertEquals(usd("1200"), Finance.pv(GbNumber.parse("0.00000000000000001"), 12, usd("-100")));
    }

    @Test
    void moneyDivisionChecksTheNativeFactorBeforeTheExactCalculation() {
        var principal = usd("250000");
        var payment = usd("-100");
        for (String rate : List.of("0.00000000000000001", "-0.00000000000000001", "0.0000000000000001")) {
            assertLocated("117:59: division by zero", () -> Finance.pmt(GbNumber.parse(rate), 12, principal));
        }
        var tiny = GbNumber.parse("0.00000000000000001");
        assertLocated("117:59: division by zero", () -> Finance.pmt(tiny, 12, principal, 0, "begin"));
        assertLocated("117:59: division by zero", () -> Finance.schedule(tiny, 12, principal));
        assertLocated("127:42: division by zero", () -> Finance.pv(GbNumber.parse("-0.99"), 10, payment));
        assertLocated("127:42: money value is out of range", () -> Finance.pv(GbNumber.parse("1e19"), 1, payment));
        assertLocated("431:32: money value is out of range", () -> Finance.npv(GbNumber.parse("1e19"), List.of(principal)));
        assertLocated("117:59: money value is out of range", () -> Finance.pmt(0, Long.MAX_VALUE, principal));

        var cost = usd("1000");
        var salvage = usd("200");
        assertLocated("692:33: money value is out of range", () -> Finance.sln(cost, salvage, Long.MAX_VALUE - 1));
        assertLocated("692:33: money value is out of range", () -> Finance.sln(cost, salvage, Long.MAX_VALUE));
        assertEquals(usd("0"), Finance.sln(cost, salvage, 0x4000_0000_0000_0000L));
        var flows = List.of(usd("-1000"), usd("300"));
        var dates = List.of(GbDateTime.parseCivil("2026-01-01"), GbDateTime.parseCivil("2500-01-01"));
        assertLocated("629:40: money value is out of range", () -> Finance.xnpv(GbNumber.parse("0.1"), flows, dates));
    }

    @Test
    void moneyMultiplicationChecksTheNativeFactorInEvaluationOrder() {
        var payment = usd("-100");
        assertLocated("141:26: money value is out of range", () -> Finance.fv(GbNumber.parse("0.005"), 10000, payment));
        assertLocated("141:58: money value is out of range", () -> Finance.fv(0, Long.MAX_VALUE, payment));
        var start = GbDateTime.parseCivil("2026-01-01");
        var end = GbDateTime.parseCivil("2027-01-01");
        assertLocated("413:24: money value is out of range",
                () -> Finance.accrue(usd("0"), GbNumber.parse("1e19"), start, end, "actual/365"));
        assertLocated("722:27: money value is out of range",
                () -> Finance.ddb(usd("5000000000000"), usd("0"), 1, 1));
    }

    @Test
    void successfulMoneySolvesKeepExactTinyRateFactors() {
        var payment = usd("-100");
        assertEquals("1200.00", Finance.fv(GbNumber.parse("0.00000000000000001"), 12, payment).toString());
        assertEquals("1200.00", Finance.fv(GbNumber.parse("0.0000000000000001"), 12, payment).toString());
        var near = GbNumber.parse("0.0000000000000002");
        assertEquals("1200.00", Finance.pv(near, 12, payment).toString());
        assertEquals("-20833.33", Finance.pmt(near, 12, usd("250000")).toString());
    }

    @Test
    void onePeriodTinyRateKeepsTheExactGrowthDifference() {
        var principal = usd("250000");
        var tiny = GbNumber.parse("0.00000000000000001");
        assertEquals(usd("-250000"), Finance.pmt(tiny, 1, principal));
        assertEquals(usd("-250000"), Finance.pmt(tiny, 1, principal, 0, "begin"));
        assertEquals(usd("-250000"), Finance.pmt(GbNumber.parse("0.0000000000000001"), 1, principal));
        assertEquals(List.of(new Finance.Installment(1, principal, usd("0"), principal, usd("0"))),
                Finance.schedule(tiny, 1, principal));
        assertEquals(usd("100"), Finance.pv(tiny, 1, usd("-100")));
        assertEquals(usd("100"), Finance.fv(tiny, 1, usd("-100")));
        assertLocated("117:59: division by zero", () -> Finance.pmt(tiny, 2, principal));
        assertLocated("117:59: division by zero", () -> Finance.pmt(tiny, GbNumber.parse("1.0"), principal));
    }

    @Test
    void sharedGrowthWarnsOnceAtTheNativeIntegerPowerSite() {
        var stderr = new ByteArrayOutputStream();
        var original = System.err;
        try (var capture = new PrintStream(stderr, true, StandardCharsets.UTF_8)) {
            System.setErr(capture);
            assertLocated("117:26: money value is out of range", () -> Finance.pmt(1, 64, usd("250000")));
            assertEquals("warning: this power of two exact integers does not fit a whole number the runtime can hold,"
                    + " so the answer is approximate from here on at stdlib/finance.bas:55:9 [2112]\n",
                    stderr.toString(StandardCharsets.UTF_8));
            assertLocated("431:32: money value is out of range",
                    () -> Finance.npv(3037000500L, List.of(usd("-1000"), usd("300"))));
        } finally {
            System.setErr(original);
        }
        assertEquals(1, stderr.toString(StandardCharsets.UTF_8).lines().count());
    }

    @Test
    void errorsCarryNativeSourceLocations() {
        var rate = assertThrows(GbError.class, () -> Finance.pmt(-1, 1, usd("0.01")));
        assertEquals("stdlib/finance.bas:38:13: finance.pmt needs a period rate above -100%",
                rate.source() + ":" + rate.line() + ":" + rate.column() + ": " + rate.getMessage());
        var life = assertThrows(GbError.class, () -> Finance.sln(usd("-100"), usd("230"), new BigDecimal("1.5")));
        assertEquals("stdlib/finance.bas:45:13: finance.sln expects a whole number of periods, 1 or more",
                life.source() + ":" + life.line() + ":" + life.column() + ": " + life.getMessage());
    }

    @Test
    void fvRoundsExactRatesOnEitherSideOfTheMoneyGuardDigitTie() {
        var rates = List.of("0.49999999999999999", "0.5", "0.50000000000000001");
        var amounts = rates.stream().map(BigDecimal::new)
                .map(rate -> Finance.fv(rate, 1, 0, usd("0.000001")).text()).toList();
        assertEquals(List.of("-0.000001", "-0.000002", "-0.000002"), amounts);
    }

    @Test
    void finV01TvmSolversAndValidationOrder() {
        var rate = new BigDecimal("0.005");
        var principal = usd("250000");
        var payment = Finance.pmt(rate, 360, principal);
        assertEquals("-1498.88", payment.toString());
        assertEquals("-1491.42", Finance.pmt(rate, 360, principal, 0, "begin").toString());
        assertEquals("-10.00", Finance.pmt(0, 12, usd("120")).toString());
        assertEquals("250000.00", Finance.pv(rate, 360, payment).toString());
        assertEquals("81939.67", Finance.fv(rate, 120, usd("-500")).toString());
        assertInexact("0.005000019116536995", Finance.rate(360, payment, principal));
        assertInexact("359.99752282078464", Finance.nper(rate, payment, principal));
        assertEquals("finance.pmt needs a period rate above -100%",
                assertThrows(GbError.class, () -> Finance.pmt(-1, 0, 0)).getMessage());
        assertEquals("finance.pmt expects a whole number of periods, 1 or more",
                assertThrows(GbError.class, () -> Finance.pmt(0, new BigDecimal("1.5"), 0, 0, "bad")).getMessage());
        assertEquals("finance.pmt expects timing of \"end\" or \"begin\"",
                assertThrows(GbError.class, () -> Finance.pmt(0, 1, 0, 0, "bad")).getMessage());
        assertEquals("finance.pmt needs at least one amount as money",
                assertThrows(GbError.class, () -> Finance.pmt(0, 1, 0)).getMessage());
        assertEquals("finance.pmt expects money, or 0, for each amount",
                assertThrows(GbError.class, () -> Finance.pmt(0, 1, principal, 5)).getMessage());
        assertEquals("finance.nper needs a non-zero payment",
                assertThrows(GbError.class, () -> Finance.nper(0, 0, principal)).getMessage());
    }

    @Test
    void finV02AnnualRatesAndDayCount() {
        var annual = new BigDecimal("0.12");
        var effective = Finance.effective(annual, 12);
        assertInexact("0.01", Finance.periodic(annual, 12));
        assertInexact("0.12682503013196977", effective);
        assertInexact("0.1200000000000001", Finance.nominal(effective, 12));
        var continuous = Finance.continuous(effective);
        assertInexact("0.11940397023801703", continuous);
        assertInexact("0.12682503013196977", Finance.fromContinuous(continuous));
        var below = GbNumber.parse("0.99999999999999999");
        assertInexact("1.6130352902246758", Finance.effective(below, 12));
        assertInexact("0.7135571323115437", Finance.nominal(below, 12));
        assertInexact("0.3333333333333333", Finance.periodic(below, 3));
        var jan = GbDateTime.parseCivil("2026-01-31");
        var mar = GbDateTime.parseCivil("2026-03-31");
        assertInexact("0.1638888888888889", Finance.yearFraction(jan, mar, "actual/360"));
        assertInexact("0.16164383561643836", Finance.yearFraction(jan, mar, "actual/365"));
        assertInexact("0.16164383561643836", Finance.yearFraction(jan, mar, "actual/actual"));
        assertInexact("0.16666666666666666", Finance.yearFraction(jan, mar, "30/360"));
        assertEquals("finance.accrue: the period ends before it starts",
                assertThrows(GbError.class, () -> Finance.accrue(usd("100"), annual, mar, jan, "actual/360")).getMessage());
        assertEquals(usd("125"), Finance.npv(0, List.of(usd("50"), usd("75"))));
    }

    @Test
    void finV03SearchesReportMultipleRootsAndValidateDates() {
        var values = List.of(usd("-1000"), usd("5000"), usd("-6000"));
        List<String> warnings = new ArrayList<>();
        assertInexact("0.9999999999999998", Finance.irr(values, warnings::add));
        assertEquals(List.of("finance.irr: these flows change sign 2 times, so more than one rate can satisfy them"
                + " -- the one returned is a root, not necessarily the only one"), warnings);
        var stderr = new ByteArrayOutputStream();
        var original = System.err;
        try (var capture = new PrintStream(stderr, true, StandardCharsets.UTF_8)) {
            System.setErr(capture);
            assertInexact("0.9999999999999998", Finance.irr(values));
        } finally {
            System.setErr(original);
        }
        assertEquals("warning: " + warnings.get(0) + " at stdlib/finance.bas:577:13 [2100]\n",
                stderr.toString(StandardCharsets.UTF_8));
        assertEquals("finance.irr: no rate between -100% and 1000% makes these flows break even",
                assertThrows(GbError.class, () -> Finance.irr(List.of(usd("10"), usd("90")))).getMessage());
        var jan = GbDateTime.parseCivil("2025-01-01");
        var next = GbDateTime.parseCivil("2026-01-01");
        var twoFlows = List.of(usd("-1000"), usd("1100"));
        assertInexact("0.09999999999999931", Finance.irr(List.of(usd("-100"), usd("230"), usd("-132")), ignored -> {}));
        assertInexact("0.09999999999999998", Finance.xirr(twoFlows, List.of(jan, next)));
        assertEquals(usd("100"), Finance.xnpv(new BigDecimal("0.10"), twoFlows, List.of(jan, jan)));
        assertEquals("finance.xnpv expects the dates in ascending order",
                assertThrows(GbError.class, () -> Finance.xnpv(0, twoFlows, List.of(next, jan))).getMessage());
    }

    @Test
    void finV04AmortizationRemainderAndDepreciationFloor() {
        var installments = Finance.schedule(0, 3, usd("10"));
        assertEquals(List.of("3.333333", "3.333333", "3.333334"),
                installments.stream().map(row -> row.payment().text()).toList());
        assertEquals(usd("0"), installments.get(2).balance());
        var cost = usd("100");
        var salvage = usd("20");
        assertEquals(usd("20"), Finance.sln(cost, salvage, 4));
        assertEquals(usd("32"), Finance.syd(cost, salvage, 4, 1));
        assertEquals(usd("0"), Finance.ddb(cost, salvage, 4, 4));
        assertEquals(usd("0"), Finance.ddb(cost, salvage, 4, 5));
        assertEquals("finance.syd: the period is past the asset's life",
                assertThrows(GbError.class, () -> Finance.syd(cost, salvage, 4, 5)).getMessage());
    }
}
