package org.gbasic.migration.stdlib;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.gbasic.migration.runtime.GbDateTime;
import org.gbasic.migration.runtime.GbDuration;
import org.gbasic.migration.runtime.GbNumber;
import org.gbasic.migration.runtime.GbOps;
import org.gbasic.migration.runtime.GbOps.Arithmetic;
import org.gbasic.migration.runtime.GbOps.Comparison;
import org.gbasic.migration.runtime.GbOps.Site;
import org.gbasic.migration.runtime.GbPrint;
import org.gbasic.migration.runtime.GbRuntimeException;
import org.gbasic.migration.runtime.GbValues;
import org.gbasic.migration.runtime.Money;

import static org.gbasic.migration.runtime.GbOps.Arithmetic.*;
import static org.gbasic.migration.runtime.GbOps.Comparison.*;
import static org.gbasic.migration.runtime.GbPrint.Missing.UNKNOWN;

/**
 * Port of {@code stdlib/lending.bas} — loans, servicing, payoff, underwriting ratios, and accounting entries.
 */
public final class Lending {
    private static final String SOURCE = "stdlib/lending.bas";
    private static final GbNumber ZERO = GbNumber.integer(0);
    private static final GbNumber ONE = GbNumber.integer(1);
    private static final GbDuration ONE_DAY = new GbDuration(0, 0, 0, 1, 0, 0, 0);
    private static final GbDateTime PROBE_A = GbDateTime.parseCivil("2026-01-01");
    private static final GbDateTime PROBE_B = GbDateTime.parseCivil("2026-02-01");
    private static final List<String> REQUIRED_LOAN_FIELDS = List.of(
            "principal", "rate", "term", "opened", "basis", "waterfall", "day_count");
    private static final List<String> REQUIRED_ACCOUNT_ROLES = List.of(
            "receivable", "cash", "interest_income", "fee_income");

    private Lending() {}

    private static boolean knownBasis(Object b) {
        return test(EQ, b, "amortized", 29, 9, 18) || test(EQ, b, "daily_simple", 29, 9, 37);
    }

    private static boolean knownWaterfall(Object w) {
        return test(EQ, w, "fees_interest_principal", 33, 9, 18)
                || test(EQ, w, "interest_principal_fees", 33, 9, 51);
    }

    public static Map<String, Object> loan(Object specObj) {
        if (!"record".equals(GbOps.type(specObj))) {
            throw err(42, 13, "lending.loan expects a record");
        }
        for (String field : REQUIRED_LOAN_FIELDS) {
            if (index(specObj, field, 46, 31) == UNKNOWN) {
                throw err(47, 17, "lending.loan needs a " + field);
            }
        }
        Object principalObj = index(specObj, "principal", 50, 21);
        if (!(principalObj instanceof Money principal)) {
            throw err(51, 13, "lending.loan expects the principal as money");
        }
        GbNumber rate = GbOps.number(index(specObj, "rate", 53, 21));
        if (rate == null || rate.compare(GbNumber.integer(0)) == GbNumber.Order.LESS) {
            throw err(54, 13, "lending.loan expects an annual rate as a number, 0 or more");
        }
        GbNumber term = GbOps.number(index(specObj, "term", 56, 22));
        if (term == null
                || term.compare(GbNumber.integer(0)) != GbNumber.Order.GREATER
                || term.compare(GbOps.floor(term, site(57, 37))) != GbNumber.Order.EQUAL) {
            throw err(58, 13, "lending.loan expects a whole number of periods");
        }
        Object openedObj = index(specObj, "opened", 60, 21);
        if (!(openedObj instanceof GbDateTime opened)) {
            throw err(61, 13, "lending.loan expects an opening date");
        }
        Object basis = index(specObj, "basis", 63, 33);
        if (!knownBasis(basis)) {
            throw err(64, 13,
                    "lending.loan: basis must be \"amortized\" or \"daily_simple\""
                            + " -- they are different loans and neither is the default");
        }
        Object waterfall = index(specObj, "waterfall", 67, 37);
        if (!knownWaterfall(waterfall)) {
            throw err(68, 13,
                    "lending.loan: waterfall must be \"fees_interest_principal\""
                            + " or \"interest_principal_fees\"");
        }
        Object dayCount = index(specObj, "day_count", 75, 61);
        GbOps.libraryCall("lending", "loan", site(75, 9),
                () -> Finance.yearFraction(PROBE_A, PROBE_B, dayCount));
        Object periods = GbNumber.integer(12);
        Object suppliedPeriods = index(specObj, "periods_per_year", 76, 35);
        if (suppliedPeriods != UNKNOWN) {
            periods = asNumberOrRaw(suppliedPeriods);
        }
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("principal", principal);
        out.put("rate", rate);
        out.put("term", term);
        out.put("opened", opened);
        out.put("basis", basis);
        out.put("waterfall", waterfall);
        out.put("day_count", dayCount);
        out.put("periods_per_year", periods);
        return out;
    }

