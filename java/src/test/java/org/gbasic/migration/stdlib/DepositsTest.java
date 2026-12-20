package org.gbasic.migration.stdlib;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.gbasic.migration.runtime.GbDateTime;
import org.gbasic.migration.runtime.GbNumber;
import org.gbasic.migration.runtime.GbPrint;
import org.gbasic.migration.runtime.GbRuntimeException;
import org.gbasic.migration.runtime.Money;
import org.junit.jupiter.api.Test;

class DepositsTest {
    private static final GbDateTime OPENED = GbDateTime.parseCivil("2026-01-01");
    private static final GbDateTime EOM = GbDateTime.parseCivil("2026-01-31");
    private static final GbDateTime MID = GbDateTime.parseCivil("2026-01-21");

    private static Money usd(String amount) {
        return Money.of("USD", amount);
    }

    private static Map<String, Object> mk(String method) {
        Map<String, Object> spec = new LinkedHashMap<>();
        spec.put("opened", OPENED);
        spec.put("balance", usd("10000.00"));
        spec.put("rate", GbNumber.parse("0.05"));
        spec.put("day_count", "actual/365");
        spec.put("balance_method", method);
        spec.put("crediting", GbNumber.integer(30));
        return Deposits.account(spec);
    }

    private static Map<String, Object> event(GbDateTime on, String kind, Money amount) {
        Map<String, Object> e = new LinkedHashMap<>();
        e.put("on", on);
        e.put("kind", kind);
        e.put("amount", amount);
        return e;
    }

    @Test
    void nativeDepositsSuiteBalanceMethods() {
        List<Map<String, Object>> big = List.of(event(MID, "withdrawal", usd("9000.00")));
        Map<String, Object> d = Deposits.apply(mk("daily"), big, EOM);
        Map<String, Object> n = Deposits.apply(mk("minimum"), big, EOM);
        assertEquals("28.77", GbPrint.format(d.get("credited")));
        assertEquals("4.11", GbPrint.format(n.get("credited")));
        assertNotEquals(d.get("credited"), n.get("credited"));

        Map<String, Object> a = Deposits.apply(mk("average_daily"), big, EOM);
        assertEquals(d.get("credited"), a.get("credited"));
    }

    @Test
    void nativeDepositsSuiteCompoundingVersusCrediting() {
        GbDateTime yearEnd = GbDateTime.parseCivil("2026-12-31");
        Map<String, Object> plain = Deposits.apply(mk("daily"), List.of(), yearEnd);
        Money credited = (Money) plain.get("credited");
        Money balance = (Money) plain.get("balance");
        Money accrued = (Money) plain.get("accrued");
        Money available = (Money) plain.get("available");
        assertTrue(credited.compareTo(usd("500.00")) > 0);
        assertEquals(usd("10000.00").add(credited), balance);
        assertTrue(accrued.compareTo(usd("0.00")) > 0);
        assertEquals(balance.add(accrued), available);
    }

    @Test
    void nativeDepositsSuiteTiers() {
        List<Map<String, Object>> tiers = List.of(
                Map.of("from", usd("0.00"), "rate", GbNumber.parse("0.01")),
                Map.of("from", usd("10000.00"), "rate", GbNumber.parse("0.03")),
                Map.of("from", usd("50000.00"), "rate", GbNumber.parse("0.05")));
        assertEquals("0.05", GbPrint.format(Deposits.tieredRate(tiers, usd("60000.00"), "whole")));
        assertEquals("0.01", GbPrint.format(Deposits.tieredRate(tiers, usd("500.00"), "whole")));

        GbDateTime oneYear = GbDateTime.parseCivil("2027-01-01");
        Money portioned = (Money) Deposits.tieredInterest(tiers, usd("60000.00"), OPENED, oneYear, "actual/365");
        Object wholeRate = Deposits.tieredRate(tiers, usd("60000.00"), "whole");
        Money wholeAmt = Finance.accrue(usd("60000.00"), wholeRate, OPENED, oneYear, "actual/365");
        assertNotEquals(portioned, wholeAmt);
        assertTrue(portioned.compareTo(wholeAmt) < 0);
        // 10000*0.01 + 40000*0.03 + 10000*0.05 = 100 + 1200 + 500 = 1800.00
        assertEquals("1800.00", GbPrint.format(portioned));
    }

