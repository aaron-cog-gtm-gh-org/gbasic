package org.gbasic.migration.stdlib;

import static org.gbasic.migration.runtime.GbOps.Arithmetic.ADD;
import static org.gbasic.migration.runtime.GbOps.Arithmetic.DIVIDE;
import static org.gbasic.migration.runtime.GbOps.Arithmetic.MULTIPLY;
import static org.gbasic.migration.runtime.GbOps.Arithmetic.SUBTRACT;
import static org.gbasic.migration.runtime.GbOps.Comparison.EQ;
import static org.gbasic.migration.runtime.GbOps.Comparison.GE;
import static org.gbasic.migration.runtime.GbOps.Comparison.GT;
import static org.gbasic.migration.runtime.GbOps.Comparison.LE;
import static org.gbasic.migration.runtime.GbOps.Comparison.LT;
import static org.gbasic.migration.runtime.GbPrint.Missing.NOTHING;
import static org.gbasic.migration.runtime.GbPrint.Missing.UNKNOWN;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.gbasic.migration.runtime.GbCodec;
import org.gbasic.migration.runtime.GbDateTime;
import org.gbasic.migration.runtime.GbDuration;
import org.gbasic.migration.runtime.GbNumber;
import org.gbasic.migration.runtime.GbOps;
import org.gbasic.migration.runtime.GbOps.Comparison;
import org.gbasic.migration.runtime.GbOps.Site;
import org.gbasic.migration.runtime.GbPrint;
import org.gbasic.migration.runtime.GbRuntimeException;
import org.gbasic.migration.runtime.Money;

/**
 * Port of {@code stdlib/deposits.bas} — deposit interest, crediting, tiered rates, and certificates.
 */
public final class Deposits {
    private static final String SOURCE = "stdlib/deposits.bas";
    private static final GbDuration ONE_DAY = new GbDuration(0, 0, 0, 1, 0, 0, 0);
    private static final List<String> REQUIRED_ACCOUNT_FIELDS = List.of(
            "opened", "balance", "rate", "day_count", "balance_method", "crediting");

    private Deposits() {}

    private static Site site(int line, int col) {
        return new Site(SOURCE, line, col);
    }

    private static boolean isUnknown(Object v) {
        return v == null || v == UNKNOWN;
    }

    private static boolean condCmp(Comparison op, Object l, Object r, int line, int condCol, int cmpCol) {
        return GbOps.condition(GbOps.compare(op, l, r, site(line, cmpCol)), site(line, condCol));
    }

    private static Object dot(Object obj, String key, int line, int accessCol, int fieldCol) {
        return GbOps.field(obj, key, site(line, fieldCol), site(line, accessCol));
    }

    private static Object idx(Object container, Object key, int line, int col) {
        return GbOps.index(container, key, site(line, col));
    }

    private static boolean knownMethod(Object m) {
        return condCmp(EQ, m, "daily", 23, 16, 18)
                || condCmp(EQ, m, "average_daily", 23, 16, 33)
                || condCmp(EQ, m, "minimum", 23, 16, 55);
    }

    public static Map<String, Object> account(Object specObj) {
        if (!(specObj instanceof Map<?, ?> spec)) {
            throw err(31, 13, "deposits.account expects a record");
        }
        for (String field : REQUIRED_ACCOUNT_FIELDS) {
            if (isUnknown(idx(spec, field, 35, 16))) {
                throw err(36, 17, "deposits.account needs a " + field);
            }
        }
        Object balanceObj = idx(spec, "balance", 39, 25);
        if (!(balanceObj instanceof Money balance)) {
            throw err(40, 13, "deposits.account expects the opening balance as money");
        }
        Object rateObj = idx(spec, "rate", 42, 20);
        GbNumber rate = GbOps.number(rateObj);
        if (rate == null || rate.compare(GbNumber.integer(0)) == GbNumber.Order.LESS) {
            throw err(43, 13, "deposits.account expects an annual rate as a number, 0 or more");
        }
        Object openedObj = idx(spec, "opened", 45, 22);
        if (!(openedObj instanceof GbDateTime opened)) {
            throw err(46, 13, "deposits.account expects an opening date");
        }
        Object methodObj = idx(spec, "balance_method", 48, 25);
        if (!knownMethod(methodObj)) {
            throw err(49, 13,
                    "deposits.account: balance_method must be \"daily\", \"average_daily\" or \"minimum\""
                            + " -- they give different interest on the same activity and none is the default");
        }
        Object creditingObj = idx(spec, "crediting", 52, 25);
        boolean badCrediting = condCmp(LE, creditingObj, GbNumber.integer(0), 53, 9, 30)
                || !condCmp(
                        EQ,
                        creditingObj,
                        GbOps.floor(creditingObj, site(53, 56)),
                        53,
                        9,
                        53);
        if (badCrediting) {
            throw err(54, 13, "deposits.account expects crediting as a whole number of days");
        }
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("opened", opened);
        out.put("balance", balance);
        out.put("rate", rate);
        out.put("day_count", idx(spec, "day_count", 60, 24));
        out.put("balance_method", methodObj);
        out.put("crediting", GbOps.number(creditingObj));
        return out;
    }