    public static GbNumber periodRate(Map<String, Object> l) {
        return periodRate((Object) l);
    }

    public static GbNumber periodRate(Object l) {
        return GbOps.libraryCall("lending", "period_rate", site(88, 9),
                () -> Finance.periodic(GbOps.field(l, "rate", site(88, 34), site(88, 9)),
                        dot(l, "periods_per_year", 88, 42)));
    }

    public static Money payment(Map<String, Object> l) {
        return payment((Object) l);
    }

    public static Money payment(Object l) {
        GbNumber r = periodRate(l);
        Money payment = GbOps.libraryCall("lending", "payment", site(95, 9),
                () -> Finance.pmt(r, dot(l, "term", 95, 45), dot(l, "principal", 95, 53)));
        return (Money) math(MULTIPLY, payment, GbNumber.integer(-1), 95, 65);
    }

    public static List<Finance.Installment> schedule(Map<String, Object> l) {
        return schedule((Object) l);
    }

    public static List<Finance.Installment> schedule(Object l) {
        GbNumber r = periodRate(l);
        return GbOps.libraryCall("lending", "schedule", site(99, 9),
                () -> Finance.schedule(r, dot(l, "term", 99, 50), dot(l, "principal", 99, 58)));
    }

    private static Site site(int line, int column) {
        return new Site(SOURCE, line, column);
    }

    private static Object dot(Object record, String key, int line, int column) {
        return GbOps.field(record, key, site(line, column));
    }

    private static Object index(Object container, Object key, int line, int column) {
        return GbOps.index(container, key, site(line, column));
    }

    private static Object math(Arithmetic op, Object left, Object right, int line, int column) {
        return GbOps.arithmetic(op, left, right, site(line, column));
    }

    private static boolean test(Comparison op, Object left, Object right, int line, int ifColumn, int opColumn) {
        return GbOps.condition(GbOps.compare(op, left, right, site(line, opColumn)), site(line, ifColumn));
    }

    private static Object zero(Object l) {
        return math(MULTIPLY, dot(l, "principal", 113, 17), ZERO, 113, 28);
    }

    private static Object accrue(Object l, Object balance, Object from, Object to) {
        if (test(LE, balance, zero(l), 124, 9, 20)) {
            return zero(l);
        }
        if (test(EQ, dot(l, "basis", 127, 13), "daily_simple", 127, 9, 20)) {
            Object rate = dot(l, "rate", 131, 45);
            Object convention = dot(l, "day_count", 131, 67);
            return GbOps.libraryCall("lending", "_accrue", site(131, 13),
                    () -> Finance.accrue(balance, rate, from, to, convention));
        }
        Object elapsed = math(SUBTRACT, periodsAt(l, to), periodsAt(l, from), 151, 40);
        if (test(LE, elapsed, ZERO, 152, 9, 20)) {
            return zero(l);
        }
        GbNumber rate = periodRate(l);
        return math(MULTIPLY, balance, math(MULTIPLY, rate, elapsed, 155, 42), 155, 24);
    }

    private static Object periodsAt(Object l, Object date) {
        Object opened = dot(l, "opened", 160, 36);
        Object days = GbNumber.integer(GbOps.libraryCall("lending", "_periods_at", site(160, 9),
                () -> Dates.daysBetween(opened, date)));
        if (test(LE, days, ZERO, 161, 9, 17)) {
            return ZERO;
        }
        Object periodDays = math(DIVIDE, GbNumber.integer(365), dot(l, "periods_per_year", 164, 37), 164, 34);
        return GbOps.floor(math(DIVIDE, days, periodDays, 164, 27), site(164, 9));
    }

    private static Object minValue(Object left, Object right) {
        return test(LT, left, right, 222, 9, 14) ? left : right;
    }

