package org.gbasic.migration.stdlib;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import org.gbasic.migration.runtime.GbDateTime;
import org.gbasic.migration.runtime.GbError;
import org.gbasic.migration.runtime.Money;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class FinanceTest {
    private static Money usd(String value) {
        return Money.of("USD", value);
    }

    private static String rounded(BigDecimal value, int places) {
        return value.setScale(places, RoundingMode.HALF_UP).toPlainString();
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
        assertEquals("0.06", rounded(Finance.rate(360, payment, principal).multiply(BigDecimal.valueOf(12)), 2));
        assertEquals("360", rounded(Finance.nper(rate, payment, principal), 0));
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
        assertEquals("0.01", rounded(Finance.periodic(annual, 12), 2));
        assertEquals("0.126825", rounded(effective, 6));
        assertEquals("0.120000", rounded(Finance.nominal(effective, 12), 6));
        assertEquals("0.126825", rounded(Finance.fromContinuous(Finance.continuous(effective)), 6));
        var jan = GbDateTime.parseCivil("2026-01-31");
        var mar = GbDateTime.parseCivil("2026-03-31");
        assertEquals("0.16388889", rounded(Finance.yearFraction(jan, mar, "actual/360"), 8));
        assertEquals("0.16164384", rounded(Finance.yearFraction(jan, mar, "actual/365"), 8));
        assertEquals("0.16164384", rounded(Finance.yearFraction(jan, mar, "actual/actual"), 8));
        assertEquals("0.16666667", rounded(Finance.yearFraction(jan, mar, "30/360"), 8));
        assertEquals("finance.accrue: the period ends before it starts",
                assertThrows(GbError.class, () -> Finance.accrue(usd("100"), annual, mar, jan, "actual/360")).getMessage());
        assertEquals(usd("125"), Finance.npv(0, List.of(usd("50"), usd("75"))));
    }

    @Test
    void finV03SearchesReportMultipleRootsAndValidateDates() {
        var values = List.of(usd("-1000"), usd("5000"), usd("-6000"));
        List<String> warnings = new ArrayList<>();
        assertEquals("1.00", rounded(Finance.irr(values, warnings::add), 2));
        assertEquals(List.of("finance.irr: these flows change sign 2 times, so more than one rate can satisfy them"
                + " -- the one returned is a root, not necessarily the only one"), warnings);
        var stderr = new ByteArrayOutputStream();
        var original = System.err;
        try (var capture = new PrintStream(stderr, true, StandardCharsets.UTF_8)) {
            System.setErr(capture);
            assertEquals("1.00", rounded(Finance.irr(values), 2));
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
        assertEquals("0.10", rounded(Finance.xirr(twoFlows, List.of(jan, next)), 2));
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
