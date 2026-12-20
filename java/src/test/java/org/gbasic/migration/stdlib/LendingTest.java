package org.gbasic.migration.stdlib;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.gbasic.migration.runtime.GbDateTime;
import org.gbasic.migration.runtime.GbNumber;
import org.gbasic.migration.runtime.GbPrint;
import org.gbasic.migration.runtime.GbRuntimeException;
import org.gbasic.migration.runtime.Money;
import org.junit.jupiter.api.Test;

class LendingTest {
    private static final GbDateTime OPENED = GbDateTime.parseCivil("2026-01-01");
    private static final GbDateTime MID = GbDateTime.parseCivil("2026-01-15");
    private static final GbDateTime FEB = GbDateTime.parseCivil("2026-02-01");
    private static final GbDateTime MAR = GbDateTime.parseCivil("2026-03-01");

    private static Money usd(String amount) {
        return Money.of("USD", amount);
    }

    private static Map<String, Object> mk(String basis, String waterfall) {
        Map<String, Object> spec = new LinkedHashMap<>();
        spec.put("principal", usd("10000.00"));
        spec.put("rate", GbNumber.parse("0.12"));
        spec.put("term", GbNumber.integer(12));
        spec.put("opened", OPENED);
        spec.put("basis", basis);
        spec.put("waterfall", waterfall);
        spec.put("day_count", "actual/365");
        return Lending.loan(spec);
    }

    private static Map<String, Object> event(GbDateTime on, String kind, Object amount) {
        Map<String, Object> e = new LinkedHashMap<>();
        e.put("on", on);
        e.put("kind", kind);
        e.put("amount", amount);
        return e;
    }

    @Test
    void nativeLendingSuiteSchedule() {
        Map<String, Object> l = mk("amortized", "fees_interest_principal");
        assertEquals("888.49", GbPrint.format(Lending.payment(l)));
        List<Finance.Installment> rows = Lending.schedule(l);
        assertEquals(12, rows.size());
        assertEquals(usd("0.00"), rows.get(11).balance());
        Money totalPrincipal = usd("0.00");
        for (Finance.Installment r : rows) {
            totalPrincipal = totalPrincipal.add(r.principal());
        }
        assertEquals(usd("10000.00"), totalPrincipal);
    }

    @Test
    void nativeLendingSuiteBasisAndWaterfall() {
        List<Map<String, Object>> onePayment = List.of(event(FEB, "payment", usd("888.49")));
        Map<String, Object> amort = Lending.apply(mk("amortized", "fees_interest_principal"), onePayment, false);
        Map<String, Object> daily = Lending.apply(mk("daily_simple", "fees_interest_principal"), onePayment, false);
        assertEquals("100.00", GbPrint.format(amort.get("paid_interest")));
        assertEquals("101.92", GbPrint.format(daily.get("paid_interest")));
        assertNotEquals(amort.get("balance"), daily.get("balance"));
        assertEquals("1.92", GbPrint.format(((Money) daily.get("paid_interest"))
                .subtract((Money) amort.get("paid_interest"))));

        List<Map<String, Object>> partial = List.of(
                event(MID, "fee", usd("50.00")),
                event(FEB, "payment", usd("120.00")));
        Map<String, Object> fip = Lending.apply(mk("amortized", "fees_interest_principal"), partial, false);
        Map<String, Object> ipf = Lending.apply(mk("amortized", "interest_principal_fees"), partial, false);
        assertEquals("50.00", GbPrint.format(fip.get("paid_fees")));
        assertEquals("70.00", GbPrint.format(fip.get("paid_interest")));
        assertEquals("30.00", GbPrint.format(fip.get("accrued")));
        assertEquals("100.00", GbPrint.format(ipf.get("paid_interest")));
        assertEquals("20.00", GbPrint.format(ipf.get("paid_principal")));
        assertEquals("50.00", GbPrint.format(ipf.get("fees_due")));
        assertEquals("100.00", GbPrint.format(((Money) fip.get("paid_interest"))
                .add((Money) fip.get("accrued"))));
    }