    @Test
    void nativeDepositsSuiteCertificates() {
        Map<String, Object> spec = new LinkedHashMap<>();
        spec.put("opened", OPENED);
        spec.put("balance", usd("10000.00"));
        spec.put("rate", GbNumber.parse("0.05"));
        spec.put("day_count", "actual/365");
        spec.put("balance_method", "daily");
        spec.put("crediting", GbNumber.integer(30));
        spec.put("term_days", GbNumber.integer(365));
        spec.put("penalty_days", GbNumber.integer(90));
        Map<String, Object> cd = Deposits.certificate(spec);

        GbDateTime early = GbDateTime.parseCivil("2026-02-01");
        Map<String, Object> r = Deposits.redeem(cd, early);
        assertEquals("42.47", GbPrint.format(r.get("interest")));
        assertEquals("123.29", GbPrint.format(r.get("penalty")));
        assertEquals(Boolean.TRUE, r.get("principal_reduced"));
        assertEquals("9919.18", GbPrint.format(r.get("proceeds")));

        // Later early redemption where interest > penalty -> principal_reduced is false
        GbDateTime late = GbDateTime.parseCivil("2026-10-01");
        Map<String, Object> rl = Deposits.redeem(cd, late);
        assertEquals(Boolean.FALSE, rl.get("principal_reduced"));
        assertTrue(((Money) rl.get("penalty")).compareTo(usd("0.00")) > 0);

        GbDateTime matured = (GbDateTime) Deposits.matures(cd);
        Map<String, Object> m = Deposits.redeem(cd, matured);
        assertEquals(usd("0.00"), m.get("penalty"));
        assertEquals(Boolean.FALSE, m.get("principal_reduced"));
        assertEquals(usd("10000.00").add((Money) m.get("interest")), m.get("proceeds"));
    }

    @Test
    void depositEventAndControls() {
        Map<String, Object> okAcct = mk("average_daily");
        assertEquals("average_daily", okAcct.get("balance_method"));

        List<Map<String, Object>> fine = List.of(event(MID, "withdrawal", usd("100.00")));
        Map<String, Object> okState = Deposits.apply(mk("daily"), fine, EOM);
        assertEquals(usd("10000.00").subtract(usd("100.00")).add((Money) okState.get("credited")),
                okState.get("balance"));

        List<Map<String, Object>> dep = List.of(event(MID, "deposit", usd("5000.00")));
        Map<String, Object> depState = Deposits.apply(mk("daily"), dep, EOM);
        assertEquals(usd("15000.00").add((Money) depState.get("credited")), depState.get("balance"));
    }

    private static GbRuntimeException assertLocatedRefusal(int line, int column, Runnable action) {
        GbRuntimeException ex = assertThrows(GbRuntimeException.class, action::run);
        assertEquals(2000, ex.code());
        assertEquals("stdlib/deposits.bas", ex.source());
        assertEquals(line, ex.line());
        assertEquals(column, ex.column());
        return ex;
    }

