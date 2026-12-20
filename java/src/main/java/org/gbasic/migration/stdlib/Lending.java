package org.gbasic.migration.stdlib;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.gbasic.migration.runtime.GbCodec;
import org.gbasic.migration.runtime.GbDateTime;
import org.gbasic.migration.runtime.GbDuration;
import org.gbasic.migration.runtime.GbNumber;
import org.gbasic.migration.runtime.GbPrint;
import org.gbasic.migration.runtime.GbRuntimeException;
import org.gbasic.migration.runtime.Money;

/**
 * Port of {@code stdlib/lending.bas} — loans, servicing, payoff, underwriting ratios, and accounting entries.
 */
public final class Lending {
    private static final String SOURCE = "stdlib/lending.bas";
    private static final GbDuration ONE_DAY = new GbDuration(0, 0, 0, 1, 0, 0, 0);
    private static final GbDateTime PROBE_A = GbDateTime.parseCivil("2026-01-01");
    private static final GbDateTime PROBE_B = GbDateTime.parseCivil("2026-02-01");
    private static final List<String> REQUIRED_LOAN_FIELDS = List.of(
            "principal", "rate", "term", "opened", "basis", "waterfall", "day_count");
    private static final List<String> REQUIRED_ACCOUNT_ROLES = List.of(
            "receivable", "cash", "interest_income", "fee_income");

    private Lending() {}

    private static boolean knownBasis(Object b) {
        return "amortized".equals(b) || "daily_simple".equals(b);
    }

    private static boolean knownWaterfall(Object w) {
        return "fees_interest_principal".equals(w) || "interest_principal_fees".equals(w);
    }