    private static Map<String, Object> applyPayment(Object l, Map<String, Object> st, Object amount) {
        Object left = amount;
        Object fees = dot(st, "fees_due", 173, 18);
        Object interest = dot(st, "accrued", 174, 22);
        Object principalPaid = zero(l);
        Object feesPaid = zero(l);
        Object interestPaid = zero(l);

        if (test(EQ, dot(l, "waterfall", 179, 13), "fees_interest_principal", 179, 9, 24)) {
            feesPaid = minValue(left, fees);
            left = math(SUBTRACT, left, feesPaid, 182, 25);
            interestPaid = minValue(left, interest);
            left = math(SUBTRACT, left, interestPaid, 185, 25);
        } else {
            interestPaid = minValue(left, interest);
            left = math(SUBTRACT, left, interestPaid, 189, 25);
            principalPaid = minValue(left, dot(st, "balance", 191, 39));
            left = math(SUBTRACT, left, principalPaid, 193, 25);
            feesPaid = minValue(left, fees);
            left = math(SUBTRACT, left, feesPaid, 196, 25);
        }

        if (test(EQ, dot(l, "waterfall", 199, 13), "fees_interest_principal", 199, 9, 24)) {
            principalPaid = minValue(left, dot(st, "balance", 200, 39));
            left = math(SUBTRACT, left, principalPaid, 202, 25);
        }
        if (test(GT, left, zero(l), 207, 9, 17)) {
            throw err(208, 13, "lending.apply: payment exceeds what is owed by " + GbPrint.format(left)
                    + " -- an overpayment is a refund, not a negative balance");
        }

        return GbValues.record(
                "balance", math(SUBTRACT, dot(st, "balance", 213, 29), principalPaid, 213, 38),
                "accrued", math(SUBTRACT, dot(st, "accrued", 214, 29), interestPaid, 214, 38),
                "fees_due", math(SUBTRACT, dot(st, "fees_due", 215, 30), feesPaid, 215, 40),
                "paid_principal", math(ADD, dot(st, "paid_principal", 216, 36), principalPaid, 216, 52),
                "paid_interest", math(ADD, dot(st, "paid_interest", 217, 35), interestPaid, 217, 50),
                "paid_fees", math(ADD, dot(st, "paid_fees", 218, 31), feesPaid, 218, 42));
    }

    public static Map<String, Object> apply(Map<String, Object> l, Object eventsObj, boolean wantHistory) {
        return apply((Object) l, eventsObj, wantHistory);
    }

