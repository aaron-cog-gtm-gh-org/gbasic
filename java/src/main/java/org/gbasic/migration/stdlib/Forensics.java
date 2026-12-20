package org.gbasic.migration.stdlib;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.BiFunction;
import org.gbasic.migration.runtime.GbError;
import org.gbasic.migration.runtime.GbNumber;
import org.gbasic.migration.runtime.GbPrint;
import org.gbasic.migration.runtime.GbValues;

import static org.gbasic.migration.runtime.GbNumber.Operator.ADD;
import static org.gbasic.migration.runtime.GbNumber.Operator.MULTIPLY;
import static org.gbasic.migration.runtime.GbNumber.Operator.SUBTRACT;
import static org.gbasic.migration.runtime.GbPrint.Missing.UNKNOWN;

public final class Forensics {
    private static final GbNumber ZERO = GbNumber.integer(0);
    private static final GbNumber ONE = GbNumber.integer(1);
    private static final GbNumber TWO = GbNumber.integer(2);
    private static final String[] M_FIELDS = {"dsri", "gmi", "aqi", "sgi", "depi", "sgai", "tata", "lvgi"};
    private static final String[] M_WEIGHTS = {"0.920", "0.528", "0.404", "0.892", "0.115", "-0.172", "4.679", "-0.327"};
    private static final String[] Z_WEIGHTS = {"6.56", "3.26", "6.72", "1.05"};
    private static final String[] Z_CLASSIC_WEIGHTS = {"1.2", "1.4", "3.3", "0.6", "1.0"};
    private static final String DEFAULT_SOURCE = "stdlib/forensics.bas";
    private static final ThreadLocal<Diagnostics> DIAGNOSTICS = new ThreadLocal<>();

    private record Diagnostics(String source, Set<String> warned) {}

    private Forensics() {}

    public static void withSourcePath(String source, Runnable program) {
        Diagnostics previous = DIAGNOSTICS.get();
        DIAGNOSTICS.set(new Diagnostics(source, new HashSet<>()));
        try {
            program.run();
        } finally {
            if (previous == null) DIAGNOSTICS.remove();
            else DIAGNOSTICS.set(previous);
        }
    }

    private static String sourceLocation(int line, int column) {
        Diagnostics diagnostics = DIAGNOSTICS.get();
        return (diagnostics == null ? DEFAULT_SOURCE : diagnostics.source) + ":" + line + ":" + column;
    }

    private static Object field(Map<?, ?> map, Object key) {
        return map.containsKey(key) ? map.get(key) : UNKNOWN;
    }

    private static List<?> col(Map<?, ?> map, String key) {
        return map.containsKey(key) ? (List<?>) map.get(key) : List.of();
    }

    private static GbNumber num(Object value) {
        if (value instanceof GbNumber number) return number;
        return GbNumber.parse(value.toString());
    }

    private static Object arithmetic(GbNumber.Operator op, Object a, Object b, int line, int column) {
        if (a == UNKNOWN || b == UNKNOWN) return UNKNOWN;
        GbNumber left = num(a), right = num(b);
        return left.calculate(op, right, code -> {
            Diagnostics diagnostics = DIAGNOSTICS.get();
            String location = sourceLocation(line, column);
            if (diagnostics != null && !diagnostics.warned.add(location + " " + code)) return;
            String operation = switch (op) {
                case ADD -> "sum";
                case SUBTRACT -> "difference";
                case MULTIPLY -> "product";
            };
            String kind = left.kind() == GbNumber.Kind.INTEGER && right.kind() == GbNumber.Kind.INTEGER
                    ? "integers" : "numbers";
            GbPrint.print(System.err, "warning: this " + operation + " of two exact " + kind
                    + " does not fit a whole number the runtime can hold, so the answer is approximate from here on"
                    + " at " + location + " [" + code + "]");
        });
    }

    private static Object add(Object a, Object b) { return arithmetic(ADD, a, b, 195, 18); }
    private static Object sub(Object a, Object b) { return arithmetic(SUBTRACT, a, b, 36, 18); }
    private static Object mul(Object a, Object b) { return arithmetic(MULTIPLY, a, b, 448, 18); }

    private static Object ratio(Object a, Object b) {
        return a == UNKNOWN || b == UNKNOWN || num(b).compare(ZERO) == GbNumber.Order.EQUAL
                ? UNKNOWN : num(a).divide(num(b));
    }

