package org.gbasic.migration.stdlib;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.gbasic.migration.runtime.GbDateTime;
import org.gbasic.migration.runtime.GbDuration;
import org.gbasic.migration.runtime.GbNumber;
import org.gbasic.migration.runtime.GbPrint;
import org.gbasic.migration.runtime.GbRuntimeException;
import org.gbasic.migration.runtime.Money;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;

import static org.gbasic.migration.runtime.GbPrint.Missing.UNKNOWN;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Source-derived portfolio, boundary, and located diagnostic parity tests for
 * {@code stdlib/credit.bas} ({@link Credit}).
 */
class CreditTest {

    private static final GbDateTime D1 = GbDateTime.parseCivil("2026-01-01");
    private static final GbDateTime D2 = GbDateTime.parseCivil("2026-02-01");
    private static final GbDateTime D3 = GbDateTime.parseCivil("2026-03-01");
    private static final Money M100 = Money.of("USD", "100.00");
    private static final Money M1000 = Money.of("USD", "1000.00");

    @Test
    void metadataListsReturnFreshCopiesWithExactValues() {
        assertEquals(List.of("mba", "ots"), Credit.methods());
        assertEquals(
                List.of("current", "dpd_30", "dpd_60", "dpd_90", "dpd_120_plus", "paid_off", "charged_off"),
                Credit.buckets());
        assertEquals(List.of("paid_off", "charged_off"), Credit.absorbing());
    }

    @Test
    void bucketCoversMbaAndOtsLadderBoundariesAndFutureDates() {
        GbDateTime asOf = GbDateTime.parseCivil("2026-06-01");
        assertEquals("current", Credit.bucket(List.of(), asOf, "mba"));
        assertEquals("current", Credit.bucket(List.of(GbDateTime.parseCivil("2026-06-02")), asOf, "mba"));
        assertEquals("dpd_30", Credit.bucket(List.of(asOf), asOf, "mba"));
        assertEquals("current", Credit.bucket(List.of(asOf), asOf, "ots"));

        assertEquals("current", Credit.bucket(List.of(asOf.plus(GbDuration.fromTotals(0, -29L * 86400))), asOf, "ots"));
        assertEquals("dpd_30", Credit.bucket(List.of(asOf.plus(GbDuration.fromTotals(0, -30L * 86400))), asOf, "ots"));
        assertEquals("dpd_30", Credit.bucket(List.of(asOf.plus(GbDuration.fromTotals(0, -59L * 86400))), asOf, "ots"));
        assertEquals("dpd_60", Credit.bucket(List.of(asOf.plus(GbDuration.fromTotals(0, -60L * 86400))), asOf, "ots"));
        assertEquals("dpd_60", Credit.bucket(List.of(asOf.plus(GbDuration.fromTotals(0, -89L * 86400))), asOf, "ots"));
        assertEquals("dpd_90", Credit.bucket(List.of(asOf.plus(GbDuration.fromTotals(0, -90L * 86400))), asOf, "ots"));
        assertEquals("dpd_90", Credit.bucket(List.of(asOf.plus(GbDuration.fromTotals(0, -119L * 86400))), asOf, "ots"));
        assertEquals("dpd_120_plus", Credit.bucket(List.of(asOf.plus(GbDuration.fromTotals(0, -120L * 86400))), asOf, "ots"));

        List<GbDateTime> fourDue = List.of(
                GbDateTime.parseCivil("2026-02-01"),
                GbDateTime.parseCivil("2026-03-01"),
                GbDateTime.parseCivil("2026-04-01"),
                GbDateTime.parseCivil("2026-05-01"));
        assertEquals("dpd_120_plus", Credit.bucket(fourDue, asOf, "mba"));
        assertEquals("dpd_90", Credit.bucket(fourDue.subList(0, 3), asOf, "mba"));
        assertEquals("dpd_60", Credit.bucket(fourDue.subList(0, 2), asOf, "mba"));
    }