    public static Map<String, Object> loan(Object specObj) {
        if (!(specObj instanceof Map<?, ?> spec)) {
            throw err(42, 13, "lending.loan expects a record");
        }
        for (String field : REQUIRED_LOAN_FIELDS) {
            if (isMissing(spec, field)) {
                throw err(47, 17, "lending.loan needs a " + field);
            }
        }
        Object principalObj = spec.get("principal");
        if (!(principalObj instanceof Money principal)) {
            throw err(51, 13, "lending.loan expects the principal as money");
        }
        GbNumber rate = asNumberOrNull(spec.get("rate"));
        if (rate == null || rate.compare(GbNumber.integer(0)) == GbNumber.Order.LESS) {
            throw err(54, 13, "lending.loan expects an annual rate as a number, 0 or more");
        }
        GbNumber term = asNumberOrNull(spec.get("term"));
        if (term == null
                || term.compare(GbNumber.integer(0)) != GbNumber.Order.GREATER
                || term.compare(floorOf(term)) != GbNumber.Order.EQUAL) {
            throw err(58, 13, "lending.loan expects a whole number of periods");
        }
        Object openedObj = spec.get("opened");
        if (!(openedObj instanceof GbDateTime opened)) {
            throw err(61, 13, "lending.loan expects an opening date");
        }
        Object basis = spec.get("basis");
        if (!knownBasis(basis)) {
            throw err(64, 13,
                    "lending.loan: basis must be \"amortized\" or \"daily_simple\""
                            + " -- they are different loans and neither is the default");
        }
        Object waterfall = spec.get("waterfall");
        if (!knownWaterfall(waterfall)) {
            throw err(68, 13,
                    "lending.loan: waterfall must be \"fees_interest_principal\""
                            + " or \"interest_principal_fees\"");
        }
        Object dayCount = spec.get("day_count");
        Finance.yearFraction(PROBE_A, PROBE_B, normalizeDayCount(dayCount));
        Object periods = GbNumber.integer(12);
        if (!isMissing(spec, "periods_per_year")) {
            periods = asNumberOrRaw(spec.get("periods_per_year"));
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
        if (l == null) {
            throw runtimeErr(88, 9, "field access expects a record");
        }
        if (!l.containsKey("rate")) {
            throw runtimeErr(88, 34, "unknown record field: rate");
        }
        if (!l.containsKey("periods_per_year")) {
            throw runtimeErr(88, 42, "unknown record field: periods_per_year");
        }
        return Finance.periodic(l.get("rate"), l.get("periods_per_year"));
    }

    public static Money payment(Map<String, Object> l) {
        GbNumber r = periodRate(l);
        if (!l.containsKey("term")) {
            throw runtimeErr(95, 45, "unknown record field: term");
        }
        if (!l.containsKey("principal")) {
            throw runtimeErr(95, 53, "unknown record field: principal");
        }
        return Finance.pmt(r, l.get("term"), l.get("principal"))
                .multiply(GbNumber.integer(-1));
    }

    public static List<Finance.Installment> schedule(Map<String, Object> l) {
        GbNumber r = periodRate(l);
        if (!l.containsKey("term")) {
            throw runtimeErr(99, 50, "unknown record field: term");
        }
        if (!l.containsKey("principal")) {
            throw runtimeErr(99, 58, "unknown record field: principal");
        }
        return Finance.schedule(r, l.get("term"), l.get("principal"));
    }

    private static Money zero(Map<String, Object> l) {
        if (l == null) {
            throw runtimeErr(234, 9, "field access expects a record");
        }
        if (!l.containsKey("principal")) {
            throw runtimeErr(234, 26, "unknown record field: principal");
        }
        Object principalObj = l.get("principal");
        if (!(principalObj instanceof Money principal)) {
            throw runtimeErr(113, 28, "arithmetic operator '*' expected number but got " + typeName(principalObj));
        }
        return principal.multiply(GbNumber.integer(0));
    }

    private static Money accrue(Map<String, Object> l, Money balance, GbDateTime fromD, GbDateTime toD) {
        Money z = zero(l);
        if (balance.compareTo(z) <= 0) {
            return z;
        }
        if ("daily_simple".equals(l.get("basis"))) {
            return Finance.accrue(balance, l.get("rate"), fromD, toD, normalizeDayCount(l.get("day_count")));
        }
        GbNumber elapsed = periodsAt(l, toD).calculate(GbNumber.Operator.SUBTRACT, periodsAt(l, fromD), code -> {});
        if (elapsed.compare(GbNumber.integer(0)) != GbNumber.Order.GREATER) {
            return z;
        }
        GbNumber factor = periodRate(l).calculate(GbNumber.Operator.MULTIPLY, elapsed, code -> {});
        return balance.multiply(factor);
    }

    private static GbNumber periodsAt(Map<String, Object> l, GbDateTime d) {
        int days = Dates.daysBetween(l.get("opened"), d);
        if (days <= 0) {
            return GbNumber.integer(0);
        }
        if (!l.containsKey("periods_per_year")) {
            throw runtimeErr(164, 37, "unknown record field: periods_per_year");
        }
        Object ppyObj = l.get("periods_per_year");
        GbNumber ppy = asNumberOrNull(ppyObj);
        if (ppy == null) {
            throw runtimeErr(164, 34, "arithmetic operator '/' expected number but got " + typeName(ppyObj));
        }
        if (ppy.compare(GbNumber.integer(0)) == GbNumber.Order.EQUAL) {
            throw new GbRuntimeException(1002, "division by zero", SOURCE, 164, 34);
        }
        GbNumber periodDays = GbNumber.integer(365).divide(ppy);
        return floorOf(GbNumber.integer(days).divide(periodDays));
    }

    private static Money minMoney(Money a, Money b) {
        return a.compareTo(b) < 0 ? a : b;
    }

    private static Map<String, Object> applyPayment(Map<String, Object> l, Map<String, Object> st, Object amount) {
        Money z = zero(l);
        Object fees = st.get("fees_due");
        Money interest = (Money) st.get("accrued");
        Money balance = (Money) st.get("balance");
        Money principalPaid = z;
        Money feesPaid = z;
        Money interestPaid = z;

        boolean feesFirst = "fees_interest_principal".equals(l.get("waterfall"));
        if (feesFirst && amount instanceof String && fees instanceof String) {
            // Both strings can be ordered at :222; subtracting them at :182 cannot.
            throw runtimeErr(182, 25, "arithmetic operator '-' expected number but got string");
        }
        Money take = minPaymentMoney(amount, feesFirst ? fees : interest);
        Money left = ((Money) amount).subtract(take);

        if (feesFirst) {
            feesPaid = take;
            take = minMoney(left, interest);
            interestPaid = take;
            left = left.subtract(take);
            take = minMoney(left, balance);
            principalPaid = take;
            left = left.subtract(take);
        } else {
            interestPaid = take;
            take = minMoney(left, balance);
            principalPaid = take;
            left = left.subtract(take);
            take = minPaymentMoney(left, fees);
            feesPaid = take;
            left = left.subtract(take);
        }

        if (left.compareTo(z) > 0) {
            throw err(208, 13,
                    "lending.apply: payment exceeds what is owed by " + GbPrint.format(left)
                            + " -- an overpayment is a refund, not a negative balance");
        }

        Map<String, Object> next = new LinkedHashMap<>();
        next.put("balance", balance.subtract(principalPaid));
        next.put("accrued", interest.subtract(interestPaid));
        next.put("fees_due", ((Money) fees).subtract(feesPaid));
        next.put("paid_principal", ((Money) st.get("paid_principal")).add(principalPaid));
        next.put("paid_interest", ((Money) st.get("paid_interest")).add(interestPaid));
        next.put("paid_fees", ((Money) st.get("paid_fees")).add(feesPaid));
        return next;
    }

    public static Map<String, Object> apply(Map<String, Object> l, Object eventsObj, boolean wantHistory) {
        if (!(eventsObj instanceof List<?> events)) {
            throw err(232, 13, "lending.apply expects an array of events");
        }
        Money z = zero(l);
        Map<String, Object> st = new LinkedHashMap<>();
        st.put("balance", (Money) l.get("principal"));
        st.put("accrued", z);
        st.put("fees_due", z);
        st.put("paid_principal", z);
        st.put("paid_interest", z);
        st.put("paid_fees", z);

        if (!l.containsKey("opened")) {
            throw runtimeErr(237, 15, "unknown record field: opened");
        }
        Object openedObj = l.get("opened");
        if (!(openedObj instanceof GbDateTime opened)) {
            if (!events.isEmpty()) {
                throw runtimeErr(246, 24, "date/time comparison requires date/time values");
            }
            Map<String, Object> out = new LinkedHashMap<>();
            out.put("balance", st.get("balance"));
            out.put("accrued", st.get("accrued"));
            out.put("fees_due", st.get("fees_due"));
            out.put("paid_principal", st.get("paid_principal"));
            out.put("paid_interest", st.get("paid_interest"));
            out.put("paid_fees", st.get("paid_fees"));
            out.put("last_accrued_to", openedObj);
            out.put("rate", l.get("rate"));
            if (wantHistory) {
                out.put("history", new ArrayList<>());
            }
            return out;
        }
        GbDateTime at = opened;
        List<Map<String, Object>> history = new ArrayList<>();
        Map<String, Object> working = new LinkedHashMap<>(l);

        for (int i = 0; i < events.size(); i++) {
            Map<?, ?> e = requireIndexedRecord(243, 28, events.get(i));
            Object onObj = e.get("on");
            if (!(onObj instanceof GbDateTime on)) {
                throw err(244, 17, "lending.apply: event " + (i + 1) + " needs a date");
            }
            if (on.compareTo(at) < 0) {
                throw err(247, 17,
                        "lending.apply: event " + (i + 1)
                                + " is dated before the previous one; events must be in order");
            }
            st.put("accrued", ((Money) st.get("accrued")).add(accrue(working, (Money) st.get("balance"), at, on)));
            at = on;
            Object kind = eventValue(e, "kind");
            if (kind == GbPrint.Missing.UNKNOWN) {
                throw runtimeErr(254, 13, "unknown cannot be used as a condition");
            }
            if ("payment".equals(kind)) {
                st = applyPayment(working, st, eventValue(e, "amount"));
            } else if ("fee".equals(kind)) {
                st.put("fees_due", addFee(st.get("fees_due"), eventValue(e, "amount")));
            } else if ("rate_change".equals(kind)) {
                if (on.compareTo(opened) < 0) {
                    throw err(262, 29, "lending.apply: a rate change cannot predate the loan");
                }
                Map<String, Object> nextWorking = new LinkedHashMap<>(working);
                nextWorking.put("rate", asNumberOrRaw(eventValue(e, "amount")));
                working = nextWorking;
            } else {
                throw err(270, 25,
                        "lending.apply: unknown event kind " + GbPrint.format(kind)
                                + " -- use payment, fee or rate_change");
            }
            if (wantHistory) {
                Map<String, Object> h = new LinkedHashMap<>();
                h.put("on", at);
                h.put("kind", kind);
                h.put("balance", st.get("balance"));
                h.put("accrued", st.get("accrued"));
                h.put("fees_due", st.get("fees_due"));
                history.add(h);
            }
        }

        Map<String, Object> out = new LinkedHashMap<>();
        out.put("balance", st.get("balance"));
        out.put("accrued", st.get("accrued"));
        out.put("fees_due", st.get("fees_due"));
        out.put("paid_principal", st.get("paid_principal"));
        out.put("paid_interest", st.get("paid_interest"));
        out.put("paid_fees", st.get("paid_fees"));
        out.put("last_accrued_to", at);
        out.put("rate", working.get("rate"));
        if (wantHistory) {
            out.put("history", history);
        }
        return out;
    }

    public static Map<String, Object> payoff(Map<String, Object> l, Object eventsObj, GbDateTime asOf) {
        Map<String, Object> st = apply(l, eventsObj, false);
        Object lastAccruedObj = st.get("last_accrued_to");
        if (asOf == null || !(lastAccruedObj instanceof GbDateTime lastAccruedTo)) {
            throw runtimeErr(294, 18, "date/time comparison requires date/time values");
        }
        if (asOf.compareTo(lastAccruedTo) < 0) {
            throw err(295, 13, "lending.payoff: the date is before the last event");
        }
        Money balance = (Money) st.get("balance");
        Money accrued = (Money) st.get("accrued");
        Object feesDue = st.get("fees_due");
        // stdlib/lending.bas:297,301 pass original `l` to `_accrue`
        Money extra = accrue(l, balance, lastAccruedTo, asOf);
        Money interest = accrued.add(extra);
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("principal", balance);
        out.put("interest", interest);
        out.put("fees", feesDue);
        out.put("total", feesDue instanceof Money fees
                ? balance.add(interest).add(fees)
                : addFee(balance.add(accrued).add(extra), feesDue));
        out.put("per_diem", accrue(l, balance, asOf, asOf.plus(ONE_DAY)));
        return out;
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
        return n.divide(d);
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
            Map<String, Accounting.Account> chartV,
            Map<String, Object> l,
            List<?> events,
            Map<String, ?> accounts) {
        if (accounts == null) {
            throw runtimeErr(357, 35, "indexing expected array or record but got nothing");
        }
        for (String role : REQUIRED_ACCOUNT_ROLES) {
            if (isMissing(accounts, role)) {
                throw err(358, 17, "lending.entries needs an account for " + role);
            }
        }
        if (events == null) {
            throw err(232, 13, "lending.apply expects an array of events");
        }
        List<Accounting.Entry> out = new ArrayList<>();
        Money z = zero(l);
        Money principal = (Money) l.get("principal");

        List<Map<String, Object>> origLines = new ArrayList<>();
        origLines.add(debitLine(accounts.get("receivable"), principal));
        origLines.add(creditLine(accounts.get("cash"), principal));
        if (!(l.get("opened") instanceof GbDateTime)) {
            throw new GbRuntimeException(2000, "accounting.entry expects a date", "stdlib/accounting.bas", 126, 13);
        }
        out.add(Accounting.entry(chartV, l.get("opened"), "Loan advance", origLines));

        Money prevPrincipal = z;
        Money prevInterest = z;
        Money prevFees = z;

        for (int i = 0; i < events.size(); i++) {
            List<Object> slice = new ArrayList<>(i + 1);
            for (int k = 0; k <= i; k++) {
                slice.add(events.get(k));
            }
            Map<String, Object> now = apply(l, slice, false);
            Money nowPrincipal = (Money) now.get("paid_principal");
            Money nowInterest = (Money) now.get("paid_interest");
            Money nowFees = (Money) now.get("paid_fees");

            Map<?, ?> e = requireIndexedRecord(243, 28, events.get(i));
            if ("payment".equals(e.get("kind"))) {
                List<Map<String, Object>> lines = new ArrayList<>();
                lines.add(debitLine(accounts.get("cash"), requireMoneyForCompare(222, 14, e.get("amount"))));
                Money principalPart = nowPrincipal.subtract(prevPrincipal);
                Money interestPart = nowInterest.subtract(prevInterest);
                Money feePart = nowFees.subtract(prevFees);
                if (principalPart.units() != 0L) {
                    lines.add(creditLine(accounts.get("receivable"), principalPart));
                }
                if (interestPart.units() != 0L) {
                    lines.add(creditLine(accounts.get("interest_income"), interestPart));
                }
                if (feePart.units() != 0L) {
                    lines.add(creditLine(accounts.get("fee_income"), feePart));
                }
                out.add(Accounting.entry(chartV, e.get("on"), "Payment received", lines));
            }
            prevPrincipal = nowPrincipal;
            prevInterest = nowInterest;
            prevFees = nowFees;
        }
        return out;
    }

    private static Map<String, Object> debitLine(Object account, Money amount) {
        Map<String, Object> line = new LinkedHashMap<>();
        line.put("account", account);
        line.put("debit", amount);
        return line;
    }

    private static Map<String, Object> creditLine(Object account, Money amount) {
        Map<String, Object> line = new LinkedHashMap<>();
        line.put("account", account);
        line.put("credit", amount);
        return line;
    }

    private static boolean isMissing(Map<?, ?> map, String key) {
        if (!map.containsKey(key)) {
            return true;
        }
        Object v = map.get(key);
        return v == null || v == GbPrint.Missing.UNKNOWN;
    }

    private static GbNumber asNumberOrNull(Object value) {
        if (value instanceof GbNumber n) {
            return n;
        }
        if (value instanceof Integer i) {
            return GbNumber.integer(i);
        }
        if (value instanceof Long l) {
            return GbNumber.integer(l);
        }
        if (value instanceof Double d) {
            return GbNumber.inexact(d);
        }
        return null;
    }

    private static Object asNumberOrRaw(Object value) {
        GbNumber n = asNumberOrNull(value);
        return n != null ? n : value;
    }

    private static GbNumber floorOf(GbNumber value) {
        if (value.kind() == GbNumber.Kind.INTEGER) {
            return value;
        }
        if (value.kind() == GbNumber.Kind.DECIMAL) {
            BigDecimal floored = value.exactValue().setScale(0, RoundingMode.FLOOR);
            try {
                return GbNumber.integer(floored.longValueExact());
            } catch (ArithmeticException overflow) {
                return GbNumber.inexact(Math.floor(value.doubleValue()));
            }
        }
        return GbNumber.inexact(Math.floor(value.doubleValue()));
    }

    private static Object normalizeDayCount(Object dayCount) {
        if (dayCount == null) {
            return GbPrint.Missing.NOTHING;
        }
        if (dayCount instanceof Map<?, ?> || dayCount instanceof List<?>) {
            return GbCodec.encode(dayCount);
        }
        return dayCount;
    }

    private static GbRuntimeException err(int line, int column, String message) {
        return new GbRuntimeException(2000, message, SOURCE, line, column);
    }

    private static GbRuntimeException runtimeErr(int line, int column, String message) {
        return new GbRuntimeException(1003, message, SOURCE, line, column);
    }

    private static Map<?, ?> requireIndexedRecord(int line, int column, Object value) {
        if (value instanceof Map<?, ?> map) {
            return map;
        }
        if (value instanceof String) {
            throw runtimeErr(line, column,
                    "indexing expected array or record but got string; use mid for part of a string");
        }
        throw runtimeErr(line, column, "indexing expected array or record but got " + typeName(value));
    }

    private static Money requireMoneyForCompare(int line, int column, Object value) {
        if (value instanceof Money m) {
            return m;
        }
        throw runtimeErr(line, column, "money comparison requires money values");
    }

    private static Money minPaymentMoney(Object left, Object right) {
        if (left == GbPrint.Missing.UNKNOWN || right == GbPrint.Missing.UNKNOWN) {
            throw runtimeErr(222, 9, "unknown cannot be used as a condition");
        }
        return minMoney(requireMoneyForCompare(222, 14, left), requireMoneyForCompare(222, 14, right));
    }

    private static Object eventValue(Map<?, ?> event, String field) {
        Object value = event.get(field);
        return value == null ? GbPrint.Missing.UNKNOWN : value;
    }

    private static Object addFee(Object due, Object amount) {
        if (due instanceof String || amount instanceof String) {
            return GbPrint.format(due) + GbPrint.format(amount);
        }
        if (due == GbPrint.Missing.UNKNOWN || amount == GbPrint.Missing.UNKNOWN) {
            return GbPrint.Missing.UNKNOWN;
        }
        Money moneyDue = (Money) due;
        if (amount instanceof Money money) {
            return moneyDue.add(money);
        }
        String type = typeName(amount);
        throw runtimeErr(258, 47, "cannot use '+' between money and "
                + ("number".equals(type) ? "a plain number; money needs a currency -- write {"
                        + moneyDue.currency().code() + "}\"0.00\" rather than 0" : type));
    }

    private static String typeName(Object value) {
        if (value == null || value == GbPrint.Missing.NOTHING) {
            return "nothing";
        }
        if (value == GbPrint.Missing.UNKNOWN) {
            return "unknown";
        }
        if (value instanceof GbNumber || value instanceof Number) {
            return "number";
        }
        if (value instanceof Boolean) {
            return "boolean";
        }
        if (value instanceof Money) {
            return "money";
        }
        if (value instanceof GbDateTime) {
            return "date";
        }
        if (value instanceof String) {
            return "string";
        }
        return value.getClass().getSimpleName().toLowerCase();
    }
}