    private static boolean gt(Object a, Object b) {
        return num(a).compare(num(b)) == GbNumber.Order.GREATER;
    }

    private static Object greater(Object a, Object b) {
        return a == UNKNOWN || b == UNKNOWN ? UNKNOWN : gt(a, b) ? ONE : ZERO;
    }

    private static Object lessOrEqual(Object a, Object b) {
        if (a == UNKNOWN || b == UNKNOWN) return UNKNOWN;
        var order = num(a).compare(num(b));
        return order == GbNumber.Order.LESS || order == GbNumber.Order.EQUAL ? ONE : ZERO;
    }

    private static Object score(Object... metrics) {
        Object total = ZERO;
        for (Object value : metrics) {
            if (value == UNKNOWN) return UNKNOWN;
            total = arithmetic(ADD, total, value, 109, 27);
        }
        return total;
    }

    private static Object zscore(String[] coefficients, Object... metrics) {
        Object total = ZERO;
        for (int i = 0; i < metrics.length; i++) {
            if (metrics[i] == UNKNOWN) return UNKNOWN;
            Object product = arithmetic(MULTIPLY, GbNumber.parse(coefficients[i]), metrics[i], 459, 39);
            total = arithmetic(ADD, total, product, 459, 27);
        }
        return total;
    }

    private static class Frame extends LinkedHashMap<String, List<Object>> {
        private static final long serialVersionUID = 1L;

        Frame(String... columns) {
            for (String column : columns) put(column, new ArrayList<>());
        }

        void append(Object... values) {
            int index = 0;
            for (var column : values()) column.add(values[index++]);
        }
    }

    private record Years(Map<String, Map<Object, Object>> indices, List<?> ends) {
        Years(Map<String, ?> facts, String... concepts) {
            this(new LinkedHashMap<>(), annualEnds(facts));
            for (String concept : concepts) indices.put(concept, fyIndex(facts, concept));
        }

        Object at(String concept, Object end) {
            return field(indices.get(concept), end);
        }
    }

    private static Map<Object, Object> fyIndex(Map<String, ?> facts, String concept) {
        Map<Object, Object> index = new LinkedHashMap<>();
        if (Fundamentals.series(facts, concept) instanceof Map<?, ?> series) {
            List<?> ends = col(series, "end"), periods = col(series, "fp"), values = col(series, "value");
            for (int i = 0; i < ends.size(); i++) {
                if ("FY".equals(periods.get(i))) index.put(ends.get(i), values.get(i));
            }
        }
        return index;
    }

    private static List<?> annualEnds(Map<String, ?> facts) {
        List<Object> result = new ArrayList<>();
        if (Fundamentals.series(facts, "total_assets") instanceof Map<?, ?> series) {
            List<?> ends = col(series, "end"), periods = col(series, "fp");
            for (int i = 0; i < ends.size(); i++) if ("FY".equals(periods.get(i))) result.add(ends.get(i));
        }
        return result;
    }

    private static void adjacent(Years years, Frame frame, BiFunction<Object, Object, Object[]> row) {
        for (int i = 1; i < years.ends.size(); i++) frame.append(row.apply(years.ends.get(i), years.ends.get(i - 1)));
    }

    public static Map<String, List<Object>> accruals(Map<String, ?> facts) {
        var years = new Years(facts, "net_income", "operating_cash_flow", "total_assets");
        var result = new Frame("end", "prior_end", "net_income", "operating_cash_flow", "avg_total_assets", "accrual_ratio");
        adjacent(years, result, (cur, prev) -> {
            Object ni = years.at("net_income", cur), cfo = years.at("operating_cash_flow", cur);
            Object avg = ratio(arithmetic(ADD, years.at("total_assets", cur), years.at("total_assets", prev), 46, 19), TWO);
            return new Object[]{cur, prev, ni, cfo, avg, ratio(sub(ni, cfo), avg)};
        });
        return result;
    }

    public static Object mscore(Map<String, ?> indices) {
        Object[] values = new Object[M_FIELDS.length];
        for (int i = 0; i < values.length; i++) values[i] = field(indices, M_FIELDS[i]);
        return add(GbNumber.parse("-4.84"), zscore(M_WEIGHTS, values));
    }