    @Test
    @SuppressWarnings("unchecked")
    void fullSixtyLoanPortfolioMatchesCreditTestInvariants() {
        List<Map<String, Object>> specs = new ArrayList<>();
        specs.addAll(cohort(101, 20, "2026-01-05", "2026-03-25", ""));
        specs.addAll(cohort(202, 20, "2026-04-05", "2026-06-25", "M"));
        specs.addAll(cohort(303, 20, "2026-07-05", "2026-09-25", "Z"));
        assertEquals(60, specs.size());

        List<Integer> badAt = Fake.sample(4242, 20, 4);
        Set<String> badIds = new LinkedHashSet<>();
        for (int idx : badAt) {
            badIds.add((String) specs.get(20 + idx).get("id"));
        }
        assertEquals(4, badIds.size());
        assertTrue(((String) specs.get(20 + badAt.get(0)).get("id")).startsWith("M"));

        List<Integer> eligible = new ArrayList<>();
        for (int i = 0; i < 20; i++) {
            if (!badIds.contains(specs.get(20 + i).get("id"))) {
                eligible.add(i);
            }
        }
        Set<String> prepayIds = new LinkedHashSet<>();
        for (int j : Fake.sample(77, eligible.size(), 4)) {
            prepayIds.add((String) specs.get(20 + eligible.get(j)).get("id"));
        }
        assertEquals(4, prepayIds.size());

        List<Map<String, Object>> book = new ArrayList<>();
        for (Map<String, Object> s : specs) {
            Map<String, Object> l = termsFor(s);
            String id = (String) s.get("id");
            int nPaid = badIds.contains(id) ? 2 : 24;
            List<Map<String, Object>> evs = payStream(l, nPaid);
            if (prepayIds.contains(id)) {
                evs = payStream(l, 12);
                GbDateTime clearOn = ((GbDateTime) l.get("opened")).plus(GbDuration.fromTotals(13, 0));
                Map<String, Object> quote = Lending.payoff(l, evs, clearOn);
                evs.add(paymentEvent(clearOn, (Money) quote.get("total")));
            }
            Map<String, Object> entry = new LinkedHashMap<>();
            entry.put("id", id);
            entry.put("loan", l);
            entry.put("events", evs);
            book.add(entry);
        }

        List<GbDateTime> observedOn = new ArrayList<>();
        GbDateTime anchor = GbDateTime.parseCivil("2026-01-01");
        for (int k = 0; k <= 23; k++) {
            observedOn.add(anchor.plus(GbDuration.fromTotals(k, 0)));
        }

        List<Map<String, Object>> table = Credit.observe(book, observedOn, "mba");
        assertTrue(Credit.check(table).exactValue().longValue() > 0);

        // No loan observed before opened
        for (Map<String, Object> r : table) {
            assertTrue(((GbDateTime) r.get("as_of")).compareTo((GbDateTime) r.get("opened")) >= 0);
        }

        // Bridge parity with Lending.apply
        Map<String, Object> probe = book.get(0);
        String probeId = (String) probe.get("id");
        Map<String, Object> probeLoan = (Map<String, Object>) probe.get("loan");
        List<Map<String, Object>> probeEvents = (List<Map<String, Object>>) probe.get("events");
        int tested = 0;
        for (Map<String, Object> r : table) {
            if (probeId.equals(r.get("id"))) {
                GbDateTime asOf = (GbDateTime) r.get("as_of");
                List<Map<String, Object>> soFar = new ArrayList<>();
                for (Map<String, Object> e : probeEvents) {
                    if (((GbDateTime) e.get("on")).compareTo(asOf) <= 0) {
                        soFar.add(e);
                    }
                }
                Map<String, Object> st = Lending.apply(probeLoan, soFar, false);
                assertEquals(0, ((Money) st.get("balance")).compareTo((Money) r.get("balance")));
                tested++;
            }
        }
        assertTrue(tested > 20);

        // Reconciliation across consecutive populated dates
        for (int k = 1; k < observedOn.size() - 1; k++) {
            Map<String, Object> m = Credit.migration(table, observedOn.get(k), observedOn.get(k + 1));
            Map<String, GbNumber> starting = (Map<String, GbNumber>) m.get("starting");
            Map<String, GbNumber> unobserved = (Map<String, GbNumber>) m.get("unobserved");
            Map<String, Map<String, GbNumber>> counts = (Map<String, Map<String, GbNumber>>) m.get("counts");
            for (String b : Credit.buckets()) {
                long rowSum = unobserved.get(b).exactValue().longValue();
                for (String c : Credit.buckets()) {
                    rowSum += counts.get(b).get(c).exactValue().longValue();
                }
                assertEquals(starting.get(b).exactValue().longValue(), rowSum);
            }
        }

        // Silent accounts -> unobserved reported and matrix reconciles + roll rates sum to 1 + empty bucket unknown
        GbDateTime tFrom = observedOn.get(15);
        GbDateTime tTo = observedOn.get(16);
        Set<String> silentIds = Set.of(
                (String) specs.get(0).get("id"),
                (String) specs.get(1).get("id"),
                (String) specs.get(2).get("id"),
                (String) specs.get(3).get("id"));
        List<Map<String, Object>> withSilent = new ArrayList<>();
        for (Map<String, Object> r : table) {
            if (silentIds.contains(r.get("id")) && ((GbDateTime) r.get("as_of")).compareTo(tTo) == 0) {
                continue;
            }
            withSilent.add(r);
        }
        Map<String, Object> ms = Credit.migration(withSilent, tFrom, tTo);
        Map<String, GbNumber> unobs = (Map<String, GbNumber>) ms.get("unobserved");
        long totalUnobs = 0;
        for (String b : Credit.buckets()) {
            totalUnobs += unobs.get(b).exactValue().longValue();
        }
        assertEquals(4L, totalUnobs);

        Map<String, Object> rr = Credit.rollRates(withSilent, tFrom, tTo);
        Map<String, Map<String, Object>> rates = (Map<String, Map<String, Object>>) rr.get("rates");
        Map<String, Object> rrUnobs = (Map<String, Object>) rr.get("unobserved");
        Map<String, GbNumber> rrStart = (Map<String, GbNumber>) rr.get("starting");
        boolean sawEmpty = false;
        for (String b : Credit.buckets()) {
            if (rrStart.get(b).exactValue().longValue() == 0L) {
                sawEmpty = true;
                assertSame(UNKNOWN, rrUnobs.get(b));
                for (String c : Credit.buckets()) {
                    assertSame(UNKNOWN, rates.get(b).get(c));
                }
            } else {
                double sum = ((GbNumber) rrUnobs.get(b)).doubleValue();
                for (String c : Credit.buckets()) {
                    sum += ((GbNumber) rates.get(b).get(c)).doubleValue();
                }
                assertEquals(1.0, sum, 1e-12);
            }
        }
        assertTrue(sawEmpty);

        // Vintage: original vs outstanding, planted cohort 4/20 at age 9, clean neighbors, triangle stopping
        Map<String, Object> vOrig = Credit.vintage(table, Map.of("basis", "original", "cohort_by", "quarter"));
        Map<String, Object> vOut = Credit.vintage(table, Map.of("basis", "outstanding", "cohort_by", "quarter"));
        Map<String, List<Map<String, Object>>> sOrig = (Map<String, List<Map<String, Object>>>) vOrig.get("series");
        Map<String, List<Map<String, Object>>> sOut = (Map<String, List<Map<String, Object>>>) vOut.get("series");

        assertEquals(0.2, rateAt(sOrig, "2026-Q2", 9).doubleValue(), 1e-12);
        assertEquals(0.0, rateAt(sOrig, "2026-Q1", 9).doubleValue(), 1e-12);
        assertEquals(0.0, rateAt(sOrig, "2026-Q3", 9).doubleValue(), 1e-12);
        assertTrue(sOrig.get("2026-Q1").size() > sOrig.get("2026-Q3").size());

        // Monotonic cumulative curve
        double prev = 0.0;
        for (Map<String, Object> pt : sOrig.get("2026-Q2")) {
            double cur = ((GbNumber) pt.get("rate")).doubleValue();
            assertTrue(cur >= prev);
            prev = cur;
        }

        // Outstanding basis differs after prepayment (age 15) and does not double-count delinquent loans
        double orig15 = rateAt(sOrig, "2026-Q2", 15).doubleValue();
        double out15 = rateAt(sOut, "2026-Q2", 15).doubleValue();
        assertTrue(out15 > orig15);
        assertEquals(16L, atRiskAt(sOut, "2026-Q2", 15));

        // MBA vs OTS disagreement & harshness
        List<Map<String, Object>> tableOts = Credit.observe(book, observedOn, "ots");
        assertEquals(table.size(), tableOts.size());
        int diffs = 0;
        List<String> order = Credit.buckets();
        for (int i = 0; i < table.size(); i++) {
            String mbaS = (String) table.get(i).get("status");
            String otsS = (String) tableOts.get(i).get("status");
            if (!mbaS.equals(otsS)) {
                diffs++;
                assertTrue(order.indexOf(mbaS) > order.indexOf(otsS));
            }
        }
        assertTrue(diffs > 0);
    }