    @Test
    void refusalsAndExactBoundaries() {
        assertEquals("deposits.account expects a record",
                assertLocatedRefusal(31, 13, () -> Deposits.account("nope")).getMessage());

        Map<String, Object> missingMethod = new LinkedHashMap<>();
        missingMethod.put("opened", OPENED);
        missingMethod.put("balance", usd("1.00"));
        missingMethod.put("rate", GbNumber.parse("0.01"));
        missingMethod.put("day_count", "actual/365");
        missingMethod.put("crediting", GbNumber.integer(30));
        assertEquals("deposits.account needs a balance_method",
                assertLocatedRefusal(36, 17, () -> Deposits.account(missingMethod)).getMessage());

        Map<String, Object> badBal = new LinkedHashMap<>(missingMethod);
        badBal.put("balance_method", "daily");
        badBal.put("balance", GbNumber.integer(100));
        assertEquals("deposits.account expects the opening balance as money",
                assertLocatedRefusal(40, 13, () -> Deposits.account(badBal)).getMessage());

        Map<String, Object> badOpened = new LinkedHashMap<>(missingMethod);
        badOpened.put("balance_method", "daily");
        badOpened.put("opened", "2026-01-01");
        assertEquals("deposits.account expects an opening date",
                assertLocatedRefusal(46, 13, () -> Deposits.account(badOpened)).getMessage());

        Map<String, Object> badMethod = new LinkedHashMap<>(missingMethod);
        badMethod.put("balance_method", "vibes");
        assertTrue(assertLocatedRefusal(49, 13, () -> Deposits.account(badMethod))
                .getMessage().contains("none is the default"));

        // Exact-decimal boundary: 1.99999999999999999 must NOT round to 2 via double
        Map<String, Object> fracCrediting = new LinkedHashMap<>(missingMethod);
        fracCrediting.put("balance_method", "daily");
        fracCrediting.put("crediting", GbNumber.parse("1.99999999999999999"));
        assertEquals("deposits.account expects crediting as a whole number of days",
                assertLocatedRefusal(54, 13, () -> Deposits.account(fracCrediting)).getMessage());

        Map<String, Object> negRate = new LinkedHashMap<>(missingMethod);
        negRate.put("balance_method", "daily");
        negRate.put("rate", GbNumber.parse("-0.01"));
        assertEquals("deposits.account expects an annual rate as a number, 0 or more",
                assertLocatedRefusal(43, 13, () -> Deposits.account(negRate)).getMessage());

        List<Map<String, Object>> over = List.of(event(MID, "withdrawal", usd("99999.00")));
        assertTrue(assertLocatedRefusal(109, 17, () -> Deposits.apply(mk("daily"), over, EOM))
                .getMessage().contains("exceeds the balance"));

        List<Map<String, Object>> odd = List.of(event(MID, "transmute", usd("1.00")));
        assertTrue(assertLocatedRefusal(114, 9, () -> Deposits.apply(mk("daily"), odd, EOM))
                .getMessage().contains("unknown event kind"));

        assertEquals("deposits.apply expects an array of events",
                assertLocatedRefusal(163, 13, () -> Deposits.apply(mk("daily"), "bad", EOM)).getMessage());

        assertEquals("deposits.apply: the date is before the account opened",
                assertLocatedRefusal(166, 13,
                        () -> Deposits.apply(mk("daily"), List.of(), GbDateTime.parseCivil("2025-12-31")))
                        .getMessage());

        assertEquals("deposits.tiered_rate expects a non-empty array of tiers",
                assertLocatedRefusal(220, 13, () -> Deposits.tieredRate(List.of(), usd("100.00"), "whole"))
                        .getMessage());

        assertTrue(assertLocatedRefusal(223, 13,
                () -> Deposits.tieredRate(List.of(Map.of("from", usd("0.00"), "rate", GbNumber.parse("0.01"))),
                        usd("100.00"), "portion"))
                .getMessage().contains("use deposits.tiered_interest"));

        Map<String, Object> badCert = new LinkedHashMap<>(mk("daily"));
        assertEquals("deposits.certificate needs a term_days",
                assertLocatedRefusal(262, 17, () -> Deposits.certificate(badCert)).getMessage());

        Map<String, Object> certSpec = new LinkedHashMap<>(mk("daily"));
        certSpec.put("term_days", GbNumber.integer(365));
        certSpec.put("penalty_days", GbNumber.integer(90));
        Map<String, Object> cert = Deposits.certificate(certSpec);
        assertEquals("deposits.redeem: the date is before the certificate opened",
                assertLocatedRefusal(284, 13,
                        () -> Deposits.redeem(cert, GbDateTime.parseCivil("2025-12-31")))
                        .getMessage());

        // Zero-rate account is allowed
        Map<String, Object> zeroRate = new LinkedHashMap<>(missingMethod);
        zeroRate.put("balance_method", "daily");
        zeroRate.put("rate", GbNumber.integer(0));
        assertFalse(Deposits.account(zeroRate).isEmpty());
    }