    private record BeneishYear(Object sales, Object recv, Object cogs, Object current, Object ppe, Object assets,
            Object depreciation, Object sga, Object liabilities, Object debt) {
        BeneishYear(Years y, Object end) {
            this(y.at("revenue", end), y.at("receivables", end), y.at("cost_of_revenue", end), y.at("current_assets", end),
                    y.at("ppe_net", end), y.at("total_assets", end), y.at("dep_amort", end), y.at("sga", end),
                    y.at("current_liabilities", end), y.at("long_term_debt", end));
        }

        Object margin() { return ratio(sub(sales, cogs), sales); }
        Object quality() { return sub(ONE, ratio(add(current, ppe), assets)); }
        Object depreciationRate() { return ratio(depreciation, add(depreciation, ppe)); }
        Object leverage() { return ratio(add(debt, liabilities), assets); }
    }

    public static Map<String, List<Object>> beneish(Map<String, ?> facts) {
        var years = new Years(facts, "revenue", "receivables", "cost_of_revenue", "current_assets", "ppe_net", "total_assets",
                "dep_amort", "sga", "current_liabilities", "long_term_debt", "net_income", "operating_cash_flow");
        var result = new Frame("end", "prior_end", "dsri", "gmi", "aqi", "sgi", "depi", "sgai", "lvgi", "tata", "mscore", "flag");
        adjacent(years, result, (cur, prev) -> {
            var t = new BeneishYear(years, cur);
            var p = new BeneishYear(years, prev);
            Object dsri = ratio(ratio(t.recv, t.sales), ratio(p.recv, p.sales));
            Object gmi = ratio(p.margin(), t.margin());
            Object aqi = ratio(t.quality(), p.quality());
            Object sgi = ratio(t.sales, p.sales);
            Object depi = ratio(p.depreciationRate(), t.depreciationRate());
            Object sgai = ratio(ratio(t.sga, t.sales), ratio(p.sga, p.sales));
            Object lvgi = ratio(t.leverage(), p.leverage());
            Object tata = ratio(sub(years.at("net_income", cur), years.at("operating_cash_flow", cur)), t.assets);
            Object m = mscore(GbValues.record("dsri", dsri, "gmi", gmi, "aqi", aqi, "sgi", sgi, "depi", depi,
                    "sgai", sgai, "lvgi", lvgi, "tata", tata));
            return new Object[]{cur, prev, dsri, gmi, aqi, sgi, depi, sgai, lvgi, tata, m,
                    m == UNKNOWN ? UNKNOWN : gt(m, GbNumber.parse("-1.78"))};
        });
        return result;
    }

    public static Map<String, List<Object>> piotroski(Map<String, ?> facts) {
        var y = new Years(facts, "net_income", "operating_cash_flow", "total_assets", "long_term_debt", "current_assets",
                "current_liabilities", "shares_outstanding", "gross_profit", "revenue");
        var result = new Frame("end", "prior_end", "f_roa", "f_cfo", "f_droa", "f_accrual", "f_dlever", "f_dliquid",
                "f_shares", "f_dmargin", "f_dturn", "f_score");
        adjacent(y, result, (c, p) -> {
            Object ni = y.at("net_income", c), pc = y.at("net_income", p), cfo = y.at("operating_cash_flow", c);
            Object ac = y.at("total_assets", c), ap = y.at("total_assets", p);
            Object rc = y.at("revenue", c), rp = y.at("revenue", p);
            Object roa = ratio(ni, ac);
            Object f1 = greater(roa, ZERO), f2 = greater(cfo, ZERO), f3 = greater(roa, ratio(pc, ap)), f4 = greater(cfo, ni);
            Object f5 = greater(ratio(y.at("long_term_debt", p), ap), ratio(y.at("long_term_debt", c), ac));
            Object f6 = greater(ratio(y.at("current_assets", c), y.at("current_liabilities", c)),
                    ratio(y.at("current_assets", p), y.at("current_liabilities", p)));
            Object f7 = lessOrEqual(y.at("shares_outstanding", c), y.at("shares_outstanding", p));
            Object f8 = greater(ratio(y.at("gross_profit", c), rc), ratio(y.at("gross_profit", p), rp));
            Object f9 = greater(ratio(rc, ac), ratio(rp, ap));
            return new Object[]{c, p, f1, f2, f3, f4, f5, f6, f7, f8, f9, score(f1, f2, f3, f4, f5, f6, f7, f8, f9)};
        });
        return result;
    }

