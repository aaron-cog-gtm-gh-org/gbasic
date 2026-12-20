package org.gbasic.migration.stdlib;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.gbasic.migration.runtime.GbDateTime;
import org.gbasic.migration.runtime.GbDuration;
import org.gbasic.migration.runtime.GbNumber;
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

    private record Run(GbDateTime start, GbDateTime finish, Money balance) {}

    private static List<Run> runs(Map<String, Object> acct, List<?> events, GbDateTime start, GbDateTime finish) {
        List<Run> out = new ArrayList<>();
        Money balance = (Money) acct.get("balance");
        GbDateTime at = start;
        for (Object item : events) {
            Map<?, ?> e = (Map<?, ?>) item;
            GbDateTime on = (GbDateTime) e.get("on");
            if (on.compareTo(finish) > 0) {
                break;
            }
            if (on.compareTo(start) >= 0) {
                if (on.compareTo(at) > 0) {
                    out.add(new Run(at, on, balance));
                    at = on;
                }
                balance = after(balance, e);
            }
        }
        if (finish.compareTo(at) > 0) {
            out.add(new Run(at, finish, balance));
        }
        return out;
    }

    private static Money after(Money balance, Map<?, ?> e) {
        Object kind = e.get("kind");
        if ("deposit".equals(kind)) {
            return balance.add((Money) e.get("amount"));
        }
        if ("withdrawal".equals(kind)) {
            Money amount = (Money) e.get("amount");
            if (amount.compareTo(balance) > 0) {
                throw err(109, 17,
                        "deposits: a withdrawal of " + GbPrint.format(amount)
                                + " exceeds the balance of " + GbPrint.format(balance));
            }
            return balance.subtract(amount);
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
        String method = (String) acct.get("balance_method");
        Object rate = acct.get("rate");
        Object dayCount = acct.get("day_count");
        if ("daily".equals(method)) {
            Money total = zero;
            for (Run r : runList) {
                total = total.add(Finance.accrue(r.balance(), rate, r.start(), r.finish(), dayCount));
            }
            return total;
        }
        if ("minimum".equals(method)) {
            Money lowest = runList.get(0).balance();
            for (Run r : runList) {
                if (r.balance().compareTo(lowest) < 0) {
                    lowest = r.balance();
                }
            }
            return Finance.accrue(lowest, rate, start, finish, dayCount);
        }
        int days = Dates.daysBetween(start, finish);
        if (days <= 0) {
            return zero;
        }
        Money weighted = zero;
        for (Run r : runList) {
            int span = Dates.daysBetween(r.start(), r.finish());
            weighted = weighted.add(r.balance().multiply(GbNumber.integer(span)));
        }
        return Finance.accrue(weighted.divide(GbNumber.integer(days)), rate, start, finish, dayCount);
    }

    public static Map<String, Object> apply(Map<String, Object> acct, Object eventsObj, GbDateTime through) {
        if (!(eventsObj instanceof List<?> events)) {
            throw err(163, 13, "deposits.apply expects an array of events");
        }
        GbDateTime opened = (GbDateTime) acct.get("opened");
        if (through.compareTo(opened) < 0) {
            throw err(166, 13, "deposits.apply: the date is before the account opened");
        }
        Money balance = (Money) acct.get("balance");
        Money credited = balance.multiply(GbNumber.integer(0));
        GbDateTime at = opened;
        GbNumber crediting = asNumberOrNull(acct.get("crediting"));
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
                Map<?, ?> e = (Map<?, ?>) item;
                GbDateTime on = (GbDateTime) e.get("on");
                if (on.compareTo(at) > 0 && on.compareTo(finish) <= 0) {
                    balance = after(balance, e);
                }
            }
            at = finish;
            guard++;
        }
        Map<String, Object> working = workingAccount(acct, at, balance);
        Money pending = periodInterest(working, events, at, through);
        for (Object item : events) {
            Map<?, ?> e = (Map<?, ?>) item;
            GbDateTime on = (GbDateTime) e.get("on");
            if (on.compareTo(at) > 0 && on.compareTo(through) <= 0) {
                balance = after(balance, e);
            }
        }
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("balance", balance);
        out.put("credited", credited);
        out.put("accrued", pending);
        out.put("available", balance.add(pending));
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
        GbNumber rate = asNumberOrNull(((Map<?, ?>) tiers.get(0)).get("rate"));
        for (Object item : tiers) {
            Map<?, ?> t = (Map<?, ?>) item;
            Money from = (Money) t.get("from");
            if (balance.compareTo(from) >= 0) {
                rate = asNumberOrNull(t.get("rate"));
            }
        }
        return rate;
    }

    public static Money tieredInterest(
            List<?> tiers, Money balance, GbDateTime start, GbDateTime finish, Object convention) {
        Money total = balance.multiply(GbNumber.integer(0));
        for (int i = 0; i < tiers.size(); i++) {
            Map<?, ?> tier = (Map<?, ?>) tiers.get(i);
            Money floorAmt = (Money) tier.get("from");
            if (balance.compareTo(floorAmt) > 0) {
                Money ceilingAmt = balance;
                if (i + 1 < tiers.size()) {
                    Money nextFrom = (Money) ((Map<?, ?>) tiers.get(i + 1)).get("from");
                    if (nextFrom.compareTo(balance) < 0) {
                        ceilingAmt = nextFrom;
                    }
                }
                Money slice = ceilingAmt.subtract(floorAmt);
                total = total.add(Finance.accrue(slice, tier.get("rate"), start, finish, convention));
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
        GbDateTime opened = (GbDateTime) cert.get("opened");
        GbNumber termDays = asNumberOrNull(cert.get("term_days"));
        return opened.plus(ONE_DAY.scale(termDays, false));
    }

    public static Map<String, Object> redeem(Map<String, Object> cert, GbDateTime asOf) {
        GbDateTime opened = (GbDateTime) cert.get("opened");
        if (asOf.compareTo(opened) < 0) {
            throw err(284, 13, "deposits.redeem: the date is before the certificate opened");
        }
        Money balance = (Money) cert.get("balance");
        Object rate = cert.get("rate");
        Object dayCount = cert.get("day_count");
        Money earned = Finance.accrue(balance, rate, opened, asOf, dayCount);
        GbDateTime due = matures(cert);
        Money penalty = balance.multiply(GbNumber.integer(0));
        boolean early = asOf.compareTo(due) < 0;
        if (early) {
            GbNumber penaltyDays = asNumberOrNull(cert.get("penalty_days"));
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

    private static GbRuntimeException err(int line, int column, String message) {
        return new GbRuntimeException(2000, message, SOURCE, line, column);
    }
}