    @Test
    @SuppressWarnings("unchecked")
    void lossesReportsGrossRecoveriesNetSeparatelyAcrossCohortGrains() {
        GbDateTime t1 = GbDateTime.parseCivil("2026-03-01");
        GbDateTime t2 = GbDateTime.parseCivil("2026-04-01");
        GbDateTime t3 = GbDateTime.parseCivil("2026-05-01");
        List<Map<String, Object>> tbl = List.of(
                row("A", D1, t1, "charged_off", Money.of("USD", "1000.00"), null),
                row("A", D1, t2, "charged_off", Money.of("USD", "1000.00"), Money.of("USD", "150.00")),
                row("A", D1, t3, "charged_off", Money.of("USD", "1000.00"), Money.of("USD", "100.00")),
                row("B", D1, t1, "charged_off", Money.of("USD", "500.00"), null));

        // Monthly default when spec is non-record
        Map<String, Object> lMonth = Credit.losses(tbl, "ignored");
        assertEquals(List.of("2026-01"), lMonth.get("cohorts"));
        assertEquals(2L, ((GbNumber) lMonth.get("count")).exactValue().longValue());
        Map<String, Object> slot = ((Map<String, Map<String, Object>>) lMonth.get("by_cohort")).get("2026-01");
        assertEquals("1500.00", GbPrint.format(slot.get("gross")));
        assertEquals("250.00", GbPrint.format(slot.get("recoveries")));
        assertEquals("1250.00", GbPrint.format(slot.get("net")));

        // Yearly grain
        Map<String, Object> lYear = Credit.losses(tbl, Map.of("cohort_by", "year"));
        assertEquals(List.of("2026"), lYear.get("cohorts"));
    }