    private static Object price(Object prices, Object end) {
        if (prices == UNKNOWN) return UNKNOWN;
        Map<?, ?> frame = (Map<?, ?>) prices;
        List<?> dates = col(frame, "date");
        for (int i = 0; i < dates.size(); i++) if (end.equals(dates.get(i))) return col(frame, "close").get(i);
        return UNKNOWN;
    }

    private static Object zone(Object z, String lower, String upper) {
        if (z == UNKNOWN) return UNKNOWN;
        if (gt(GbNumber.parse(lower), z)) return "distress";
        if (gt(z, GbNumber.parse(upper))) return "safe";
        return "grey";
    }

    public static Map<String, List<Object>> altman(Map<String, ?> facts) { return altman(facts, UNKNOWN, false); }
    public static Map<String, List<Object>> altmanClassic(Map<String, ?> facts, Object prices) { return altman(facts, prices, true); }

    private static Frame altman(Map<String, ?> facts, Object prices, boolean classic) {
        var y = new Years(facts, "total_assets", "current_assets", "current_liabilities", "retained_earnings",
                "operating_income", "total_liabilities", classic ? "shares_outstanding" : "book_equity", classic ? "revenue" : "total_assets");
        var result = classic
                ? new Frame("end", "x1_working_capital", "x2_retained_earnings", "x3_ebit", "x4_market_equity", "x5_sales", "zscore", "zone")
                : new Frame("end", "x1_working_capital", "x2_retained_earnings", "x3_ebit", "x4_book_equity", "zscore", "zone");
        for (Object end : y.ends) {
            Object assets = y.at("total_assets", end);
            Object x1 = ratio(sub(y.at("current_assets", end), y.at("current_liabilities", end)), assets);
            Object x2 = ratio(y.at("retained_earnings", end), assets);
            Object x3 = ratio(y.at("operating_income", end), assets);
            Object liabilities = y.at("total_liabilities", end);
            if (classic) {
                Object x4 = ratio(mul(price(prices, end), y.at("shares_outstanding", end)), liabilities);
                Object x5 = ratio(y.at("revenue", end), assets);
                Object z = zscore(Z_CLASSIC_WEIGHTS, x1, x2, x3, x4, x5);
                result.append(end, x1, x2, x3, x4, x5, z, zone(z, "1.81", "2.99"));
            } else {
                Object x4 = ratio(y.at("book_equity", end), liabilities);
                Object z = zscore(Z_WEIGHTS, x1, x2, x3, x4);
                result.append(end, x1, x2, x3, x4, z, zone(z, "1.1", "2.6"));
            }
        }
        return result;
    }

    public static Map<String, List<Object>> dilution(Map<String, ?> facts) {
        var y = new Years(facts, "shares_outstanding", "share_based_comp", "stock_repurchased");
        var result = new Frame("end", "prior_end", "shares", "prior_shares", "shares_change", "sbc", "buybacks", "net");
        adjacent(y, result, (c, p) -> {
            Object shares = y.at("shares_outstanding", c), prior = y.at("shares_outstanding", p);
            Object sbc = y.at("share_based_comp", c), buybacks = y.at("stock_repurchased", c);
            return new Object[]{c, p, shares, prior, sub(shares, prior), sbc, buybacks, sub(buybacks, sbc)};
        });
        return result;
    }

    private static long civilDays(String date) {
        String[] fields = date.split("-", -1);
        long year = Long.parseLong(fields[0]), month = Long.parseLong(fields[1]), day = Long.parseLong(fields[2]);
        if (month <= 2) year--;
        long era = Math.floorDiv(year, 400), yoe = year - era * 400, mm = month <= 2 ? month + 9 : month - 3;
        long doy = Math.floorDiv(153 * mm + 2, 5) + day - 1;
        return era * 146097 + yoe * 365 + yoe / 4 - yoe / 100 + doy - 719468;
    }

    private static Object row(List<?> column, int i) { return i < column.size() ? column.get(i) : UNKNOWN; }

    private static Object requiredRow(List<?> column, int i, int line, int sourceColumn) {
        if (i >= column.size()) {
            throw new GbError("runtime error at " + sourceLocation(line, sourceColumn) + ": array index out of range");
        }
        return column.get(i);
    }

    private static boolean itemHit(Object cell, String code) {
        if (!(cell instanceof String items)) return false;
        for (String token : items.split(",")) if (token.strip().startsWith(code)) return true;
        return false;
    }