    @Test
    void nativeLendingSuitePayoffAndUnderwriting() {
        List<Map<String, Object>> onePayment = List.of(event(FEB, "payment", usd("888.49")));
        Map<String, Object> quote = Lending.payoff(mk("daily_simple", "fees_interest_principal"), onePayment, MAR);
        assertEquals("9213.43", GbPrint.format(quote.get("principal")));
        assertTrue(((Money) quote.get("per_diem")).compareTo(usd("0.00")) > 0);
        Money expectedTotal = ((Money) quote.get("principal"))
                .add((Money) quote.get("interest"))
                .add((Money) quote.get("fees"));
        assertEquals(expectedTotal, quote.get("total"));

        assertEquals("0.8", GbPrint.format(((GbNumber) Lending.ltv(usd("240000.00"), usd("300000.00"))).round(4)));
        assertEquals("0.3333", GbPrint.format(((GbNumber) Lending.dti(usd("2000.00"), usd("6000.00"))).round(4)));
        assertEquals("0.25", GbPrint.format(((GbNumber) Lending.paymentToIncome(usd("1500.00"), usd("6000.00"))).round(4)));
        assertEquals(GbNumber.Order.GREATER,
                ((GbNumber) Lending.dscr(usd("130000.00"), usd("100000.00"))).compare(GbNumber.integer(1)));
        assertEquals(GbPrint.Missing.UNKNOWN, Lending.dti(usd("2000.00"), null));
        assertEquals(GbPrint.Missing.UNKNOWN, Lending.ltv(usd("2000.00"), usd("0.00")));
        assertEquals(GbPrint.Missing.UNKNOWN, Lending.dscr(null, usd("1000.00")));
    }

    @Test
    void nativeLendingSuiteLedgerIntegration() {
        Map<String, Accounting.Account> books = Accounting.chart(List.of(
                Map.of("code", "1200", "name", "Loans receivable", "kind", "asset"),
                Map.of("code", "1000", "name", "Cash", "kind", "asset"),
                Map.of("code", "4100", "name", "Interest income", "kind", "revenue"),
                Map.of("code", "4200", "name", "Fee income", "kind", "revenue")));
        Map<String, String> acc = new LinkedHashMap<>();
        acc.put("receivable", "1200");
        acc.put("cash", "1000");
        acc.put("interest_income", "4100");
        acc.put("fee_income", "4200");

        Map<String, Object> l = mk("amortized", "fees_interest_principal");
        List<Map<String, Object>> year = new ArrayList<>();
        for (int m = 2; m <= 12; m++) {
            String mm = m < 10 ? "0" + m : String.valueOf(m);
            year.add(event(GbDateTime.parseCivil("2026-" + mm + "-01"), "payment", usd("888.49")));
        }
        Map<String, Object> serviced = Lending.apply(l, year, false);
        List<Accounting.Entry> es = Lending.entries(books, l, year, acc);
        Accounting.Ledger lg = Accounting.ledger();
        for (Accounting.Entry e : es) {
            lg = Accounting.post(lg, e);
        }
        Accounting.BalanceSheet bs = Accounting.balanceSheet(books, lg, null);
        Map<String, Money> bal = Accounting.balances(lg, null);
        assertEquals(12, es.size());
        assertTrue(bs.balanced());
        assertEquals(serviced.get("balance"), bal.get("1200"));
        assertEquals(serviced.get("paid_interest"), bal.get("4100").multiply(GbNumber.integer(-1)));
    }

    @Test
    void rateChangeAndHistory() {
        List<Map<String, Object>> events = List.of(
                event(MID, "rate_change", GbNumber.parse("0.06")),
                event(FEB, "payment", usd("888.49")));
        Map<String, Object> state = Lending.apply(mk("daily_simple", "fees_interest_principal"), events, true);
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> history = (List<Map<String, Object>>) state.get("history");
        assertEquals(2, history.size());
        assertEquals("rate_change", history.get(0).get("kind"));
        assertEquals("payment", history.get(1).get("kind"));
    }

    private static GbRuntimeException assertLocatedRefusal(int line, int column, Runnable action) {
        GbRuntimeException ex = assertThrows(GbRuntimeException.class, action::run);
        assertEquals(2000, ex.code());
        assertEquals("stdlib/lending.bas", ex.source());
        assertEquals(line, ex.line());
        assertEquals(column, ex.column());
        return ex;
    }