    public static Map<String, Object> apply(Object l, Object eventsObj, Object wantHistory) {
        if (test(NE, GbOps.type(eventsObj), "array", 231, 9, 26)) {
            throw err(232, 13, "lending.apply expects an array of events");
        }
        List<?> events = (List<?>) eventsObj;
        Map<String, Object> st = GbValues.record("balance",
                GbOps.field(l, "principal", site(234, 26), site(234, 9)),
                "accrued", zero(l), "fees_due", zero(l), "paid_principal", zero(l),
                "paid_interest", zero(l), "paid_fees", zero(l));
        Object at = dot(l, "opened", 237, 15);
        List<Map<String, Object>> history = new ArrayList<>();
        dot(l, "rate", 239, 21);
        Object working = l;

        Object last = math(SUBTRACT, GbNumber.integer(events.size()), ONE, 241, 36);
        for (Object i = ZERO; test(LE, i, last, 241, 9, 9); i = math(ADD, i, ONE, 241, 9)) {
            Object e = index(events, i, 242, 23);
            Object on = index(e, "on", 243, 28);
            if (on == GbPrint.Missing.UNKNOWN
                    || test(NE, GbOps.type(index(e, "on", 243, 45)), "datetime", 243, 13, 54)) {
                throw err(244, 17, "lending.apply: event " + GbPrint.format(math(ADD, i, ONE, 244, 58))
                        + " needs a date");
            }
            if (test(LT, index(e, "on", 246, 17), at, 246, 13, 24)) {
                throw err(247, 17, "lending.apply: event " + GbPrint.format(math(ADD, i, ONE, 247, 59))
                        + " is dated before the previous one; events must be in order");
            }
            st.put("accrued", math(ADD, dot(st, "accrued", 251, 28),
                    accrue(working, dot(st, "balance", 251, 58), at, index(e, "on", 251, 73)), 251, 37));
            at = index(e, "on", 252, 19);
            Object kind = index(e, "kind", 253, 21);
            if (test(EQ, kind, "payment", 254, 13, 21)) {
                st = applyPayment(working, st, index(e, "amount", 255, 51));
            } else if (test(EQ, kind, "fee", 257, 17, 25)) {
                st.put("fees_due", math(ADD, dot(st, "fees_due", 258, 37), index(e, "amount", 258, 50), 258, 47));
            } else if (test(EQ, kind, "rate_change", 260, 21, 29)) {
                if (test(LT, index(e, "on", 261, 29), dot(l, "opened", 261, 39), 261, 25, 36)) {
                    throw err(262, 29, "lending.apply: a rate change cannot predate the loan");
                }
                working = GbValues.record(
                        "principal", dot(working, "principal", 264, 55),
                        "rate", asNumberOrRaw(index(e, "amount", 264, 74)),
                        "term", dot(working, "term", 265, 50), "opened", dot(working, "opened", 265, 72),
                        "basis", dot(working, "basis", 266, 51), "waterfall", dot(working, "waterfall", 266, 77),
                        "day_count", dot(working, "day_count", 267, 55),
                        "periods_per_year", dot(working, "periods_per_year", 268, 62));
            } else {
                throw err(270, 25, "lending.apply: unknown event kind " + GbPrint.format(kind)
                        + " -- use payment, fee or rate_change");
            }
            if (GbOps.condition(wantHistory, site(275, 13))) {
                history.add(GbValues.record("on", at, "kind", kind, "balance", dot(st, "balance", 276, 66),
                        "accrued", dot(st, "accrued", 277, 46), "fees_due", dot(st, "fees_due", 277, 68)));
            }
        }
        Map<String, Object> out = GbValues.record(
                "balance", dot(st, "balance", 280, 28), "accrued", dot(st, "accrued", 280, 49),
                "fees_due", dot(st, "fees_due", 280, 71), "paid_principal", dot(st, "paid_principal", 281, 35),
                "paid_interest", dot(st, "paid_interest", 281, 69), "paid_fees", dot(st, "paid_fees", 282, 30),
                "last_accrued_to", at, "rate", dot(working, "rate", 282, 76));
        if (GbOps.condition(wantHistory, site(283, 9))) {
            out.put("history", history);
        }
        return out;
    }

    public static Map<String, Object> payoff(Map<String, Object> l, Object eventsObj, GbDateTime asOf) {
        return payoff(l, eventsObj, (Object) asOf);
    }

    public static Map<String, Object> payoff(Map<String, Object> l, Object eventsObj, Object asOf) {
        return payoff((Object) l, eventsObj, asOf);
    }

    public static Map<String, Object> payoff(Object l, Object eventsObj, Object asOf) {
        Map<String, Object> st = apply(l, eventsObj, false);
        if (test(LT, asOf, dot(st, "last_accrued_to", 294, 22), 294, 9, 18)) {
            throw err(295, 13, "lending.payoff: the date is before the last event");
        }
        Object extra = accrue(l, dot(st, "balance", 297, 30), dot(st, "last_accrued_to", 297, 42), asOf);
        return GbValues.record(
                "principal", dot(st, "balance", 298, 31),
                "interest", math(ADD, dot(st, "accrued", 298, 53), extra, 298, 62),
                "fees", dot(st, "fees_due", 299, 26),
                "total", math(ADD, math(ADD, math(ADD, dot(st, "balance", 300, 27),
                        dot(st, "accrued", 300, 40), 300, 36), extra, 300, 49), dot(st, "fees_due", 300, 61), 300, 57),
                "per_diem", accrue(l, dot(st, "balance", 301, 41), asOf,
                        math(ADD, asOf, math(MULTIPLY, ONE, ONE_DAY, 305, 23), 305, 18)));
    }

    private static Object ratio(Object numerator, Object denominator) {
        if (!(numerator instanceof Money num) || !(denominator instanceof Money den)) {
            return GbPrint.Missing.UNKNOWN;
        }
        if (den.units() == 0L) {
            return GbPrint.Missing.UNKNOWN;
        }
        GbNumber n = GbNumber.parse(GbPrint.format(num));
        GbNumber d = GbNumber.parse(GbPrint.format(den));
        return math(DIVIDE, n, d, 322, 42);
    }

