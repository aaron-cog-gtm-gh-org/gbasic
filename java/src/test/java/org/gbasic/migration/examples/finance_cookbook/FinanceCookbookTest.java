package org.gbasic.migration.examples.finance_cookbook;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;
import org.gbasic.migration.runtime.GbDateTime;
import org.gbasic.migration.runtime.GbError;
import org.gbasic.migration.runtime.GbNumber;
import org.gbasic.migration.runtime.GbPrint;
import org.gbasic.migration.runtime.GoldenTestSupport;
import org.gbasic.migration.runtime.Money;
import org.gbasic.migration.stdlib.Finance;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FinanceCookbookTest {
    private static final String SOURCE_DIR = "examples/finance_cookbook/";

    @Test
    void recipe01V01Golden() throws IOException {
        GoldenTestSupport.assertStdout(SOURCE_DIR + "01_a_loan_payment.bas", Example01ALoanPayment::main);
    }

    @Test
    void recipe01V02GuardDigitsPreservedAcrossTotalAndInterest() {
        // 01_a_loan_payment.bas:10-23
        Money principal = Money.of("USD", "250000.00");
        GbNumber monthly = Finance.periodic(GbNumber.parse("0.06"), GbNumber.integer(12));
        Money payment = Finance.pmt(monthly, GbNumber.integer(360), principal);
        Money paidInTotal = payment.multiply(GbNumber.integer(360));
        Money interest = paidInTotal.add(principal);

        assertEquals("-1498.88", payment.toString());
        assertEquals("-539595.47", paidInTotal.toString());
        assertEquals("-289595.47", interest.toString());
    }

    @Test
    void recipe02V01Golden() throws IOException {
        GoldenTestSupport.assertStdout(SOURCE_DIR + "02_the_five_solvers.bas", Example02TheFiveSolvers::main);
    }

    @Test
    void recipe02V02FiveSolversRoundTrip() {
        // 02_the_five_solvers.bas:10-31
        Money principal = Money.of("USD", "250000.00");
        GbNumber monthly = Finance.periodic(GbNumber.parse("0.06"), GbNumber.integer(12));
        Money payment = Finance.pmt(monthly, GbNumber.integer(360), principal);

        GbNumber recovered = Finance.rate(GbNumber.integer(360), payment, principal);
        assertEquals("0.06000022939844394", GbPrint.format(
                recovered.calculate(GbNumber.Operator.MULTIPLY, GbNumber.integer(12), code -> {})));
        assertEquals("359.99752282078464", GbPrint.format(Finance.nper(monthly, payment, principal)));
        assertEquals("250000.00", Finance.pv(monthly, GbNumber.integer(360), payment).toString());
        assertEquals("81939.67",
                Finance.fv(monthly, GbNumber.integer(120), Money.of("USD", "-500.00")).toString());
    }

    @Test
    void recipe03V01Golden() throws IOException {
        GoldenTestSupport.assertStdout(SOURCE_DIR + "03_which_rate.bas", Example03WhichRate::main);
    }

    @Test
    void recipe03V02EffectiveMonotonicityAndNominalInverse() {
        // 03_which_rate.bas:8-30
        GbNumber quoted = GbNumber.parse("0.12");
        GbNumber yearly = Finance.effective(quoted, GbNumber.integer(1));
        GbNumber quarterly = Finance.effective(quoted, GbNumber.integer(4));
        GbNumber monthly = Finance.effective(quoted, GbNumber.integer(12));
        GbNumber daily = Finance.effective(quoted, GbNumber.integer(365));

        assertEquals(GbNumber.Order.LESS, yearly.compare(quarterly));
        assertEquals(GbNumber.Order.LESS, quarterly.compare(monthly));
        assertEquals(GbNumber.Order.LESS, monthly.compare(daily));

        GbNumber apy = GbNumber.parse("0.05");
        GbNumber nom = Finance.nominal(apy, GbNumber.integer(12));
        assertEquals("0.04888948540378024", GbPrint.format(nom));
        assertEquals("0.05000000000000071", GbPrint.format(Finance.effective(nom, GbNumber.integer(12))));
    }

    @Test
    void recipe04V01Golden() throws IOException {
        GoldenTestSupport.assertStdout(SOURCE_DIR + "04_amortization.bas", Example04Amortization::main);
    }

    @Test
    void recipe04V02ScheduleEndsAtExactZeroAndSumsToLoan() {
        // 04_amortization.bas:8-32
        Money loan = Money.of("USD", "10000.00");
        List<Finance.Installment> rows = Finance.schedule(GbNumber.parse("0.005"), GbNumber.integer(12), loan);

        assertEquals(12, rows.size());
        assertEquals(0L, rows.get(11).balance().units());

        Money zero = loan.multiply(GbNumber.integer(0));
        Money totalPrincipal = zero;
        Money totalInterest = zero;
        for (Finance.Installment row : rows) {
            totalPrincipal = totalPrincipal.add(row.principal());
            totalInterest = totalInterest.add(row.interest());
        }
        assertEquals(loan, totalPrincipal);
        assertEquals("327.97", totalInterest.toString());
    }

    @Test
    void recipe05V01Golden() throws IOException {
        GoldenTestSupport.assertStdout(SOURCE_DIR + "05_is_it_worth_it.bas", Example05IsItWorthIt::main);
    }

    @Test
    void recipe05V02NpvDecreasesWithRateAndIrrIsSilent() {
        // 05_is_it_worth_it.bas:10-32
        Money spent = Money.of("USD", "-50000.00");
        Money saved = Money.of("USD", "15000.00");
        List<Money> flows = List.of(spent, saved, saved, saved, saved, saved);
        List<Money> later = List.of(saved, saved, saved, saved, saved);

        Money net5 = Finance.npv(GbNumber.parse("0.05"), later).add(spent);
        Money net10 = Finance.npv(GbNumber.parse("0.10"), later).add(spent);
        Money net20 = Finance.npv(GbNumber.parse("0.20"), later).add(spent);
        assertTrue(net5.compareTo(net10) > 0);
        assertTrue(net10.units() > 0);
        assertTrue(net20.units() < 0);

        List<String> warnings = new ArrayList<>();
        GbNumber irr = Finance.irr(flows, warnings::add);
        assertTrue(warnings.isEmpty());
        assertEquals(GbNumber.Order.GREATER, irr.compare(GbNumber.parse("0.10")));
        assertEquals(GbNumber.Order.LESS, irr.compare(GbNumber.parse("0.20")));
    }

    @Test
    void recipe06V01Golden() throws IOException {
        GoldenTestSupport.assertStdout(SOURCE_DIR + "06_real_dates.bas", Example06RealDates::main);
    }

    @Test
    void recipe06V02XnpvAtXirrIsZeroAndDescendingDatesRefused() {
        // 06_real_dates.bas:9-34
        List<Money> flows = List.of(
                Money.of("USD", "-10000.00"),
                Money.of("USD", "2750.00"),
                Money.of("USD", "4250.00"),
                Money.of("USD", "3250.00"),
                Money.of("USD", "2750.00"));
        List<GbDateTime> when = List.of(
                GbDateTime.parseCivil("2008-01-01"),
                GbDateTime.parseCivil("2008-03-01"),
                GbDateTime.parseCivil("2008-10-30"),
                GbDateTime.parseCivil("2009-02-15"),
                GbDateTime.parseCivil("2009-04-01"));

        GbNumber xirr = Finance.xirr(flows, when);
        assertEquals("0.00", Finance.xnpv(xirr, flows, when).toString());
        assertEquals("37.336253351883144", GbPrint.format(
                xirr.calculate(GbNumber.Operator.MULTIPLY, GbNumber.integer(100), code -> {})));
        assertEquals("11.541278310055858", GbPrint.format(Finance.irr(flows)
                .calculate(GbNumber.Operator.MULTIPLY, GbNumber.integer(100), code -> {})));

        List<GbDateTime> outOfOrder = List.of(
                GbDateTime.parseCivil("2008-03-01"),
                GbDateTime.parseCivil("2008-01-01"),
                GbDateTime.parseCivil("2008-10-30"),
                GbDateTime.parseCivil("2009-02-15"),
                GbDateTime.parseCivil("2009-04-01"));
        assertEquals("finance.xirr expects the dates in ascending order",
                assertThrows(GbError.class, () -> Finance.xirr(flows, outOfOrder)).getMessage());
    }

    @Test
    void recipe07V01Golden() throws IOException {
        GoldenTestSupport.assertStdout(SOURCE_DIR + "07_day_counts.bas", Example07DayCounts::main);
    }

    @Test
    void recipe07V02LeapYearAndUnknownConventionRefusal() {
        // 07_day_counts.bas:9-32
        GbDateTime start = GbDateTime.parseCivil("2026-01-31");
        GbDateTime finish = GbDateTime.parseCivil("2026-03-31");
        Money balance = Money.of("USD", "1000000.00");
        GbNumber rate = GbNumber.parse("0.05");

        Money intAct360 = balance.multiply(rate.calculate(
                GbNumber.Operator.MULTIPLY, Finance.yearFraction(start, finish, "actual/360"), code -> {}));
        Money int30360 = balance.multiply(rate.calculate(
                GbNumber.Operator.MULTIPLY, Finance.yearFraction(start, finish, "30/360"), code -> {}));
        assertEquals("138.89", int30360.subtract(intAct360).toString());

        GbNumber leap = Finance.yearFraction(
                GbDateTime.parseCivil("2024-01-01"), GbDateTime.parseCivil("2025-01-01"), "actual/actual");
        assertEquals("1", leap.toString());

        assertEquals("finance.year_fraction: unknown convention \"30/365\" -- use actual/360, actual/365, actual/actual or 30/360",
                assertThrows(GbError.class, () -> Finance.yearFraction(start, finish, "30/365")).getMessage());
    }

    @Test
    void recipe08V01Golden() throws IOException {
        GoldenTestSupport.assertStdout(
                SOURCE_DIR + "08_when_the_answer_is_not_alone.bas",
                Example08WhenTheAnswerIsNotAlone::main);
    }

    @Test
    void recipe08V02WarningCaptureBothRootsAndErrorBranches() {
        // 08_when_the_answer_is_not_alone.bas:11-43
        Money a = Money.of("USD", "-1000.00");
        Money b = Money.of("USD", "600.00");
        List<String> convWarnings = new ArrayList<>();
        Finance.irr(List.of(a, b, b), convWarnings::add);
        assertTrue(convWarnings.isEmpty());

        Money m0 = Money.of("USD", "-1000.00");
        Money m1 = Money.of("USD", "5000.00");
        Money m2 = Money.of("USD", "-6000.00");
        List<String> multiWarnings = new ArrayList<>();
        GbNumber r = Finance.irr(List.of(m0, m1, m2), multiWarnings::add);
        assertEquals(1, multiWarnings.size());
        assertEquals("finance.irr: these flows change sign 2 times, so more than one rate can satisfy them"
                + " -- the one returned is a root, not necessarily the only one", multiWarnings.get(0));
        assertEquals("99.99999999999997", GbPrint.format(
                r.calculate(GbNumber.Operator.MULTIPLY, GbNumber.integer(100), code -> {})));
        assertEquals("0.00", Finance.npv(GbNumber.parse("1.0"), List.of(m1, m2)).add(m0).toString());
        assertEquals("0.00", Finance.npv(GbNumber.parse("2.0"), List.of(m1, m2)).add(m0).toString());

        assertEquals("finance.irr: no rate between -100% and 1000% makes these flows break even",
                assertThrows(GbError.class, () -> Finance.irr(List.of(b, b))).getMessage());

        // Exercise the false arm of `if error then` (line 39) with a valid flow.
        PrintStream savedOut = System.out;
        ByteArrayOutputStream buffer = new ByteArrayOutputStream();
        try {
            System.setOut(new PrintStream(buffer, true, StandardCharsets.UTF_8));
            Example08WhenTheAnswerIsNotAlone.runNoRootCheck(List.of(a, b, b));
        } finally {
            System.setOut(savedOut);
        }
        assertEquals("", buffer.toString(StandardCharsets.UTF_8));
    }

    @Test
    void recipe09V01Golden() throws IOException {
        GoldenTestSupport.assertStdout(SOURCE_DIR + "09_leases_and_balloons.bas", Example09LeasesAndBalloons::main);
    }

    @Test
    void recipe09V02TimingBalloonDefaultsAndInvalidTimingRefusal() {
        // 09_leases_and_balloons.bas:10-39
        GbNumber monthly = Finance.periodic(GbNumber.parse("0.06"), GbNumber.integer(12));
        Money principal = Money.of("USD", "250000.00");
        Money atEnd = Finance.pmt(monthly, GbNumber.integer(360), principal);
        Money atBegin = Finance.pmt(monthly, GbNumber.integer(360), principal, GbNumber.integer(0), "begin");
        Money fullEnd = Finance.pmt(monthly, GbNumber.integer(360), principal, GbNumber.integer(0), "end");
        Money withBalloon = Finance.pmt(monthly, GbNumber.integer(360), principal, Money.of("USD", "-50000.00"));

        assertTrue(Math.abs(atBegin.units()) < Math.abs(atEnd.units()));
        assertTrue(Math.abs(withBalloon.units()) < Math.abs(atEnd.units()));
        assertEquals(atEnd.units(), fullEnd.units());

        assertEquals("finance.pmt expects timing of \"end\" or \"begin\"",
                assertThrows(GbError.class, () -> Finance.pmt(
                        monthly, GbNumber.integer(360), principal, GbNumber.integer(0), "middle")).getMessage());
    }

    @ParameterizedTest
    @ValueSource(classes = {
            Example01ALoanPayment.class,
            Example02TheFiveSolvers.class,
            Example03WhichRate.class,
            Example04Amortization.class,
            Example05IsItWorthIt.class,
            Example06RealDates.class,
            Example07DayCounts.class,
            Example08WhenTheAnswerIsNotAlone.class,
            Example09LeasesAndBalloons.class
    })
    void standaloneStatusAndStderrForV01(Class<?> program, @TempDir Path directory) throws Exception {
        Path java = Path.of(System.getProperty("java.home"), "bin", "java");
        Path classes = Path.of(program.getProtectionDomain().getCodeSource().getLocation().toURI());
        Path stderr = directory.resolve("stderr");
        ProcessBuilder builder = new ProcessBuilder(java.toString(), "-cp", classes.toString(), program.getName())
                .directory(directory.toFile())
                .redirectOutput(ProcessBuilder.Redirect.DISCARD)
                .redirectError(stderr.toFile());
        builder.environment().keySet().removeAll(List.of("JDK_JAVA_OPTIONS", "JAVA_TOOL_OPTIONS", "_JAVA_OPTIONS"));

        Process process = builder.start();
        try {
            assertTrue(process.waitFor(10, TimeUnit.SECONDS), "standalone example did not exit");
            assertEquals(0, process.exitValue());
            assertEquals(0, Files.size(stderr), () -> "unexpected stderr: " + stderr);
        } finally {
            process.destroyForcibly();
        }
    }
}