    @Test
    void refusalsAndExactBoundaries() {
        assertEquals("lending.loan expects a record",
                assertLocatedRefusal(42, 13, () -> Lending.loan("bad")).getMessage());

        Map<String, Object> noBasis = new LinkedHashMap<>();
        noBasis.put("principal", usd("100.00"));
        noBasis.put("rate", GbNumber.parse("0.1"));
        noBasis.put("term", GbNumber.integer(12));
        noBasis.put("opened", OPENED);
        noBasis.put("waterfall", "fees_interest_principal");
        noBasis.put("day_count", "actual/365");
        assertEquals("lending.loan needs a basis",
                assertLocatedRefusal(47, 17, () -> Lending.loan(noBasis)).getMessage());

        Map<String, Object> badPrincipal = new LinkedHashMap<>(noBasis);
        badPrincipal.put("basis", "amortized");
        badPrincipal.put("principal", GbNumber.integer(100));
        assertEquals("lending.loan expects the principal as money",
                assertLocatedRefusal(51, 13, () -> Lending.loan(badPrincipal)).getMessage());

        Map<String, Object> negRate = new LinkedHashMap<>(noBasis);
        negRate.put("basis", "amortized");
        negRate.put("rate", GbNumber.parse("-0.1"));
        assertEquals("lending.loan expects an annual rate as a number, 0 or more",
                assertLocatedRefusal(54, 13, () -> Lending.loan(negRate)).getMessage());

        // Exact-decimal boundary: 11.99999999999999999 must NOT round to 12 via double
        Map<String, Object> fracTerm = new LinkedHashMap<>(noBasis);
        fracTerm.put("basis", "amortized");
        fracTerm.put("term", GbNumber.parse("11.99999999999999999"));
        assertEquals("lending.loan expects a whole number of periods",
                assertLocatedRefusal(58, 13, () -> Lending.loan(fracTerm)).getMessage());

        Map<String, Object> badOpened = new LinkedHashMap<>(noBasis);
        badOpened.put("basis", "amortized");
        badOpened.put("opened", "2026-01-01");
        assertEquals("lending.loan expects an opening date",
                assertLocatedRefusal(61, 13, () -> Lending.loan(badOpened)).getMessage());

        Map<String, Object> badBasis = new LinkedHashMap<>(noBasis);
        badBasis.put("basis", "nope");
        assertTrue(assertLocatedRefusal(64, 13, () -> Lending.loan(badBasis))
                .getMessage().contains("neither is the default"));

        Map<String, Object> badWaterfall = new LinkedHashMap<>(noBasis);
        badWaterfall.put("basis", "amortized");
        badWaterfall.put("waterfall", "nope");
        assertTrue(assertLocatedRefusal(68, 13, () -> Lending.loan(badWaterfall))
                .getMessage().contains("waterfall must be"));

        Map<String, Object> badDayCount = new LinkedHashMap<>(noBasis);
        badDayCount.put("basis", "amortized");
        badDayCount.put("day_count", "actual/999");
        assertTrue(assertThrows(RuntimeException.class, () -> Lending.loan(badDayCount))
                .getMessage().contains("unknown convention"));

        List<Map<String, Object>> big = List.of(event(FEB, "payment", usd("99999.00")));
        assertTrue(assertLocatedRefusal(208, 13,
                () -> Lending.apply(mk("amortized", "fees_interest_principal"), big, false))
                .getMessage().contains("an overpayment is a refund"));

        assertEquals("lending.apply expects an array of events",
                assertLocatedRefusal(232, 13,
                        () -> Lending.apply(mk("amortized", "fees_interest_principal"), "bad", false))
                        .getMessage());

        List<Map<String, Object>> noDate = List.of(Map.of("kind", "payment", "amount", usd("10.00")));
        assertEquals("lending.apply: event 1 needs a date",
                assertLocatedRefusal(244, 17,
                        () -> Lending.apply(mk("amortized", "fees_interest_principal"), noDate, false))
                        .getMessage());

        List<Map<String, Object>> back = List.of(
                event(FEB, "payment", usd("100.00")),
                event(MID, "payment", usd("100.00")));
        assertTrue(assertLocatedRefusal(247, 17,
                () -> Lending.apply(mk("amortized", "fees_interest_principal"), back, false))
                .getMessage().contains("events must be in order"));

        List<Map<String, Object>> odd = List.of(event(FEB, "sneeze", usd("1.00")));
        assertTrue(assertLocatedRefusal(270, 25,
                () -> Lending.apply(mk("amortized", "fees_interest_principal"), odd, false))
                .getMessage().contains("unknown event kind"));

        List<Map<String, Object>> earlyRateChange = List.of(
                event(GbDateTime.parseCivil("2025-12-31"), "rate_change", GbNumber.parse("0.05")));
        assertEquals("lending.apply: event 1 is dated before the previous one; events must be in order",
                assertLocatedRefusal(247, 17,
                        () -> Lending.apply(mk("amortized", "fees_interest_principal"), earlyRateChange, false))
                        .getMessage());

        assertEquals("lending.payoff: the date is before the last event",
                assertLocatedRefusal(295, 13,
                        () -> Lending.payoff(mk("daily_simple", "fees_interest_principal"),
                                List.of(event(FEB, "payment", usd("100.00"))), MID))
                        .getMessage());

        Map<String, Accounting.Account> books = Accounting.chart(List.of(
                Map.of("code", "1200", "name", "AR", "kind", "asset")));
        assertEquals("lending.entries needs an account for receivable",
                assertLocatedRefusal(358, 17,
                        () -> Lending.entries(books, mk("amortized", "fees_interest_principal"), List.of(), Map.of()))
                        .getMessage());

        Map<String, Object> okLoan = mk("daily_simple", "interest_principal_fees");
        assertEquals("daily_simple", okLoan.get("basis"));
        Map<String, Object> exact = Lending.apply(mk("amortized", "fees_interest_principal"),
                List.of(event(FEB, "payment", usd("888.49"))), false);
        assertEquals("788.49", GbPrint.format(exact.get("paid_principal")));
    }