    @Test
    void nativeLocatedDiagnosticParityForAllRefusalAndWrongTypePaths() {
        List<Map<String, Object>> goodTbl = List.of(
                row("L1", D1, D1, "current", M1000, null),
                row("L1", D1, D2, "dpd_30", M1000, null));
        Map<String, Object> lOk = Lending.loan(Map.of(
                "principal", M1000, "rate", GbNumber.parse("0.06"), "term", GbNumber.integer(12),
                "opened", D1, "basis", "amortized", "waterfall", "fees_interest_principal", "day_count", "30/360"));
        Map<String, Object> lBiweekly = Lending.loan(Map.of(
                "principal", M1000, "rate", GbNumber.parse("0.06"), "term", GbNumber.integer(26),
                "opened", D1, "basis", "amortized", "waterfall", "fees_interest_principal", "day_count", "30/360",
                "periods_per_year", GbNumber.integer(26)));

        // bucket
        assertDiag(2000, 79, 13,
                "credit.bucket: method must be \"mba\" or \"ots\" -- they are a month apart and neither is the default (got bad)",
                () -> Credit.bucket(List.of(), D1, "bad"));
        assertDiag(2000, 83, 13, "credit.bucket expects an array of unpaid due dates",
                () -> Credit.bucket("not_array", D1, "mba"));
        assertDiag(1003, 88, 18, "date/time comparison requires date/time values",
                () -> Credit.bucket(List.of("not_date"), D1, "mba"));
        assertDiag(1003, 88, 18, "date/time comparison requires date/time values",
                () -> Credit.bucket(List.of(D1), "not_date", "mba"));

        // check
        assertDiag(2000, 123, 13, "credit: the status table must be an array of rows",
                () -> Credit.check("nope"));
        assertDiag(2000, 129, 17, "credit: row 1 is not a record",
                () -> Credit.check(List.of(GbNumber.integer(42))));
        assertDiag(2000, 133, 21, "credit: row 1 has no id",
                () -> Credit.check(List.of(Map.of("opened", D1, "as_of", D1, "status", "current"))));
        assertDiag(2000, 133, 21, "credit: row 1 has no opened",
                () -> Credit.check(List.of(Map.of("id", "L1", "as_of", D1, "status", "current"))));
        assertDiag(2000, 133, 21, "credit: row 1 has no as_of",
                () -> Credit.check(List.of(Map.of("id", "L1", "opened", D1, "status", "current"))));
        assertDiag(2000, 133, 21, "credit: row 1 has no status",
                () -> Credit.check(List.of(Map.of("id", "L1", "opened", D1, "as_of", D1))));
        assertDiag(2000, 137, 17,
                "credit: row 1 has status late, which is not a bucket (current, dpd_30, dpd_60, dpd_90, dpd_120_plus, paid_off, charged_off)",
                () -> Credit.check(List.of(Map.of("id", "L1", "opened", D1, "as_of", D1, "status", "late"))));
        assertDiag(2000, 143, 17,
                "credit: loan L1 appears twice on 2026-01-01 -- the migration count would be right and the population double",
                () -> Credit.check(List.of(
                        Map.of("id", "L1", "opened", D1, "as_of", D1, "status", "current"),
                        Map.of("id", "L1", "opened", D1, "as_of", D1, "status", "dpd_30"))));

        // migration
        assertDiag(2000, 160, 13, "credit.migration: the second date must be after the first",
                () -> Credit.migration(goodTbl, D1, D1));
        assertDiag(2000, 160, 13, "credit.migration: the second date must be after the first",
                () -> Credit.migration(goodTbl, D2, D1));
        assertDiag(2000, 169, 13,
                "credit.migration: no rows dated 2026-03-01 -- comparing against an empty date reports 100% attrition",
                () -> Credit.migration(goodTbl, D2, D3));
        assertDiag(2000, 165, 13,
                "credit.migration: no rows dated 2026-01-01 -- comparing against an empty date reports 100% attrition",
                () -> Credit.migration(List.of(Map.of("id", "L1", "opened", D1, "as_of", D3, "status", "current")), D1, D3));
        assertDiag(2000, 193, 21,
                "credit.migration: loan L1 left the paid_off bucket for current -- absorbing states do not roll",
                () -> Credit.migration(List.of(
                        Map.of("id", "L1", "opened", D1, "as_of", D1, "status", "paid_off"),
                        Map.of("id", "L1", "opened", D1, "as_of", D2, "status", "current")), D1, D2));
        assertDiag(2000, 193, 21,
                "credit.migration: loan L1 left the charged_off bucket for dpd_30 -- absorbing states do not roll",
                () -> Credit.migration(List.of(
                        Map.of("id", "L1", "opened", D1, "as_of", D1, "status", "charged_off"),
                        Map.of("id", "L1", "opened", D1, "as_of", D2, "status", "dpd_30")), D1, D2));

        // vintage
        assertDiag(2000, 280, 13, "credit.vintage expects a spec record",
                () -> Credit.vintage(goodTbl, "bad"));
        assertDiag(2000, 288, 17, "credit.vintage: nope is not a bucket",
                () -> Credit.vintage(goodTbl, Map.of("bad", List.of("nope"), "basis", "original")));
        assertDiag(2000, 293, 13,
                "credit.vintage needs a basis: \"original\" divides by the cohort as it was written, \"outstanding\" by what is still on the book, and they are different curves",
                () -> Credit.vintage(goodTbl, Map.of()));
        assertDiag(2000, 298, 13, "credit.vintage: basis must be \"original\" or \"outstanding\"",
                () -> Credit.vintage(goodTbl, Map.of("basis", "weird")));
        assertDiag(2000, 315, 17, "credit.vintage: loan L1 is observed on 2026-01-01, before it was opened",
                () -> Credit.vintage(List.of(Map.of("id", "L1", "opened", D2, "as_of", D1, "status", "current")),
                        Map.of("basis", "original")));
        assertDiag(2000, 408, 9, "credit.vintage: cohort_by must be month, quarter or year",
                () -> Credit.vintage(goodTbl, Map.of("basis", "original", "cohort_by", "week")));
        assertDiag(1003, 286, 9, "for in expects an array, a file, an sql block or a csv source",
                () -> Credit.vintage(goodTbl, Map.of("bad", GbNumber.integer(123), "basis", "original")));

        // losses
        assertDiag(2000, 444, 21,
                "credit.losses: loan L1 is charged off with no balance -- the amount written off is the number",
                () -> Credit.losses(List.of(Map.of("id", "L1", "opened", D1, "as_of", D2, "status", "charged_off")), Map.of()));
        assertDiag(2000, 444, 21,
                "credit.losses: loan L1 is charged off with no balance -- the amount written off is the number",
                () -> Credit.losses(List.of(Map.of("id", "L1", "opened", D1, "as_of", D2, "status", "charged_off",
                        "balance", GbNumber.integer(100))), Map.of()));
        assertDiag(2000, 456, 21, "credit.losses: loan L1 has a recovery that is not money",
                () -> Credit.losses(List.of(
                        row("L1", D1, D2, "charged_off", M1000, null),
                        Map.of("id", "L1", "opened", D1, "as_of", D3, "status", "charged_off",
                                "balance", M1000, "recovery", GbNumber.integer(50))), Map.of()));
        assertDiag(2000, 460, 21,
                "credit.losses: loan L1 reports a recovery on 2026-02-01 that is not after a charge-off -- money before the write-off is a payment",
                () -> Credit.losses(List.of(row("L1", D1, D2, "current", M1000, M100)), Map.of()));
        assertDiag(2000, 460, 21,
                "credit.losses: loan L1 reports a recovery on 2026-02-01 that is not after a charge-off -- money before the write-off is a payment",
                () -> Credit.losses(List.of(row("L1", D1, D2, "charged_off", M1000, M100)), Map.of()));
        assertDiag(2000, 408, 9, "credit.vintage: cohort_by must be month, quarter or year",
                () -> Credit.losses(goodTbl, Map.of("cohort_by", "week")));

        // observe
        assertDiag(2000, 508, 13, "credit.observe expects a non-empty array of loans",
                () -> Credit.observe("bad", List.of(D1), "mba"));
        assertDiag(2000, 508, 13, "credit.observe expects a non-empty array of loans",
                () -> Credit.observe(List.of(), List.of(D1), "mba"));
        assertDiag(2000, 511, 13, "credit.observe: method must be \"mba\" or \"ots\"",
                () -> Credit.observe(List.of(Map.of("id", "L1", "loan", lOk)), List.of(D1), "bad"));
        assertDiag(2000, 518, 17, "credit.observe: each entry needs an id and a loan",
                () -> Credit.observe(List.of(Map.of("loan", lOk)), List.of(D1), "mba"));
        assertDiag(2000, 518, 17, "credit.observe: each entry needs an id and a loan",
                () -> Credit.observe(List.of(Map.of("id", "L1")), List.of(D1), "mba"));
        assertDiag(2000, 526, 17,
                "credit.observe: 26 periods a year does not fall on month boundaries -- due dates cannot be dated",
                () -> Credit.observe(List.of(Map.of("id", "L1", "loan", lBiweekly)), List.of(D1), "mba"));
        assertDiag(1003, 515, 22, "indexing expected array or record but got number",
                () -> Credit.observe(List.of(GbNumber.integer(42)), List.of(D1), "mba"));
        assertDiag(1003, 532, 13, "for in expects an array, a file, an sql block or a csv source",
                () -> Credit.observe(List.of(Map.of("id", "L1", "loan", lOk)), "bad", "mba"));

        // Credit.observe loan / periods_per_year / unknown / nothing / events / dates matrix (native verified)
        assertDiag(1003, 524, 29, "field access expects a record",
                () -> Credit.observe(List.of(Map.of("id", "L1", "loan", "bad")), List.of(D1), "mba"));
        assertDiag(1003, 524, 29, "field access expects a record",
                () -> Credit.observe(List.of(Map.of("id", "L1", "loan", GbPrint.Missing.NOTHING)), List.of(D1), "mba"));
        assertDiag(1003, 524, 32, "unknown record field: periods_per_year",
                () -> Credit.observe(List.of(Map.of("id", "L1", "loan", Map.of())), List.of(D1), "mba"));
        assertDiag(1002, 524, 29, "division by zero",
                () -> Credit.observe(List.of(Map.of("id", "L1", "loan", Map.of("periods_per_year", GbNumber.integer(0)))),
                        List.of(D1), "mba"));
        assertDiag(1003, 524, 29, "arithmetic operator '/' expected number but got string",
                () -> Credit.observe(List.of(Map.of("id", "L1", "loan", Map.of("periods_per_year", "12"))),
                        List.of(D1), "mba"));
        assertDiag(1003, 524, 29, "arithmetic operator '/' expected number but got nothing",
                () -> Credit.observe(List.of(Map.of("id", "L1", "loan", Map.of("periods_per_year", GbPrint.Missing.NOTHING))),
                        List.of(D1), "mba"));
        assertDiag(1003, 525, 27, "floor expects a number",
                () -> Credit.observe(List.of(Map.of("id", "L1", "loan", Map.of("periods_per_year", UNKNOWN))),
                        List.of(D1), "mba"));
        assertDiag(2000, 518, 17, "credit.observe: each entry needs an id and a loan",
                () -> Credit.observe(List.of(Map.of("id", "L1", "loan", UNKNOWN)), List.of(D1), "mba"));
        assertDiag(2000, 518, 17, "credit.observe: each entry needs an id and a loan",
                () -> Credit.observe(List.of(Map.of("id", UNKNOWN, "loan", lOk)), List.of(D1), "mba"));
        assertEquals(1, Credit.observe(List.of(Map.of("id", GbPrint.Missing.NOTHING, "loan", lOk)), List.of(D1), "mba").size());
        assertEquals(1, Credit.observe(List.of(Map.of("id", "L1", "loan", lOk, "events", UNKNOWN)), List.of(D1), "mba").size());
        assertDiag(1003, 542, 17, "for in expects an array, a file, an sql block or a csv source",
                () -> Credit.observe(List.of(Map.of("id", "L1", "loan", lOk, "events", "bad")), List.of(D1), "mba"));
        assertDiag(1003, 542, 17, "for in expects an array, a file, an sql block or a csv source",
                () -> Credit.observe(List.of(Map.of("id", "L1", "loan", lOk, "events", GbPrint.Missing.NOTHING)), List.of(D1), "mba"));
        assertDiag(1003, 538, 28, "date/time comparison requires date/time values",
                () -> Credit.observe(List.of(Map.of("id", "L1", "loan", lOk)), List.of("2026-02-01"), "mba"));
        assertDiag(1003, 538, 17, "unknown cannot be used as a condition",
                () -> Credit.observe(List.of(Map.of("id", "L1", "loan", lOk)), List.of(UNKNOWN), "mba"));
        assertDiag(1003, 538, 28, "date/time comparison requires date/time values",
                () -> Credit.observe(List.of(Map.of("id", "L1", "loan", lOk)), List.of(GbPrint.Missing.NOTHING), "mba"));

        // unknown / nothing / money across bucket, check, migration, vintage, losses (native verified)
        assertDiag(1003, 88, 13, "unknown cannot be used as a condition",
                () -> Credit.bucket(List.of(D1), UNKNOWN, "mba"));
        assertDiag(1003, 88, 18, "date/time comparison requires date/time values",
                () -> Credit.bucket(List.of(D1), GbPrint.Missing.NOTHING, "mba"));
        assertDiag(1003, 88, 13, "unknown cannot be used as a condition",
                () -> Credit.bucket(List.of(UNKNOWN), D1, "mba"));
        assertDiag(1003, 88, 18, "date/time comparison requires date/time values",
                () -> Credit.bucket(List.of(GbPrint.Missing.NOTHING), D1, "mba"));

        assertEquals("1", GbPrint.format(Credit.check(List.of(
                Map.of("id", GbPrint.Missing.NOTHING, "opened", D1, "as_of", D2, "status", "current")))));
        assertDiag(2000, 133, 21, "credit: row 1 has no id",
                () -> Credit.check(List.of(Map.of("id", UNKNOWN, "opened", D1, "as_of", D2, "status", "current"))));
        assertDiag(2000, 133, 21, "credit: row 1 has no status",
                () -> Credit.check(List.of(Map.of("id", "L1", "opened", D1, "as_of", D2, "status", UNKNOWN))));
        assertDiag(2000, 137, 17,
                "credit: row 1 has status nothing, which is not a bucket (current, dpd_30, dpd_60, dpd_90, dpd_120_plus, paid_off, charged_off)",
                () -> Credit.check(List.of(Map.of("id", "L1", "opened", D1, "as_of", D2, "status", GbPrint.Missing.NOTHING))));

        assertDiag(1003, 159, 9, "unknown cannot be used as a condition",
                () -> Credit.migration(goodTbl, UNKNOWN, D2));
        assertDiag(1003, 159, 22, "date/time comparison requires date/time values",
                () -> Credit.migration(goodTbl, GbPrint.Missing.NOTHING, D2));

        assertDiag(2000, 293, 13,
                "credit.vintage needs a basis: \"original\" divides by the cohort as it was written, \"outstanding\" by what is still on the book, and they are different curves",
                () -> Credit.vintage(goodTbl, Map.of("basis", UNKNOWN)));
        assertDiag(2000, 298, 13, "credit.vintage: basis must be \"original\" or \"outstanding\"",
                () -> Credit.vintage(goodTbl, Map.of("basis", GbPrint.Missing.NOTHING)));
        assertDiag(1003, 297, 18, "money comparison requires money values",
                () -> Credit.vintage(goodTbl, Map.of("basis", M100)));
        assertDiag(1003, 286, 9, "for in expects an array, a file, an sql block or a csv source",
                () -> Credit.vintage(goodTbl, Map.of("basis", "original", "bad", GbPrint.Missing.NOTHING)));
        assertDiag(2000, 408, 9, "credit.vintage: cohort_by must be month, quarter or year",
                () -> Credit.vintage(goodTbl, Map.of("basis", "original", "cohort_by", GbPrint.Missing.NOTHING)));
        assertDiag(1003, 399, 18, "money comparison requires money values",
                () -> Credit.vintage(goodTbl, Map.of("basis", "original", "cohort_by", M100)));

        assertDiag(2000, 408, 9, "credit.vintage: cohort_by must be month, quarter or year",
                () -> Credit.losses(goodTbl, Map.of("cohort_by", GbPrint.Missing.NOTHING)));
        assertDiag(1003, 399, 18, "money comparison requires money values",
                () -> Credit.losses(goodTbl, Map.of("cohort_by", M100)));
        assertEquals("1", GbPrint.format(Credit.losses(List.of(
                Map.of("id", "L1", "opened", D1, "as_of", D2, "status", "charged_off",
                        "balance", M1000, "recovery", UNKNOWN)), Map.of()).get("count")));
        assertDiag(2000, 456, 21, "credit.losses: loan L1 has a recovery that is not money",
                () -> Credit.losses(List.of(
                        Map.of("id", "L1", "opened", D1, "as_of", D2, "status", "charged_off",
                                "balance", M1000, "recovery", GbPrint.Missing.NOTHING)), Map.of()));
    }