    private record Run(Object start, Object finish, Object balance) {}

    private static List<Run> runs(Object acctObj, List<?> events, Object start, Object finish) {
        List<Run> out = new ArrayList<>();
        Object balance = dot(acctObj, "balance", 76, 19, 24);
        Object at = start;
        for (Object item : events) {
            Object onObj = idx(item, "on", 80, 17);
            if (condCmp(GT, onObj, finish, 80, 13, 24)) {
                break;
            }
            if (condCmp(GE, onObj, start, 88, 13, 24)) {
                if (condCmp(GT, onObj, at, 89, 17, 28)) {
                    out.add(new Run(at, onObj, balance));
                    at = onObj;
                }
                balance = after(balance, item);
            }
        }
        if (condCmp(GT, finish, at, 96, 9, 19)) {
            out.add(new Run(at, finish, balance));
        }
        return out;
    }

    private static Object after(Object balance, Object eObj) {
        Object kind = idx(eObj, "kind", 103, 16);
        if (condCmp(EQ, kind, "deposit", 104, 9, 17)) {
            return GbOps.arithmetic(ADD, balance, idx(eObj, "amount", 105, 31), site(105, 28));
        }
        if (condCmp(EQ, kind, "withdrawal", 107, 9, 17)) {
            Object amount = idx(eObj, "amount", 108, 17);
            if (condCmp(GT, amount, balance, 108, 13, 28)) {
                throw err(109, 17,
                        "deposits: a withdrawal of " + GbPrint.format(amount)
                                + " exceeds the balance of " + GbPrint.format(balance));
            }
            return GbOps.arithmetic(SUBTRACT, balance, amount, site(112, 28));
        }
        throw err(114, 9,
                "deposits: unknown event kind " + GbPrint.format(kind) + " -- use deposit or withdrawal");
    }

    private static Object periodInterest(Object acctObj, List<?> events, Object start, Object finish) {
        List<Run> runList = runs(acctObj, events, start, finish);
        if (runList.isEmpty()) {
            Object bal = dot(acctObj, "balance", 121, 20, 25);
            return GbOps.arithmetic(MULTIPLY, bal, GbNumber.integer(0), site(121, 33));
        }
        Object method = dot(acctObj, "balance_method", 123, 12, 17);
        if (condCmp(EQ, method, "daily", 123, 9, 32)) {
            Object bal = dot(acctObj, "balance", 124, 21, 26);
            Object total = GbOps.arithmetic(MULTIPLY, bal, GbNumber.integer(0), site(124, 34));
            for (Run r : runList) {
                Object rate = dot(acctObj, "rate", 126, 59, 64);
                Object dayCount = dot(acctObj, "day_count", 127, 58, 63);
                Object earned = accrueLocated(r.balance(), rate, r.start(), r.finish(), dayCount);
                total = GbOps.arithmetic(ADD, total, earned, site(126, 31));
            }
            return total;
        }
        Object methodMin = dot(acctObj, "balance_method", 131, 12, 17);
        if (condCmp(EQ, methodMin, "minimum", 131, 9, 32)) {
            Object lowest = runList.get(0).balance();
            for (Run r : runList) {
                if (condCmp(LT, r.balance(), lowest, 134, 17, 29)) {
                    lowest = r.balance();
                }
            }
            Object rate = dot(acctObj, "rate", 138, 43, 48);
            Object dayCount = dot(acctObj, "day_count", 138, 69, 74);
            return accrueLocated(lowest, rate, start, finish, dayCount);
        }
        int days = daysBetweenLocated(start, finish);
        if (days <= 0) {
            Object bal = dot(acctObj, "balance", 143, 20, 25);
            return GbOps.arithmetic(MULTIPLY, bal, GbNumber.integer(0), site(143, 33));
        }
        Object bal = dot(acctObj, "balance", 145, 20, 25);
        Object weighted = GbOps.arithmetic(MULTIPLY, bal, GbNumber.integer(0), site(145, 33));
        for (Run r : runList) {
            int span = daysBetweenLocated(r.start(), r.finish());
            Object term = GbOps.arithmetic(MULTIPLY, r.balance(), GbNumber.integer(span), site(148, 44));
            weighted = GbOps.arithmetic(ADD, weighted, term, site(148, 33));
        }
        Object avg = GbOps.arithmetic(DIVIDE, weighted, GbNumber.integer(days), site(150, 40));
        Object rate = dot(acctObj, "rate", 150, 48, 53);
        Object dayCount = dot(acctObj, "day_count", 151, 31, 36);
        return accrueLocated(avg, rate, start, finish, dayCount);
    }