    private static GbRuntimeException assertLocatedRuntimeError(
            int code, int line, int column, Runnable action) {
        GbRuntimeException ex = assertThrows(GbRuntimeException.class, action::run);
        assertEquals(code, ex.code());
        assertEquals("stdlib/lending.bas", ex.source());
        assertEquals(line, ex.line());
        assertEquals(column, ex.column());
        return ex;
    }

    @Test
    void malformedRowsAndWrongTypeFieldsMatchNativeDiagnostics() {
        Map<String, Object> loan = mk("amortized", "fees_interest_principal");
        assertEquals("indexing expected array or record but got string; use mid for part of a string",
                assertLocatedRuntimeError(1003, 243, 28,
                        () -> Lending.apply(loan, List.of("bad event"), false)).getMessage());
        assertEquals("indexing expected array or record but got number",
                assertLocatedRuntimeError(1003, 243, 28,
                        () -> Lending.apply(loan, List.of(GbNumber.integer(123)), false)).getMessage());
        assertEquals("money comparison requires money values",
                assertLocatedRuntimeError(1003, 222, 14,
                        () -> Lending.apply(loan, List.of(Map.of("on", FEB, "kind", "payment", "amount", "bad")), false))
                        .getMessage());
        assertEquals("cannot use '+' between money and a plain number; money needs a currency -- write {USD}\"0.00\" rather than 0",
                assertLocatedRuntimeError(1003, 258, 47,
                        () -> Lending.apply(loan, List.of(Map.of("on", FEB, "kind", "fee", "amount", GbNumber.integer(123))), false))
                        .getMessage());
        assertEquals("date/time comparison requires date/time values",
                assertLocatedRuntimeError(1003, 294, 18,
                        () -> Lending.payoff(loan, List.of(), null)).getMessage());

        Map<String, Accounting.Account> books = Accounting.chart(List.of(
                Map.of("code", "1200", "name", "AR", "kind", "asset"),
                Map.of("code", "1000", "name", "Cash", "kind", "asset"),
                Map.of("code", "4100", "name", "Int", "kind", "revenue"),
                Map.of("code", "4200", "name", "Fee", "kind", "revenue")));
        Map<String, String> acc = Map.of(
                "receivable", "1200", "cash", "1000",
                "interest_income", "4100", "fee_income", "4200");
        assertEquals("indexing expected array or record but got string; use mid for part of a string",
                assertLocatedRuntimeError(1003, 243, 28,
                        () -> Lending.entries(books, loan, List.of("bad event"), acc)).getMessage());

        // Arithmetic / duration / date math with bad or missing loan fields
        Map<String, Object> badPpyLoan = new LinkedHashMap<>(loan);
        badPpyLoan.put("periods_per_year", "bad");
        assertEquals("arithmetic operator '/' expected number but got string",
                assertLocatedRuntimeError(1003, 164, 34,
                        () -> Lending.apply(badPpyLoan, List.of(event(FEB, "payment", usd("100.00"))), false))
                        .getMessage());
        Map<String, Object> zeroPpyLoan = new LinkedHashMap<>(loan);
        zeroPpyLoan.put("periods_per_year", GbNumber.integer(0));
        assertEquals("division by zero",
                assertLocatedRuntimeError(1002, 164, 34,
                        () -> Lending.apply(zeroPpyLoan, List.of(event(FEB, "payment", usd("100.00"))), false))
                        .getMessage());
        Map<String, Object> badPrincipalLoan = new LinkedHashMap<>(loan);
        badPrincipalLoan.put("principal", "bad");
        assertEquals("arithmetic operator '*' expected number but got string",
                assertLocatedRuntimeError(1003, 113, 28,
                        () -> Lending.apply(badPrincipalLoan, List.of(), false)).getMessage());
        Map<String, Object> badOpenedLoan = new LinkedHashMap<>(loan);
        badOpenedLoan.put("opened", "bad");
        assertEquals("date/time comparison requires date/time values",
                assertLocatedRuntimeError(1003, 246, 24,
                        () -> Lending.apply(badOpenedLoan, List.of(event(FEB, "payment", usd("100.00"))), false))
                        .getMessage());

        // Empty-event apply keeps opened as last_accrued_to, and payoff checks at lending.bas:294:18
        Map<String, Object> emptyOpenedBad = new LinkedHashMap<>();
        emptyOpenedBad.put("principal", usd("100.00"));
        emptyOpenedBad.put("opened", "bad");
        emptyOpenedBad.put("rate", GbNumber.parse("0.01"));
        assertEquals("date/time comparison requires date/time values",
                assertLocatedRuntimeError(1003, 294, 18,
                        () -> Lending.payoff(emptyOpenedBad, List.of(), GbDateTime.parseCivil("2026-01-01")))
                        .getMessage());

        // Native-checked field/null guards for periodRate, payment, schedule, loan, apply, entries
        assertEquals("field access expects a record",
                assertLocatedRuntimeError(1003, 88, 9, () -> Lending.periodRate(null)).getMessage());
        assertEquals("unknown record field: rate",
                assertLocatedRuntimeError(1003, 88, 34, () -> Lending.periodRate(Map.of())).getMessage());
        assertEquals("unknown record field: periods_per_year",
                assertLocatedRuntimeError(1003, 88, 42,
                        () -> Lending.periodRate(Map.of("rate", GbNumber.parse("0.12")))).getMessage());
        assertEquals("unknown record field: term",
                assertLocatedRuntimeError(1003, 95, 45,
                        () -> Lending.payment(Map.of("rate", GbNumber.parse("0.12"), "periods_per_year", GbNumber.integer(12))))
                        .getMessage());
        assertEquals("unknown record field: principal",
                assertLocatedRuntimeError(1003, 95, 53,
                        () -> Lending.payment(Map.of("rate", GbNumber.parse("0.12"),
                                "periods_per_year", GbNumber.integer(12), "term", GbNumber.integer(12))))
                        .getMessage());
        assertEquals("unknown record field: term",
                assertLocatedRuntimeError(1003, 99, 50,
                        () -> Lending.schedule(Map.of("rate", GbNumber.parse("0.12"), "periods_per_year", GbNumber.integer(12))))
                        .getMessage());
        assertEquals("unknown record field: principal",
                assertLocatedRuntimeError(1003, 99, 58,
                        () -> Lending.schedule(Map.of("rate", GbNumber.parse("0.12"),
                                "periods_per_year", GbNumber.integer(12), "term", GbNumber.integer(12))))
                        .getMessage());
        assertEquals("field access expects a record",
                assertLocatedRuntimeError(1003, 234, 9, () -> Lending.apply(null, List.of(), false)).getMessage());
        assertEquals("unknown record field: principal",
                assertLocatedRuntimeError(1003, 234, 26, () -> Lending.apply(Map.of(), List.of(), false)).getMessage());
        assertEquals("unknown record field: opened",
                assertLocatedRuntimeError(1003, 237, 15,
                        () -> Lending.apply(Map.of("principal", usd("100.00")), List.of(), false)).getMessage());
        Map<String, Object> noPpyLoan = new LinkedHashMap<>(loan);
        noPpyLoan.remove("periods_per_year");
        assertEquals("unknown record field: periods_per_year",
                assertLocatedRuntimeError(1003, 164, 37,
                        () -> Lending.apply(noPpyLoan, List.of(event(FEB, "payment", usd("100.00"))), false))
                        .getMessage());
        assertEquals("indexing expected array or record but got nothing",
                assertLocatedRuntimeError(1003, 357, 35,
                        () -> Lending.entries(books, loan, List.of(), null)).getMessage());
        GbRuntimeException badEntriesDate = assertThrows(GbRuntimeException.class,
                () -> Lending.entries(books, Map.of("principal", usd("100.00"), "opened", "bad"), List.of(), acc));
        assertEquals(2000, badEntriesDate.code());
        assertEquals("stdlib/accounting.bas", badEntriesDate.source());
        assertEquals(126, badEntriesDate.line());
        assertEquals(13, badEntriesDate.column());
        assertEquals("accounting.entry expects a date", badEntriesDate.getMessage());

        // day_count delegates to Finance.yearFraction (exact finance.bas:389:9 diagnostic)
        Map<String, Object> dayCount5 = new LinkedHashMap<>(loan);
        dayCount5.put("day_count", GbNumber.integer(5));
        org.gbasic.migration.runtime.GbError dc5 = assertThrows(
                org.gbasic.migration.runtime.GbError.class, () -> Lending.loan(dayCount5));
        assertEquals(389, dc5.line());
        assertEquals(9, dc5.column());
        assertEquals("finance.year_fraction: unknown convention \"5\" -- use actual/360, actual/365, actual/actual or 30/360",
                dc5.getMessage());
        Map<String, Object> dayCountMap = new LinkedHashMap<>(loan);
        dayCountMap.put("day_count", Map.of());
        org.gbasic.migration.runtime.GbError dcMap = assertThrows(
                org.gbasic.migration.runtime.GbError.class, () -> Lending.loan(dayCountMap));
        assertEquals(389, dcMap.line());
        assertEquals(9, dcMap.column());
        assertEquals("finance.year_fraction: unknown convention \"{}\" -- use actual/360, actual/365, actual/actual or 30/360",
                dcMap.getMessage());

        Map<String, Object> dayCountNamedRec = new LinkedHashMap<>(loan);
        dayCountNamedRec.put("day_count", Map.of("name", "actual/365"));
        org.gbasic.migration.runtime.GbError dcNamed = assertThrows(
                org.gbasic.migration.runtime.GbError.class, () -> Lending.loan(dayCountNamedRec));
        assertEquals(389, dcNamed.line());
        assertEquals(9, dcNamed.column());
        assertEquals("finance.year_fraction: unknown convention \"{\"name\":\"actual/365\"}\" -- use actual/360, actual/365, actual/actual or 30/360",
                dcNamed.getMessage());

        Map<String, Object> dayCountArray = new LinkedHashMap<>(loan);
        dayCountArray.put("day_count", List.of(GbNumber.integer(1), "a"));
        org.gbasic.migration.runtime.GbError dcArr = assertThrows(
                org.gbasic.migration.runtime.GbError.class, () -> Lending.loan(dayCountArray));
        assertEquals(389, dcArr.line());
        assertEquals(9, dcArr.column());
        assertEquals("finance.year_fraction: unknown convention \"[1,\"a\"]\" -- use actual/360, actual/365, actual/actual or 30/360",
                dcArr.getMessage());

        Map<String, Object> dayCountBool = new LinkedHashMap<>(loan);
        dayCountBool.put("day_count", Boolean.TRUE);
        org.gbasic.migration.runtime.GbError dcBool = assertThrows(
                org.gbasic.migration.runtime.GbError.class, () -> Lending.loan(dayCountBool));
        assertEquals(389, dcBool.line());
        assertEquals(9, dcBool.column());
        assertEquals("finance.year_fraction: unknown convention \"true\" -- use actual/360, actual/365, actual/actual or 30/360",
                dcBool.getMessage());
    }