    private static GbRuntimeException assertLocatedRuntimeError(
            int code, String source, int line, int column, Runnable action) {
        GbRuntimeException ex = assertThrows(GbRuntimeException.class, action::run);
        assertEquals(code, ex.code());
        assertEquals(source, ex.source());
        assertEquals(line, ex.line());
        assertEquals(column, ex.column());
        return ex;
    }

    @Test
    void malformedRowsAndWrongTypeFieldsMatchNativeDiagnostics() {
        Map<String, Object> acct = mk("daily");
        assertEquals("indexing expected array or record but got string; use mid for part of a string",
                assertLocatedRuntimeError(1003, "stdlib/deposits.bas", 80, 17,
                        () -> Deposits.apply(acct, List.of("bad event"), EOM)).getMessage());
        assertEquals("indexing expected array or record but got number",
                assertLocatedRuntimeError(1003, "stdlib/deposits.bas", 80, 17,
                        () -> Deposits.apply(acct, List.of(GbNumber.integer(123)), EOM)).getMessage());
        assertEquals("unknown cannot be used as a condition",
                assertLocatedRuntimeError(1003, "stdlib/deposits.bas", 80, 13,
                        () -> Deposits.apply(acct, List.of(Map.of("kind", "deposit", "amount", usd("10.00"))), EOM))
                        .getMessage());
        assertEquals("date/time comparison requires date/time values",
                assertLocatedRuntimeError(1003, "stdlib/deposits.bas", 80, 24,
                        () -> Deposits.apply(acct, List.of(Map.of("on", "2026-01-15", "kind", "deposit", "amount", usd("10.00"))), EOM))
                        .getMessage());
        assertEquals("cannot use '+' between money and a plain number; money needs a currency -- write {USD}\"0.00\" rather than 0",
                assertLocatedRuntimeError(1003, "stdlib/deposits.bas", 105, 28,
                        () -> Deposits.apply(acct, List.of(Map.of("on", MID, "kind", "deposit", "amount", GbNumber.integer(123))), EOM))
                        .getMessage());
        assertEquals("finance.accrue expects a money balance",
                assertLocatedRuntimeError(2000, "stdlib/finance.bas", 407, 13,
                        () -> Deposits.apply(acct, List.of(Map.of("on", MID, "kind", "deposit", "amount", "bad")), EOM))
                        .getMessage());
        assertEquals("money comparison requires money values",
                assertLocatedRuntimeError(1003, "stdlib/deposits.bas", 108, 28,
                        () -> Deposits.apply(acct, List.of(Map.of("on", MID, "kind", "withdrawal", "amount", "bad")), EOM))
                        .getMessage());
        assertEquals("date/time comparison requires date/time values",
                assertLocatedRuntimeError(1003, "stdlib/deposits.bas", 165, 20,
                        () -> Deposits.apply(acct, List.of(), null)).getMessage());

        assertEquals("field access expects a record",
                assertLocatedRuntimeError(1003, "stdlib/deposits.bas", 226, 9,
                        () -> Deposits.tieredRate(List.of("bad"), usd("100.00"), "whole")).getMessage());
        assertEquals("money comparison requires money values",
                assertLocatedRuntimeError(1003, "stdlib/deposits.bas", 228, 24,
                        () -> Deposits.tieredRate(List.of(Map.of("from", "bad", "rate", GbNumber.parse("0.01"))),
                                usd("100.00"), "whole")).getMessage());

        assertEquals("indexing expected array or record but got string; use mid for part of a string",
                assertLocatedRuntimeError(1003, "stdlib/deposits.bas", 240, 30,
                        () -> Deposits.tieredInterest("bad", usd("100.00"), OPENED, EOM, "actual/365")).getMessage());
        assertEquals("field access expects a record",
                assertLocatedRuntimeError(1003, "stdlib/deposits.bas", 240, 13,
                        () -> Deposits.tieredInterest(List.of("bad"), usd("100.00"), OPENED, EOM, "actual/365")).getMessage());
        assertEquals("money comparison requires money values",
                assertLocatedRuntimeError(1003, "stdlib/deposits.bas", 241, 24,
                        () -> Deposits.tieredInterest(List.of(Map.of("from", "bad", "rate", GbNumber.parse("0.01"))),
                                usd("100.00"), OPENED, EOM, "actual/365")).getMessage());

        // Certificate & account arithmetic / duration / date math with bad or missing fields
        Map<String, Object> badTermCert = new LinkedHashMap<>(mk("daily"));
        badTermCert.put("term_days", "bad");
        badTermCert.put("penalty_days", GbNumber.integer(30));
        Map<String, Object> certWithBadTerm = Deposits.certificate(badTermCert);
        assertEquals("arithmetic operator '*' expected number but got string",
                assertLocatedRuntimeError(1003, "stdlib/deposits.bas", 272, 46,
                        () -> Deposits.matures(certWithBadTerm)).getMessage());
        assertEquals("unknown record field: term_days",
                assertLocatedRuntimeError(1003, "stdlib/deposits.bas", 272, 35,
                        () -> Deposits.matures(Map.of("opened", OPENED))).getMessage());

        Map<String, Object> badPenaltyCert = new LinkedHashMap<>(mk("daily"));
        badPenaltyCert.put("term_days", GbNumber.integer(365));
        badPenaltyCert.put("penalty_days", "bad");
        Map<String, Object> certWithBadPenalty = Deposits.certificate(badPenaltyCert);
        assertEquals("arithmetic operator '*' expected number but got string",
                assertLocatedRuntimeError(1003, "stdlib/deposits.bas", 293, 71,
                        () -> Deposits.redeem(certWithBadPenalty, EOM)).getMessage());
        assertEquals("date/time comparison requires date/time values",
                assertLocatedRuntimeError(1003, "stdlib/deposits.bas", 283, 18,
                        () -> Deposits.redeem(certWithBadPenalty, null)).getMessage());
        assertEquals("date/time comparison requires date/time values",
                assertLocatedRuntimeError(1003, "stdlib/deposits.bas", 283, 18,
                        () -> Deposits.redeem(Map.of("opened", "bad", "balance", usd("100.00")), EOM)).getMessage());
        assertEquals("unknown record field: rate",
                assertLocatedRuntimeError(1003, "stdlib/deposits.bas", 286, 51,
                        () -> Deposits.redeem(Map.of("opened", OPENED, "balance", "bad"), EOM)).getMessage());
        assertEquals("finance.accrue expects a money balance",
                assertLocatedRuntimeError(2000, "stdlib/finance.bas", 407, 13,
                        () -> Deposits.redeem(Map.of(
                                "opened", OPENED,
                                "balance", "bad",
                                "rate", GbNumber.parse("0.04"),
                                "day_count", "actual/365"), EOM)).getMessage());

        Map<String, Object> badCrediting = new LinkedHashMap<>(acct);
        badCrediting.put("crediting", "bad");
        assertEquals("arithmetic operator '*' expected number but got string",
                assertLocatedRuntimeError(1003, "stdlib/deposits.bas", 173, 43,
                        () -> Deposits.apply(badCrediting, List.of(), EOM)).getMessage());
        Map<String, Object> badOpened = new LinkedHashMap<>(acct);
        badOpened.put("opened", "bad");
        assertEquals("date/time comparison requires date/time values",
                assertLocatedRuntimeError(1003, "stdlib/deposits.bas", 165, 20,
                        () -> Deposits.apply(badOpened, List.of(), EOM)).getMessage());
        Map<String, Object> badBalance = new LinkedHashMap<>(acct);
        badBalance.put("balance", "bad");
        assertEquals("arithmetic operator '*' expected number but got string",
                assertLocatedRuntimeError(1003, "stdlib/deposits.bas", 169, 33,
                        () -> Deposits.apply(badBalance, List.of(), EOM)).getMessage());

        // Native-checked null / missing-field guards
        assertEquals("field access expects a record",
                assertLocatedRuntimeError(1003, "stdlib/deposits.bas", 165, 20,
                        () -> Deposits.apply(null, List.of(), EOM)).getMessage());
        assertEquals("unknown record field: opened",
                assertLocatedRuntimeError(1003, "stdlib/deposits.bas", 165, 26,
                        () -> Deposits.apply(Map.of(), List.of(), EOM)).getMessage());
        assertEquals("unknown record field: balance",
                assertLocatedRuntimeError(1003, "stdlib/deposits.bas", 168, 23,
                        () -> Deposits.apply(Map.of("opened", OPENED), List.of(), EOM)).getMessage());
        assertEquals("unknown record field: crediting",
                assertLocatedRuntimeError(1003, "stdlib/deposits.bas", 173, 32,
                        () -> Deposits.apply(Map.of("opened", OPENED, "balance", usd("100.00")), List.of(), EOM))
                        .getMessage());
        assertEquals("field access expects a record",
                assertLocatedRuntimeError(1003, "stdlib/deposits.bas", 272, 28,
                        () -> Deposits.matures(null)).getMessage());
        assertEquals("unknown record field: opened",
                assertLocatedRuntimeError(1003, "stdlib/deposits.bas", 272, 20,
                        () -> Deposits.matures(Map.of())).getMessage());
        assertEquals("field access expects a record",
                assertLocatedRuntimeError(1003, "stdlib/deposits.bas", 283, 18,
                        () -> Deposits.redeem(null, EOM)).getMessage());
        assertEquals("unknown record field: opened",
                assertLocatedRuntimeError(1003, "stdlib/deposits.bas", 283, 24,
                        () -> Deposits.redeem(Map.of(), EOM)).getMessage());
        Map<String, Object> noPenaltyCert = new LinkedHashMap<>(mk("daily"));
        noPenaltyCert.put("term_days", GbNumber.integer(365));
        assertEquals("unknown record field: penalty_days",
                assertLocatedRuntimeError(1003, "stdlib/deposits.bas", 293, 57,
                        () -> Deposits.redeem(noPenaltyCert, EOM)).getMessage());
        assertEquals("money comparison requires money values",
                assertLocatedRuntimeError(1003, "stdlib/deposits.bas", 228, 24,
                        () -> Deposits.tieredRate(List.of(Map.of("from", usd("0.00"), "rate", GbNumber.parse("0.01"))),
                                null, "whole")).getMessage());
        assertEquals("arithmetic operator '*' expected number but got nothing",
                assertLocatedRuntimeError(1003, "stdlib/deposits.bas", 238, 25,
                        () -> Deposits.tieredInterest(List.of(Map.of("from", usd("0.00"), "rate", GbNumber.parse("0.01"))),
                                null, OPENED, EOM, "actual/365")).getMessage());

        // Non-string day_count formatting matches native finance.bas:389:9 for records, arrays, booleans, numbers
        Map<String, Object> badDcRecord = new LinkedHashMap<>(acct);
        badDcRecord.put("day_count", Map.of("name", "actual/365"));
        assertEquals("finance.year_fraction: unknown convention \"{\"name\":\"actual/365\"}\" -- use actual/360, actual/365, actual/actual or 30/360",
                assertLocatedRuntimeError(2000, "stdlib/finance.bas", 389, 9,
                        () -> Deposits.apply(badDcRecord, List.of(), EOM)).getMessage());

        Map<String, Object> badDcArray = new LinkedHashMap<>(acct);
        badDcArray.put("day_count", List.of(GbNumber.integer(1), "a"));
        assertEquals("finance.year_fraction: unknown convention \"[1,\"a\"]\" -- use actual/360, actual/365, actual/actual or 30/360",
                assertLocatedRuntimeError(2000, "stdlib/finance.bas", 389, 9,
                        () -> Deposits.apply(badDcArray, List.of(), EOM)).getMessage());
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
        List<String> acctFields = List.of("opened", "balance", "rate", "day_count", "balance_method", "crediting");
        List<String> certFields = List.of(
                "opened", "balance", "rate", "day_count", "balance_method", "crediting", "term_days", "penalty_days");

        for (Object bad : badValues) {
            assertOnlyGbRuntimeOrSuccess(() -> Deposits.account(bad));
            assertOnlyGbRuntimeOrSuccess(() -> Deposits.certificate(bad));
            assertOnlyGbRuntimeOrSuccess(() -> Deposits.tieredRate(bad, usd("100.00"), "whole"));
            assertOnlyGbRuntimeOrSuccess(() -> Deposits.tieredInterest(bad, usd("100.00"), OPENED, EOM, "actual/365"));
            assertOnlyGbRuntimeOrSuccess(() -> Deposits.apply(mk("daily"), bad, EOM));
            assertOnlyGbRuntimeOrSuccess(() -> Deposits.apply(mk("daily"), List.of(bad == null ? Map.of() : bad), EOM));
        }

        Map<String, Object> baseAcct = mk("daily");
        for (String field : acctFields) {
            for (Object bad : badValues) {
                Map<String, Object> mutated = new LinkedHashMap<>(baseAcct);
                if (bad == null) {
                    mutated.remove(field);
                } else {
                    mutated.put(field, bad);
                }
                assertOnlyGbRuntimeOrSuccess(() -> Deposits.account(mutated));
                assertOnlyGbRuntimeOrSuccess(() -> Deposits.apply(mutated, List.of(), EOM));
                assertOnlyGbRuntimeOrSuccess(() -> Deposits.apply(
                        mutated, List.of(Map.of("on", MID, "kind", "deposit", "amount", usd("10.00"))), EOM));
            }
        }
        assertOnlyGbRuntimeOrSuccess(() -> Deposits.apply(null, List.of(), EOM));
        assertOnlyGbRuntimeOrSuccess(() -> Deposits.apply(Map.of(), List.of(), EOM));
        assertOnlyGbRuntimeOrSuccess(() -> Deposits.tieredRate(List.of(Map.of("from", usd("0.00"), "rate", GbNumber.parse("0.01"))), null, "whole"));
        assertOnlyGbRuntimeOrSuccess(() -> Deposits.tieredInterest(List.of(Map.of("from", usd("0.00"), "rate", GbNumber.parse("0.01"))), null, OPENED, EOM, "actual/365"));

        Map<String, Object> baseCert = new LinkedHashMap<>(baseAcct);
        baseCert.put("term_days", GbNumber.integer(365));
        baseCert.put("penalty_days", GbNumber.integer(30));
        for (String field : certFields) {
            for (Object bad : badValues) {
                Map<String, Object> mutated = new LinkedHashMap<>(baseCert);
                if (bad == null) {
                    mutated.remove(field);
                } else {
                    mutated.put(field, bad);
                }
                assertOnlyGbRuntimeOrSuccess(() -> Deposits.certificate(mutated));
                assertOnlyGbRuntimeOrSuccess(() -> Deposits.matures(mutated));
                assertOnlyGbRuntimeOrSuccess(() -> Deposits.redeem(mutated, EOM));
            }
        }
        assertOnlyGbRuntimeOrSuccess(() -> Deposits.matures(null));
        assertOnlyGbRuntimeOrSuccess(() -> Deposits.matures(Map.of()));
        assertOnlyGbRuntimeOrSuccess(() -> Deposits.redeem(null, EOM));
        assertOnlyGbRuntimeOrSuccess(() -> Deposits.redeem(Map.of(), EOM));
    }
}