    private record Submissions(List<?> forms, List<?> filed, List<?> accession, List<?> periods, List<?> items) {
        Submissions(Map<String, ?> frame) {
            this(col(frame, "form"), col(frame, "filed"), col(frame, "accession"), col(frame, "period"), col(frame, "items"));
        }

        boolean item(int i, String code) {
            return forms.get(i) instanceof String form && form.startsWith("8-K") && itemHit(row(items, i), code);
        }

        void append(Frame out, String kind, int i, String detail, int line) {
            out.append(kind, requiredRow(filed, i, line, 37),
                    requiredRow(accession, i, line + 1, 35), row(periods, i), detail);
        }
    }

    public static Map<String, List<Object>> events(Map<String, ?> subs) { return eventsWindow(subs, 90); }
    public static Map<String, List<Object>> eventsWindow(Map<String, ?> subs, int windowDays) {
        return submissionFlags(subs, windowDays);
    }

    private static Frame submissionFlags(Map<String, ?> frame, int windowDays) {
        var s = new Submissions(frame);
        var out = new Frame("kind", "date", "accession", "period", "detail");
        for (int i = 0; i < s.forms.size(); i++) {
            if (s.forms.get(i) instanceof String form && form.startsWith("NT ")) s.append(out, "nt_filing", i, "late filing: " + form, 738);
        }
        for (int i = 0; i < s.forms.size(); i++) {
            Object form = s.forms.get(i);
            if ("10-K/A".equals(form) || "10-Q/A".equals(form)) s.append(out, "amendment", i, "amended financials: " + form, 752);
        }
        for (int i = 0; i < s.forms.size(); i++) if (s.item(i, "4.01")) s.append(out, "auditor_change", i, "8-K 4.01 auditor change", 765);
        for (int i = 0; i < s.forms.size(); i++) {
            if (s.item(i, "4.02")) s.append(out, "non_reliance", i, "8-K 4.02 non-reliance on prior financials", 778);
        }
        record Candidate(int index, long day) {}
        List<Candidate> candidates = new ArrayList<>();
        for (int i = 0; i < s.forms.size(); i++) {
            if (s.item(i, "5.02") && requiredRow(s.filed, i, 791, 90) instanceof String filed) {
                candidates.add(new Candidate(i, civilDays(filed)));
            }
        }
        for (Candidate a : candidates) {
            int near = 1;
            for (Candidate b : candidates) if (a != b && Math.abs(a.day - b.day) <= windowDays) near++;
            if (near >= 2) s.append(out, "officer_exodus", a.index,
                    "5.02 officer change clustered (" + near + " within " + windowDays + "d)", 812);
        }
        return out;
    }

    public static Map<String, List<Object>> flags(Map<String, ?> facts, Map<String, ?> subs) {
        return flagsWindow(facts, subs, 90);
    }

    public static Map<String, List<Object>> flagsWindow(Map<String, ?> facts, Map<String, ?> subs, int windowDays) {
        Frame out = submissionFlags(subs, windowDays);
        var a = accruals(facts);
        List<Object> ratios = a.get("accrual_ratio");
        for (int i = 1; i < ratios.size(); i++) {
            Object prior = ratios.get(i - 1), current = ratios.get(i);
            if (prior != UNKNOWN && current != UNKNOWN && gt(current, prior) && gt(current, ZERO)) {
                Object date = a.get("end").get(i);
                out.append("rising_accruals", date, UNKNOWN, date, "accrual ratio "
                        + num(prior).round(3) + " -> " + num(current).round(3));
            }
        }
        var b = beneish(facts);
        for (int i = 0; i < b.get("flag").size(); i++) {
            if (Boolean.TRUE.equals(b.get("flag").get(i))) {
                Object date = b.get("end").get(i);
                out.append("mscore_flag", date, UNKNOWN, date, "M-Score " + num(b.get("mscore").get(i)).round(2) + " > -1.78");
            }
        }
        var y = new Years(facts, "net_income", "operating_cash_flow", "capex");
        for (Object end : y.ends) {
            Object net = y.at("net_income", end), fcf = sub(y.at("operating_cash_flow", end), y.at("capex", end));
            if (net != UNKNOWN && fcf != UNKNOWN && gt(net, ZERO) && gt(ZERO, fcf)) {
                out.append("positive_ni_negative_fcf", end, UNKNOWN, end, "positive net income, negative free cash flow");
            }
        }
        return out;
    }
}