    private static void assertDiag(int code, int line, int col, String message, Executable call) {
        GbRuntimeException ex = assertThrows(GbRuntimeException.class, call);
        assertEquals(code, ex.code());
        assertEquals("stdlib/credit.bas", ex.source());
        assertEquals(line, ex.line());
        assertEquals(col, ex.column());
        assertEquals(message, ex.getMessage());
    }

    private static List<Map<String, Object>> cohort(long seed, int n, String fromIso, String toIso, String prefix) {
        Map<String, Object> spec = new LinkedHashMap<>();
        spec.put("from", GbDateTime.parseCivil(fromIso));
        spec.put("to", GbDateTime.parseCivil(toIso));
        spec.put("currency", "USD");
        spec.put("median", GbNumber.integer(20000));
        spec.put("sigma", GbNumber.parse("0.4"));
        spec.put("terms", List.of(GbNumber.integer(36)));
        List<Map<String, Object>> raw = Fake.portfolio(seed, n, spec);
        if (prefix.isEmpty()) {
            return raw;
        }
        List<Map<String, Object>> out = new ArrayList<>(raw.size());
        for (Map<String, Object> s : raw) {
            Map<String, Object> copy = new LinkedHashMap<>(s);
            copy.put("id", prefix + s.get("id"));
            out.add(copy);
        }
        return out;
    }