    private static int daysBetweenLocated(Object start, Object finish) {
        if (!(start instanceof GbDateTime s) || !(finish instanceof GbDateTime f)) {
            throw new GbRuntimeException(1003, "date/time comparison requires date/time values", "stdlib/dates.bas", 0, 0);
        }
        return Dates.daysBetween(s, f);
    }

    private static Money accrueLocated(
            Object balance, Object annualRate, Object start, Object finish, Object convention) {
        if (!(balance instanceof Money)) {
            throw new GbRuntimeException(2000, "finance.accrue expects a money balance", "stdlib/finance.bas", 407, 13);
        }
        if (GbOps.number(annualRate) == null) {
            throw new GbRuntimeException(
                    2000,
                    "finance.accrue expects the period rate as a number (0.05 is 5%)",
                    "stdlib/finance.bas",
                    35,
                    13);
        }
        if (isUnknown(convention)) {
            throw new GbRuntimeException(
                    1003, "unknown cannot be used as a condition", "stdlib/finance.bas", 377, 9);
        }
        if (convention instanceof Money) {
            throw new GbRuntimeException(
                    1003, "money comparison requires money values", "stdlib/finance.bas", 377, 23);
        }
        if (convention instanceof GbDateTime) {
            throw new GbRuntimeException(
                    1003, "date/time comparison requires date/time values", "stdlib/finance.bas", 377, 23);
        }
        if (!(start instanceof GbDateTime s) || !(finish instanceof GbDateTime f)) {
            throw new GbRuntimeException(
                    2000, "finance.year_fraction expects two dates", "stdlib/finance.bas", 375, 13);
        }
        if (f.compareTo(s) < 0) {
            throw new GbRuntimeException(
                    2000, "finance.accrue: the period ends before it starts", "stdlib/finance.bas", 411, 13);
        }
        try {
            return Finance.accrue(balance, annualRate, s, f, normalizeDayCount(convention));
        } catch (org.gbasic.migration.runtime.GbError ge) {
            String msg = ge.getMessage();
            if (msg != null && msg.startsWith("finance.year_fraction: unknown convention")) {
                throw new GbRuntimeException(2000, msg, "stdlib/finance.bas", 389, 9);
            }
            throw new GbRuntimeException(2000, msg, "stdlib/finance.bas", 407, 13);
        }
    }

    public static Map<String, Object> apply(Object acctObj, Object eventsObj, Object throughObj) {
        if (!(eventsObj instanceof List<?> events)) {
            throw err(163, 13, "deposits.apply expects an array of events");
        }
        Object openedObj = dot(acctObj, "opened", 165, 20, 26);
        if (condCmp(LT, throughObj, openedObj, 165, 9, 20)) {
            throw err(166, 13, "deposits.apply: the date is before the account opened");
        }
        Object balance = dot(acctObj, "balance", 168, 19, 23);
        Object credited = GbOps.arithmetic(
                MULTIPLY,
                dot(acctObj, "balance", 169, 20, 25),
                GbNumber.integer(0),
                site(169, 33));
        Object at = dot(acctObj, "opened", 170, 14, 19);
        int guard = 0;
        while (condCmp(LT, at, throughObj, 172, 9, 18) && guard < 100000) {
            Object creditingObj = dot(acctObj, "crediting", 173, 28, 32);
            Object step = scaleDaysForCrediting(creditingObj, 173, 43);
            Object finish;
            try {
                finish = GbOps.arithmetic(ADD, at, step, site(173, 25));
            } catch (java.time.DateTimeException overflow) {
                throw new GbRuntimeException(
                        2000, "finance.accrue: the period ends before it starts", "stdlib/finance.bas", 411, 13);
            }
            if (condCmp(GT, finish, throughObj, 174, 13, 23)) {
                break;
            }
            Map<String, Object> working = workingAccount(acctObj, at, balance, 177);
            Object earned = periodInterest(working, events, at, finish);
            balance = GbOps.arithmetic(ADD, balance, earned, site(182, 31));
            credited = GbOps.arithmetic(ADD, credited, earned, site(183, 33));
            for (Object item : events) {
                Object onObj = idx(item, "on", 186, 21);
                if (condCmp(GT, onObj, at, 186, 17, 28)
                        && condCmp(LE, onObj, finish, 186, 17, 45)) {
                    balance = after(balance, item);
                }
            }
            at = finish;
            guard++;
        }
        Map<String, Object> working = workingAccount(acctObj, at, balance, 194);
        Object pending = periodInterest(working, events, at, throughObj);
        for (Object item : events) {
            Object onObj = idx(item, "on", 200, 21);
            if (condCmp(GT, onObj, at, 200, 17, 28)
                    && condCmp(LE, onObj, throughObj, 200, 17, 45)) {
                balance = after(balance, item);
            }
        }
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("balance", balance);
        out.put("credited", credited);
        out.put("accrued", pending);
        out.put("available", GbOps.arithmetic(ADD, balance, pending, site(205, 37)));
        out.put("last_credited", at);
        return out;
    }