    private static void assertOnlyGbRuntimeOrSuccess(Runnable action) {
        try {
            action.run();
        } catch (GbRuntimeException | org.gbasic.migration.runtime.GbError expected) {
            assertTrue(expected.getMessage() != null);
        }
    }

    @Test
    void everyPublicEntryPointNeverLeaksRawJavaExceptions() {
        Object[] badValues = { "bad", GbNumber.integer(42), GbPrint.Missing.UNKNOWN, Map.of(), null };
        List<String> loanFields = List.of(
                "principal", "rate", "term", "opened", "basis", "waterfall", "day_count", "periods_per_year");
        Map<String, Accounting.Account> books = Accounting.chart(List.of(
                Map.of("code", "1200", "name", "AR", "kind", "asset"),
                Map.of("code", "1000", "name", "Cash", "kind", "asset"),
                Map.of("code", "4100", "name", "Int", "kind", "revenue"),
                Map.of("code", "4200", "name", "Fee", "kind", "revenue")));
        Map<String, String> acc = Map.of(
                "receivable", "1200", "cash", "1000",
                "interest_income", "4100", "fee_income", "4200");

        Map<String, Object> baseLoan = mk("amortized", "fees_interest_principal");
        for (Object bad : badValues) {
            assertOnlyGbRuntimeOrSuccess(() -> Lending.loan(bad));
            assertOnlyGbRuntimeOrSuccess(() -> Lending.apply(baseLoan, bad, false));
            assertOnlyGbRuntimeOrSuccess(() -> Lending.payoff(baseLoan, bad, FEB));
            assertOnlyGbRuntimeOrSuccess(() -> Lending.ltv(bad, usd("100.00")));
            assertOnlyGbRuntimeOrSuccess(() -> Lending.dti(bad, usd("100.00")));
            assertOnlyGbRuntimeOrSuccess(() -> Lending.paymentToIncome(bad, usd("100.00")));
            assertOnlyGbRuntimeOrSuccess(() -> Lending.dscr(bad, usd("100.00")));
        }

        for (String field : loanFields) {
            for (Object bad : badValues) {
                Map<String, Object> mutated = new LinkedHashMap<>(baseLoan);
                if (bad == null) {
                    mutated.remove(field);
                } else {
                    mutated.put(field, bad);
                }
                assertOnlyGbRuntimeOrSuccess(() -> Lending.loan(mutated));
                assertOnlyGbRuntimeOrSuccess(() -> Lending.periodRate(mutated));
                assertOnlyGbRuntimeOrSuccess(() -> Lending.payment(mutated));
                assertOnlyGbRuntimeOrSuccess(() -> Lending.schedule(mutated));
                assertOnlyGbRuntimeOrSuccess(() -> Lending.apply(mutated, List.of(), false));
                assertOnlyGbRuntimeOrSuccess(() -> Lending.apply(mutated, List.of(event(FEB, "payment", usd("100.00"))), false));
                assertOnlyGbRuntimeOrSuccess(() -> Lending.payoff(mutated, List.of(), FEB));
                assertOnlyGbRuntimeOrSuccess(() -> Lending.entries(books, mutated, List.of(), acc));
            }
        }
        assertOnlyGbRuntimeOrSuccess(() -> Lending.periodRate(null));
        assertOnlyGbRuntimeOrSuccess(() -> Lending.payment(null));
        assertOnlyGbRuntimeOrSuccess(() -> Lending.schedule(null));
        assertOnlyGbRuntimeOrSuccess(() -> Lending.apply(null, List.of(), false));
        assertOnlyGbRuntimeOrSuccess(() -> Lending.apply(Map.of(), List.of(), false));
        assertOnlyGbRuntimeOrSuccess(() -> Lending.payoff(null, List.of(), FEB));
        assertOnlyGbRuntimeOrSuccess(() -> Lending.payoff(Map.of(), List.of(), FEB));
        assertOnlyGbRuntimeOrSuccess(() -> Lending.entries(books, null, List.of(), acc));
        assertOnlyGbRuntimeOrSuccess(() -> Lending.entries(books, Map.of(), List.of(), acc));
        assertOnlyGbRuntimeOrSuccess(() -> Lending.entries(books, baseLoan, null, acc));
        assertOnlyGbRuntimeOrSuccess(() -> Lending.entries(books, baseLoan, List.of(), null));
    }
}