    private static Map<String, Object> termsFor(Map<String, Object> s) {
        Map<String, Object> spec = new LinkedHashMap<>();
        spec.put("principal", s.get("principal"));
        Object rawRate = s.get("rate");
        spec.put("rate", rawRate instanceof GbNumber ? rawRate : GbNumber.parse(rawRate.toString()));
        spec.put("term", s.get("term"));
        spec.put("opened", s.get("opened"));
        spec.put("basis", "amortized");
        spec.put("waterfall", "fees_interest_principal");
        spec.put("day_count", "30/360");
        return Lending.loan(spec);
    }

    private static List<Map<String, Object>> payStream(Map<String, Object> l, int howMany) {
        Money due = Lending.payment(l);
        GbDateTime opened = (GbDateTime) l.get("opened");
        List<Map<String, Object>> out = new ArrayList<>(howMany);
        for (int k = 1; k <= howMany; k++) {
            out.add(paymentEvent(opened.plus(GbDuration.fromTotals(k, 0)), due));
        }
        return out;
    }

    private static Map<String, Object> paymentEvent(GbDateTime on, Money amount) {
        Map<String, Object> e = new LinkedHashMap<>();
        e.put("on", on);
        e.put("kind", "payment");
        e.put("amount", amount);
        return e;
    }

    private static GbNumber rateAt(Map<String, List<Map<String, Object>>> series, String cohort, long age) {
        for (Map<String, Object> p : series.get(cohort)) {
            if (((GbNumber) p.get("age")).exactValue().longValue() == age) {
                return (GbNumber) p.get("rate");
            }
        }
        throw new AssertionError("missing age " + age + " for " + cohort);
    }

    private static long atRiskAt(Map<String, List<Map<String, Object>>> series, String cohort, long age) {
        for (Map<String, Object> p : series.get(cohort)) {
            if (((GbNumber) p.get("age")).exactValue().longValue() == age) {
                return ((GbNumber) p.get("at_risk")).exactValue().longValue();
            }
        }
        throw new AssertionError("missing age " + age + " for " + cohort);
    }

    private static Map<String, Object> row(
            String id, GbDateTime opened, GbDateTime asOf, String status, Money balance, Money recovery) {
        Map<String, Object> r = new LinkedHashMap<>();
        r.put("id", id);
        r.put("opened", opened);
        r.put("as_of", asOf);
        r.put("status", status);
        if (balance != null) {
            r.put("balance", balance);
        }
        if (recovery != null) {
            r.put("recovery", recovery);
        }
        return r;
    }
}