    public static Object ltv(Object loanAmount, Object value) {
        return ratio(loanAmount, value);
    }

    public static Object dti(Object monthlyDebt, Object monthlyIncome) {
        return ratio(monthlyDebt, monthlyIncome);
    }

    public static Object paymentToIncome(Object monthlyPayment, Object monthlyIncome) {
        return ratio(monthlyPayment, monthlyIncome);
    }

    public static Object dscr(Object netOperatingIncome, Object debtService) {
        return ratio(netOperatingIncome, debtService);
    }

    public static List<Accounting.Entry> entries(
            Map<String, Accounting.Account> chart, Map<String, Object> l, List<?> events, Map<String, ?> accounts) {
        return entries((Object) chart, l, events, accounts);
    }

    public static List<Accounting.Entry> entries(Object chart, Object l, Object events, Object accounts) {
        for (String role : REQUIRED_ACCOUNT_ROLES) {
            if (index(accounts, role, 357, 35) == UNKNOWN) {
                throw err(358, 17, "lending.entries needs an account for " + role);
            }
        }
        List<Accounting.Entry> out = new ArrayList<>();
        Object opened = GbOps.field(l, "opened", site(364, 48), site(364, 9));
        var advanceLines = List.of(
                debitLine(index(accounts, "receivable", 365, 37), dot(l, "principal", 365, 62)),
                creditLine(index(accounts, "cash", 366, 38), dot(l, "principal", 366, 57)));
        out.add(GbOps.libraryCall("lending", "entries", site(364, 9),
                () -> Accounting.entry(chart, opened, "Loan advance", advanceLines)));
        Object prevPrincipal = math(MULTIPLY, dot(l, "principal", 377, 39), ZERO, 377, 50);
        Object prevInterest = math(MULTIPLY, dot(l, "principal", 378, 38), ZERO, 378, 49);
        Object prevFees = math(MULTIPLY, dot(l, "principal", 379, 34), ZERO, 379, 45);

        int count = GbOps.count(events, site(380, 36));
        List<Object> slice = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            GbNumber position = GbNumber.integer(i);
            slice.add(index(events, position, 383, 37));
            Map<String, Object> now = apply(l, slice, false);
            Object e = index(events, position, 386, 19);
            if (test(EQ, index(e, "kind", 387, 17), "payment", 387, 13, 26)) {
                List<Map<String, Object>> lines = new ArrayList<>();
                lines.add(debitLine(index(accounts, "cash", 388, 46), index(e, "amount", 388, 64)));
                addCredit(lines, accounts, "receivable",
                        math(SUBTRACT, dot(now, "paid_principal", 389, 37), prevPrincipal, 389, 53), 392, 393);
                addCredit(lines, accounts, "interest_income",
                        math(SUBTRACT, dot(now, "paid_interest", 390, 36), prevInterest, 390, 51), 395, 396);
                addCredit(lines, accounts, "fee_income",
                        math(SUBTRACT, dot(now, "paid_fees", 391, 31), prevFees, 391, 42), 398, 399);
                Object on = index(e, "on", 401, 56);
                out.add(GbOps.libraryCall("lending", "entries", site(401, 17),
                        () -> Accounting.entry(chart, on, "Payment received", lines)));
            }
            prevPrincipal = dot(now, "paid_principal", 403, 45);
            prevInterest = dot(now, "paid_interest", 404, 44);
            prevFees = dot(now, "paid_fees", 405, 40);
        }
        return out;
    }

    private static void addCredit(List<Map<String, Object>> lines, Object accounts, String role,
            Object amount, int condition, int append) {
        if (test(NE, amount, math(MULTIPLY, amount, ZERO, condition, 55), condition, 17, 35)) {
            lines.add(creditLine(index(accounts, role, append, 60), amount));
        }
    }

    private static Map<String, Object> debitLine(Object account, Object amount) {
        return GbValues.record("account", account, "debit", amount);
    }

    private static Map<String, Object> creditLine(Object account, Object amount) {
        return GbValues.record("account", account, "credit", amount);
    }

    private static Object asNumberOrRaw(Object value) {
        GbNumber n = GbOps.number(value);
        return n != null ? n : value;
    }

    private static GbRuntimeException err(int line, int column, String message) {
        return new GbRuntimeException(2000, message, SOURCE, line, column);
    }
}
