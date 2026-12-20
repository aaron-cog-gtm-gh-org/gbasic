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
import org.gbasic.migration.runtime.GbOps;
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

    private static boolean knownMethod(Object m) {
        return "daily".equals(m) || "average_daily".equals(m) || "minimum".equals(m);
    }

    public static Map<String, Object> account(Object specObj) {
        if (!(specObj instanceof Map<?, ?> spec)) {
            throw err(31, 13, "deposits.account expects a record");
        }
        for (String field : REQUIRED_ACCOUNT_FIELDS) {
            if (isMissing(spec, field)) {
                throw err(36, 17, "deposits.account needs a " + field);
            }
        }
        Object balanceObj = spec.get("balance");
        if (!(balanceObj instanceof Money balance)) {
            throw err(40, 13, "deposits.account expects the opening balance as money");
        }
        GbNumber rate = asNumberOrNull(spec.get("rate"));
        if (rate == null || rate.compare(GbNumber.integer(0)) == GbNumber.Order.LESS) {
            throw err(43, 13, "deposits.account expects an annual rate as a number, 0 or more");
        }
        Object openedObj = spec.get("opened");
        if (!(openedObj instanceof GbDateTime opened)) {
            throw err(46, 13, "deposits.account expects an opening date");
        }
        Object methodObj = spec.get("balance_method");
        if (!knownMethod(methodObj)) {
            throw err(49, 13,
                    "deposits.account: balance_method must be \"daily\", \"average_daily\" or \"minimum\""
                            + " -- they give different interest on the same activity and none is the default");
        }
        GbNumber crediting = asNumberOrNull(spec.get("crediting"));
        if (crediting == null
                || crediting.compare(GbNumber.integer(0)) != GbNumber.Order.GREATER
                || crediting.compare(floorOf(crediting)) != GbNumber.Order.EQUAL) {
            throw err(54, 13, "deposits.account expects crediting as a whole number of days");
        }
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("opened", opened);
        out.put("balance", balance);
        out.put("rate", rate);
        out.put("day_count", spec.get("day_count"));
        out.put("balance_method", methodObj);
        out.put("crediting", crediting);
        return out;
    }

    private record Run(GbDateTime start, GbDateTime finish, Object balance) {}

    private static List<Run> runs(Map<String, Object> acct, List<?> events, GbDateTime start, GbDateTime finish) {
        List<Run> out = new ArrayList<>();
        Object balance = acct.get("balance");
        GbDateTime at = start;
        for (Object item : events) {
            Object onObj = GbOps.indexField(item, "on", SOURCE, 80, 17);
            if (GbOps.compareDateTimeCondition(onObj, finish, SOURCE, 80, 13, 24) > 0) {
                break;
            }
            if (GbOps.compareDateTimeCondition(onObj, start, SOURCE, 88, 13, 24) >= 0) {
                GbDateTime on = (GbDateTime) onObj;
                if (GbOps.compareDateTimeCondition(on, at, SOURCE, 89, 17, 28) > 0) {
                    out.add(new Run(at, on, balance));
                    at = on;
                }
                balance = after(balance, (Map<?, ?>) item);
            }
        }
        if (finish.compareTo(at) > 0) {
            out.add(new Run(at, finish, balance));
        }
        return out;
    }

    private static Object after(Object balance, Map<?, ?> e) {
        Object kind = GbOps.indexField(e, "kind");
        if (GbOps.equalsCondition(kind, "deposit", SOURCE, 104, 9, 17)) {
            return GbOps.addMoney(balance, GbOps.indexField(e, "amount"), SOURCE, 105, 28);
        }
        if (GbOps.equalsCondition(kind, "withdrawal", SOURCE, 107, 9, 17)) {
            Object amount = GbOps.indexField(e, "amount");
            if (GbOps.compareMoneyCondition(amount, balance, SOURCE, 108, 13, 28) > 0) {
                throw err(109, 17,
                        "deposits: a withdrawal of " + GbPrint.format(amount)
                                + " exceeds the balance of " + GbPrint.format(balance));
            }
            return GbOps.subtractMoney(balance, amount, SOURCE, 112, 28);
        }
        throw err(114, 9,
                "deposits: unknown event kind " + GbPrint.format(kind) + " -- use deposit or withdrawal");
    }

    private static Money periodInterest(Map<String, Object> acct, List<?> events, GbDateTime start, GbDateTime finish) {
        Money acctBalance = (Money) acct.get("balance");
        Money zero = acctBalance.multiply(GbNumber.integer(0));
        List<Run> runList = runs(acct, events, start, finish);
        if (runList.isEmpty()) {
            return zero;
        }
        Object method = acct.get("balance_method");
        Object rate = acct.get("rate");
        Object dayCount = normalizeDayCount(acct.get("day_count"));
        if ("daily".equals(method)) {
            Money total = zero;
            for (Run r : runList) {
                total = total.add(accrueLocated(r.balance(), rate, r.start(), r.finish(), dayCount));
            }
            return total;
        }
        if ("minimum".equals(method)) {
            Object lowest = runList.get(0).balance();
            for (Run r : runList) {
                if (GbOps.compareMoneyCondition(r.balance(), lowest, SOURCE, 134, 17, 29) < 0) {
                    lowest = r.balance();
                }
            }
            return accrueLocated(lowest, rate, start, finish, dayCount);
        }
        int days = Dates.daysBetween(start, finish);
        if (days <= 0) {
            return zero;
        }
        Object weighted = zero;
        for (Run r : runList) {
            int span = Dates.daysBetween(r.start(), r.finish());
            if (!(r.balance() instanceof Money rb)) {
                throw runtimeErr(148, 36, "arithmetic operator '*' expected number but got " + GbOps.typeName(r.balance()));
            }
            weighted = GbOps.addMoney(weighted, rb.multiply(GbNumber.integer(span)), SOURCE, 148, 33);
        }
        Money weightedMoney = (Money) weighted;
        return accrueLocated(weightedMoney.divide(GbNumber.integer(days)), rate, start, finish, dayCount);
    }

    private static Money accrueLocated(
            Object balance, Object annualRate, GbDateTime start, GbDateTime finish, Object convention) {
        if (!(balance instanceof Money)) {
            throw new GbRuntimeException(2000, "finance.accrue expects a money balance", "stdlib/finance.bas", 407, 13);
        }
        return Finance.accrue(balance, annualRate, start, finish, convention);
    }

    public static Map<String, Object> apply(Map<String, Object> acct, Object eventsObj, GbDateTime through) {
        if (!(eventsObj instanceof List<?> events)) {
            throw err(163, 13, "deposits.apply expects an array of events");
        }
        if (acct == null) {
            throw runtimeErr(165, 20, "field access expects a record");
        }
        if (!acct.containsKey("opened")) {
            throw runtimeErr(165, 26, "unknown record field: opened");
        }
        Object openedObj = acct.get("opened");
        if (through == null || !(openedObj instanceof GbDateTime opened)) {
            throw runtimeErr(165, 20, "date/time comparison requires date/time values");
        }
        if (through.compareTo(opened) < 0) {
            throw err(166, 13, "deposits.apply: the date is before the account opened");
        }
        if (!acct.containsKey("balance")) {
            throw runtimeErr(168, 23, "unknown record field: balance");
        }
        Object balanceObj = acct.get("balance");
        if (!(balanceObj instanceof Money balance)) {
            throw runtimeErr(169, 33, "arithmetic operator '*' expected number but got " + typeName(balanceObj));
        }
        Money credited = balance.multiply(GbNumber.integer(0));
        GbDateTime at = opened;
        if (!acct.containsKey("crediting")) {
            throw runtimeErr(173, 32, "unknown record field: crediting");
        }
        GbNumber crediting = requireNumberForMul(173, 43, acct.get("crediting"));
        GbDuration step = ONE_DAY.scale(crediting, false);
        int guard = 0;
        while (at.compareTo(through) < 0 && guard < 100000) {
            GbDateTime finish = at.plus(step);
            if (finish.compareTo(through) > 0) {
                break;
            }
            Map<String, Object> working = workingAccount(acct, at, balance);
            Money earned = periodInterest(working, events, at, finish);
            balance = balance.add(earned);
            credited = credited.add(earned);
            for (Object item : events) {
                Object onObj = GbOps.indexField(item, "on", SOURCE, 185, 25);
                if (GbOps.compareDateTimeCondition(onObj, at, SOURCE, 185, 17, 32) > 0
                        && GbOps.compareDateTimeCondition(onObj, finish, SOURCE, 185, 17, 45) <= 0) {
                    balance = (Money) after(balance, (Map<?, ?>) item);
                }
            }
            at = finish;
            guard++;
        }
        Map<String, Object> working = workingAccount(acct, at, balance);
        Money pending = periodInterest(working, events, at, through);
        Object finalBalance = balance;
        for (Object item : events) {
            Object onObj = GbOps.indexField(item, "on", SOURCE, 199, 25);
            if (GbOps.compareDateTimeCondition(onObj, at, SOURCE, 199, 17, 32) > 0
                    && GbOps.compareDateTimeCondition(onObj, through, SOURCE, 199, 17, 45) <= 0) {
                finalBalance = after(finalBalance, (Map<?, ?>) item);
            }
        }
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("balance", finalBalance);
        out.put("credited", credited);
        out.put("accrued", pending);
        out.put("available", GbOps.addMoney(finalBalance, pending, SOURCE, 204, 34));
        out.put("last_credited", at);
        return out;
    }

    private static Map<String, Object> workingAccount(Map<String, Object> acct, GbDateTime at, Money balance) {
        Map<String, Object> working = new LinkedHashMap<>();
        working.put("opened", at);
        working.put("balance", balance);
        working.put("rate", acct.get("rate"));
        working.put("day_count", acct.get("day_count"));
        working.put("balance_method", acct.get("balance_method"));
        working.put("crediting", acct.get("crediting"));
        return working;
    }

    public static GbNumber tieredRate(Object tiersObj, Money balance, String mode) {
        if (!(tiersObj instanceof List<?> tiers) || tiers.isEmpty()) {
            throw err(220, 13, "deposits.tiered_rate expects a non-empty array of tiers");
        }
        if (!"whole".equals(mode)) {
            throw err(223, 13,
                    "deposits.tiered_rate: only the whole-balance mode returns a single rate;"
                            + " use deposits.tiered_interest for portions");
        }
        Map<?, ?> first = requireFieldRecord(226, 9, tiers.get(0));
        GbNumber rate = asNumberOrNull(first.get("rate"));
        if (balance == null) {
            throw runtimeErr(228, 24, "money comparison requires money values");
        }
        for (Object item : tiers) {
            Map<?, ?> t = requireFieldRecord(228, 24, item);
            Money from = requireMoneyForCompare(228, 24, t.get("from"));
            if (balance.compareTo(from) >= 0) {
                rate = asNumberOrNull(t.get("rate"));
            }
        }
        return rate;
    }

    public static Money tieredInterest(
            Object tiersObj, Money balance, GbDateTime start, GbDateTime finish, Object convention) {
        if (!(tiersObj instanceof List<?> tiers)) {
            throw indexingError(240, 30, tiersObj);
        }
        if (balance == null) {
            throw runtimeErr(238, 25, "arithmetic operator '*' expected number but got nothing");
        }
        Money total = balance.multiply(GbNumber.integer(0));
        for (int i = 0; i < tiers.size(); i++) {
            Map<?, ?> tier = requireFieldRecord(240, 13, tiers.get(i));
            Money floorAmt = requireMoneyForCompare(241, 24, tier.get("from"));
            if (balance.compareTo(floorAmt) > 0) {
                Money ceilingAmt = balance;
                if (i + 1 < tiers.size()) {
                    Map<?, ?> nextTier = requireFieldRecord(240, 13, tiers.get(i + 1));
                    Money nextFrom = requireMoneyForCompare(241, 24, nextTier.get("from"));
                    if (nextFrom.compareTo(balance) < 0) {
                        ceilingAmt = nextFrom;
                    }
                }
                Money slice = ceilingAmt.subtract(floorAmt);
                total = total.add(Finance.accrue(slice, tier.get("rate"), start, finish, normalizeDayCount(convention)));
            }
        }
        return total;
    }

    public static Map<String, Object> certificate(Object specObj) {
        Map<String, Object> base = account(specObj);
        Map<?, ?> spec = (Map<?, ?>) specObj;
        for (String field : List.of("term_days", "penalty_days")) {
            if (isMissing(spec, field)) {
                throw err(262, 17, "deposits.certificate needs a " + field);
            }
        }
        Map<String, Object> out = new LinkedHashMap<>(base);
        out.put("term_days", asNumberOrRaw(spec.get("term_days")));
        out.put("penalty_days", asNumberOrRaw(spec.get("penalty_days")));
        return out;
    }

    public static GbDateTime matures(Map<String, Object> cert) {
        if (cert == null) {
            throw runtimeErr(272, 28, "field access expects a record");
        }
        if (!cert.containsKey("opened")) {
            throw runtimeErr(272, 20, "unknown record field: opened");
        }
        Object openedObj = cert.get("opened");
        if (!cert.containsKey("term_days")) {
            throw runtimeErr(272, 35, "unknown record field: term_days");
        }
        GbNumber termDays = requireNumberForMul(272, 46, cert.get("term_days"));
        if (!(openedObj instanceof GbDateTime opened)) {
            throw runtimeErr(272, 24, "date/time arithmetic requires a date/time value");
        }
        return opened.plus(ONE_DAY.scale(termDays, false));
    }

    public static Map<String, Object> redeem(Map<String, Object> cert, GbDateTime asOf) {
        if (cert == null) {
            throw runtimeErr(283, 18, "field access expects a record");
        }
        if (!cert.containsKey("opened")) {
            throw runtimeErr(283, 24, "unknown record field: opened");
        }
        Object openedObj = cert.get("opened");
        if (asOf == null || !(openedObj instanceof GbDateTime opened)) {
            throw runtimeErr(283, 18, "date/time comparison requires date/time values");
        }
        if (asOf.compareTo(opened) < 0) {
            throw err(284, 13, "deposits.redeem: the date is before the certificate opened");
        }
        Object balanceObj = cert.get("balance");
        if (!(balanceObj instanceof Money balance)) {
            throw new GbRuntimeException(2000, "finance.accrue expects a money balance", "stdlib/finance.bas", 407, 13);
        }
        Object rate = cert.get("rate");
        Object dayCount = normalizeDayCount(cert.get("day_count"));
        Money earned = Finance.accrue(balance, rate, opened, asOf, dayCount);
        GbDateTime due = matures(cert);
        Money penalty = balance.multiply(GbNumber.integer(0));
        boolean early = asOf.compareTo(due) < 0;
        if (early) {
            if (!cert.containsKey("penalty_days")) {
                throw runtimeErr(293, 57, "unknown record field: penalty_days");
            }
            GbNumber penaltyDays = requireNumberForMul(293, 71, cert.get("penalty_days"));
            GbDateTime penaltyEnd = opened.plus(ONE_DAY.scale(penaltyDays, false));
            penalty = Finance.accrue(balance, rate, opened, penaltyEnd, dayCount);
        }
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("principal", balance);
        out.put("interest", earned);
        out.put("penalty", penalty);
        out.put("early", early);
        out.put("proceeds", balance.add(earned).subtract(penalty));
        out.put("principal_reduced", penalty.compareTo(earned) > 0);
        return out;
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

    private static GbNumber requireNumberForMul(int line, int column, Object value) {
        GbNumber n = asNumberOrNull(value);
        if (n != null) {
            return n;
        }
        throw runtimeErr(line, column, "arithmetic operator '*' expected number but got " + typeName(value));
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
        throw indexingError(line, column, value);
    }

    private static Map<?, ?> requireFieldRecord(int line, int column, Object value) {
        if (value instanceof Map<?, ?> map) {
            return map;
        }
        throw runtimeErr(line, column, "field access expects a record");
    }

    private static GbRuntimeException indexingError(int line, int column, Object value) {
        if (value instanceof String) {
            return runtimeErr(line, column,
                    "indexing expected array or record but got string; use mid for part of a string");
        }
        return runtimeErr(line, column, "indexing expected array or record but got " + typeName(value));
    }

    private static GbDateTime requireEventDate(int line, Object value) {
        if (value == null || value == GbPrint.Missing.NOTHING || value == GbPrint.Missing.UNKNOWN) {
            throw runtimeErr(line, 13, "unknown cannot be used as a condition");
        }
        if (value instanceof GbDateTime dt) {
            return dt;
        }
        throw runtimeErr(line, 24, "date/time comparison requires date/time values");
    }

    private static Money requireMoneyForCompare(int line, int column, Object value) {
        if (value instanceof Money m) {
            return m;
        }
        throw runtimeErr(line, column, "money comparison requires money values");
    }

    private static Money requireMoneyForAdd(int line, int column, Object value) {
        if (value instanceof Money m) {
            return m;
        }
        if (value instanceof GbNumber || value instanceof Number) {
            throw runtimeErr(line, column,
                    "cannot use '+' between money and a plain number; money needs a currency -- write {USD}\"0.00\" rather than 0");
        }
        throw new GbRuntimeException(2000, "finance.accrue expects a money balance", "stdlib/finance.bas", 407, 13);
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