    private static Object scaleDaysForCrediting(Object creditingObj, int line, int col) {
        GbNumber n = GbOps.number(creditingObj);
        if (n != null && n.kind() == GbNumber.Kind.INTEGER) {
            long v = n.exactValue().longValue();
            if (v < Integer.MIN_VALUE || v > Integer.MAX_VALUE) {
                return GbOps.arithmetic(MULTIPLY, GbNumber.integer((int) v), ONE_DAY, site(line, col));
            }
        }
        return GbOps.arithmetic(MULTIPLY, creditingObj, ONE_DAY, site(line, col));
    }

    private static Map<String, Object> workingAccount(Object acctObj, Object at, Object balance, int baseLine) {
        Object rate = dot(acctObj, "rate", baseLine, 58, 65);
        Object dayCount = dot(acctObj, "day_count", baseLine + 1, 36, 40);
        Object method = dot(acctObj, "balance_method", baseLine + 2, 41, 45);
        Object crediting = dot(acctObj, "crediting", baseLine + 3, 36, 41);
        Map<String, Object> working = new LinkedHashMap<>();
        working.put("opened", at);
        working.put("balance", balance);
        working.put("rate", rate);
        working.put("day_count", dayCount);
        working.put("balance_method", method);
        working.put("crediting", crediting);
        return working;
    }

    public static GbNumber tieredRate(Object tiersObj, Money balance, String mode) {
        Object res = tieredRate((Object) tiersObj, (Object) balance, (Object) mode);
        return GbOps.number(res);
    }

    public static Object tieredRate(Object tiersObj, Object balanceObj, Object modeObj) {
        if (!(tiersObj instanceof List<?> tiers) || tiers.isEmpty()) {
            throw err(220, 13, "deposits.tiered_rate expects a non-empty array of tiers");
        }
        if (!condCmp(EQ, modeObj, "whole", 222, 9, 17)) {
            throw err(223, 13,
                    "deposits.tiered_rate: only the whole-balance mode returns a single rate;"
                            + " use deposits.tiered_interest for portions");
        }
        Object first = tiers.get(0);
        Object rate = dot(first, "rate", 226, 9, 24);
        for (Object item : tiers) {
            Object from = dot(item, "from", 228, 27, 28);
            if (condCmp(GE, balanceObj, from, 228, 13, 24)) {
                rate = dot(item, "rate", 229, 24, 26);
            }
        }
        return rate;
    }

    public static Money tieredInterest(
            Object tiersObj, Money balance, GbDateTime start, GbDateTime finish, Object convention) {
        Object res = tieredInterest(tiersObj, (Object) balance, (Object) start, (Object) finish, convention);
        return (Money) res;
    }

    public static Object tieredInterest(
            Object tiersObj, Object balanceObj, Object startObj, Object finishObj, Object convention) {
        Object total = GbOps.arithmetic(MULTIPLY, balanceObj, GbNumber.integer(0), site(238, 25));
        int n = GbOps.count(tiersObj, site(239, 35));
        for (int i = 0; i < n; i++) {
            Object tier = idx(tiersObj, GbNumber.integer(i), 240, 30);
            Object floorAmt = dot(tier, "from", 240, 13, 33);
            if (condCmp(GT, balanceObj, floorAmt, 241, 13, 24)) {
                Object ceilingAmt = balanceObj;
                if (i + 1 < n) {
                    Object nextTier = idx(tiersObj, GbNumber.integer(i + 1), 244, 30);
                    Object nextFrom = dot(nextTier, "from", 244, 21, 38);
                    if (condCmp(LT, nextFrom, balanceObj, 244, 21, 41)) {
                        ceilingAmt = nextFrom;
                    }
                }
                Object slice = GbOps.arithmetic(SUBTRACT, ceilingAmt, floorAmt, site(248, 36));
                Object rate = dot(tier, "rate", 249, 55, 63);
                Object accrued = accrueLocated(slice, rate, startObj, finishObj, convention);
                total = GbOps.arithmetic(ADD, total, accrued, site(249, 31));
            }
        }
        return total;
    }

    public static Map<String, Object> certificate(Object specObj) {
        Map<String, Object> base = account(specObj);
        Map<?, ?> spec = (Map<?, ?>) specObj;
        for (String field : List.of("term_days", "penalty_days")) {
            if (isUnknown(idx(spec, field, 261, 16))) {
                throw err(262, 17, "deposits.certificate needs a " + field);
            }
        }
        Map<String, Object> out = new LinkedHashMap<>(base);
        out.put("term_days", asNumberOrRaw(idx(spec, "term_days", 266, 25)));
        out.put("penalty_days", asNumberOrRaw(idx(spec, "penalty_days", 267, 28)));
        return out;
    }

    public static GbDateTime matures(Map<String, Object> cert) {
        Object res = matures((Object) cert);
        if (res instanceof GbDateTime dt) {
            return dt;
        }
        throw new GbRuntimeException(1003, "expected datetime", SOURCE, 272, 28);
    }

    public static Object matures(Object certObj) {
        Object openedObj = dot(certObj, "opened", 272, 28, 20);
        Object termDaysObj = dot(certObj, "term_days", 272, 31, 35);
        Object dur = GbOps.arithmetic(MULTIPLY, termDaysObj, ONE_DAY, site(272, 46));
        return GbOps.arithmetic(ADD, openedObj, dur, site(272, 28));
    }

    public static Map<String, Object> redeem(Object certObj, Object asOfObj) {
        Object openedObj = dot(certObj, "opened", 283, 18, 24);
        if (condCmp(LT, asOfObj, openedObj, 283, 9, 18)) {
            throw err(284, 13, "deposits.redeem: the date is before the certificate opened");
        }
        Object balanceObj = dot(certObj, "balance", 286, 33, 37);
        Object rateObj = dot(certObj, "rate", 286, 47, 51);
        Object openedForAccrue = dot(certObj, "opened", 286, 58, 62);
        Object dayCountObj = dot(certObj, "day_count", 287, 33, 37);
        Object earned = accrueLocated(balanceObj, rateObj, openedForAccrue, asOfObj, dayCountObj);
        Object due = matures(certObj);
        Object penalty = GbOps.arithmetic(
                MULTIPLY,
                dot(certObj, "balance", 289, 19, 24),
                GbNumber.integer(0),
                site(289, 32));
        Object earlyVal = GbOps.compare(LT, asOfObj, due, site(290, 23));
        boolean early = GbOps.condition(earlyVal, site(291, 9));
        if (early) {
            Object pDays = dot(certObj, "penalty_days", 293, 52, 57);
            Object pDur = GbOps.arithmetic(MULTIPLY, pDays, ONE_DAY, site(293, 71));
            Object pEnd = GbOps.arithmetic(ADD, openedForAccrue, pDur, site(293, 49));
            penalty = accrueLocated(balanceObj, rateObj, openedForAccrue, pEnd, dayCountObj);
        }
        Object proceeds = GbOps.arithmetic(
                SUBTRACT,
                GbOps.arithmetic(ADD, balanceObj, earned, site(298, 40)),
                penalty,
                site(298, 49));
        Object principalReduced = GbOps.compare(GT, penalty, earned, site(299, 44));
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("principal", balanceObj);
        out.put("interest", earned);
        out.put("penalty", penalty);
        out.put("early", early);
        out.put("proceeds", proceeds);
        out.put("principal_reduced", principalReduced);
        return out;
    }

    private static Object asNumberOrRaw(Object value) {
        GbNumber n = GbOps.number(value);
        return n != null ? n : value;
    }

    private static Object normalizeDayCount(Object dayCount) {
        if (dayCount == null) {
            return NOTHING;
        }
        if (dayCount instanceof Map<?, ?> || dayCount instanceof List<?>) {
            return GbCodec.encode(dayCount);
        }
        return dayCount;
    }

    private static GbRuntimeException err(int line, int column, String message) {
        return new GbRuntimeException(2000, message, SOURCE, line, column);
    }
}
