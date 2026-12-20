package org.gbasic.migration.stdlib;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.gbasic.migration.runtime.GbError;
import org.gbasic.migration.runtime.GbNumber;
import org.gbasic.migration.runtime.GbWarnings;
import org.gbasic.migration.runtime.GbPrint;

import static org.gbasic.migration.runtime.GbNumber.Operator.ADD;
import static org.gbasic.migration.runtime.GbNumber.Operator.MULTIPLY;
import static org.gbasic.migration.runtime.GbNumber.Operator.SUBTRACT;
import static org.gbasic.migration.runtime.GbPrint.Missing.NOTHING;
import static org.gbasic.migration.runtime.GbPrint.Missing.UNKNOWN;

public final class Scoring {
    private static final GbNumber ZERO = GbNumber.integer(0);
    private static final String SOURCE = "stdlib/scoring.bas";

    private Scoring() {}

    public static List<String> orientations() {
        return List.of("good_bad", "bad_good");
    }

    public static List<Map<String, Object>> binNumeric(List<?> values, List<?> outcomes, List<?> cuts) {
        lengths("bin_numeric", "values", values, outcomes, 86);
        outcomes(outcomes);
        if (cuts == null || cuts.isEmpty()) throw error(91, "scoring.bin_numeric expects a non-empty array of cut points");
        for (int i = 1; i < cuts.size(); i++) {
            if (cuts.get(i) == UNKNOWN || cuts.get(i - 1) == UNKNOWN)
                throw new GbError("unknown cannot be used as a condition", 1003, SOURCE, 94, 13);
            if (le(cuts.get(i), cuts.get(i - 1), 94)) {
                throw error(95, "scoring.bin_numeric: cut points must ascend, but "
                        + text(cuts.get(i)) + " follows " + text(cuts.get(i - 1)));
            }
        }
        List<Object> labels = new ArrayList<>();
        for (int i = 0; i < cuts.size(); i++) {
            labels.add((i == 0 ? "< " : text(cuts.get(i - 1)) + " to < ") + text(cuts.get(i)));
        }
        labels.add(">= " + text(cuts.get(cuts.size() - 1)));
        labels.add("(missing)");
        int[] assigned = new int[values.size()];
        for (int i = 0; i < values.size(); i++) {
            Object item = values.get(i);
            int bin = 0;
            if (item == UNKNOWN || item == NOTHING) bin = cuts.size() + 1;
            else while (bin < cuts.size() && !lt(item, cuts.get(bin), 121)) bin++;
            assigned[i] = bin;
        }
        return tally(labels, assigned, outcomes);
    }

    public static List<Map<String, Object>> binCategorical(List<?> values, List<?> outcomes, List<?> groups) {
        lengths("bin_categorical", "values", values, outcomes, 134);
        outcomes(outcomes);
        if (groups == null || groups.isEmpty()) throw error(139, "scoring.bin_categorical expects a non-empty array of groups");
        List<Object> labels = new ArrayList<>();
        for (Object group : groups) {
            Object label = get(group, "label");
            if (label == UNKNOWN || get(group, "values") == UNKNOWN)
                throw error(144, "scoring.bin_categorical: each group needs a label and values");
            if (contains(labels, label)) throw error(147, "scoring.bin_categorical: duplicate group label " + text(label));
            labels.add(label);
        }
        int[] assigned = new int[values.size()];
        for (int i = 0; i < values.size(); i++) {
            Object item = values.get(i);
            int bin = 0;
            while (bin < groups.size() && !contains(get(groups.get(bin), "values"), item)) bin++;
            if (bin == groups.size()) {
                throw error(162, "scoring.bin_categorical: value " + text(item) + " (row " + (i + 1)
                        + ") is in no group -- an unlisted category swept into an \"other\" bin is a category nobody decided about");
            }
            assigned[i] = bin;
        }
        return tally(labels, assigned, outcomes);
    }

    private static List<Map<String, Object>> tally(List<?> labels, int[] assigned, List<?> outcomes) {
        long[] goods = new long[labels.size()];
        long[] bads = new long[labels.size()];
        for (int i = 0; i < assigned.length; i++) {
            if (bad(outcomes.get(i))) bads[assigned[i]]++;
            else goods[assigned[i]]++;
        }
        List<Map<String, Object>> result = new ArrayList<>();
        for (int j = 0; j < labels.size(); j++) {
            long n = goods[j] + bads[j];
            if (n > 0) result.add(rec("label", labels.get(j), "goods", GbNumber.integer(goods[j]),
                    "bads", GbNumber.integer(bads[j]), "n", GbNumber.integer(n)));
        }
        return result;
    }

    public static Map<String, Object> woeTable(List<?> bins, Map<String, ?> spec) {
        if (bins == null || bins.isEmpty()) throw error(209, "scoring.woe_table expects a non-empty array of bins");
        if (spec == null) throw error(212, "scoring.woe_table expects a spec record");
        Object orientation = get(spec, "orientation");
        if (orientation == UNKNOWN) throw error(216, "scoring.woe_table needs an orientation: \"good_bad\" gives"
                + " higher WOE to better risk, \"bad_good\" is its negative, and neither is the default");
        if (!orientations().contains(orientation)) throw error(38, "scorecard: orientation must be \"good_bad\" or \"bad_good\""
                + " -- they differ by SIGN, so the wrong one ranks backwards while looking normal (got " + text(orientation) + ")");
        Object rawSmoothing = get(spec, "smoothing");
        GbNumber smoothing = rawSmoothing == UNKNOWN ? ZERO : number(rawSmoothing);
        if (smoothing == null || lt(smoothing, ZERO, 225))
            throw error(226, "scoring.woe_table: smoothing must be a number, 0 or more");
        Object totalGood = ZERO;
        Object totalBad = ZERO;
        for (Object b : bins) {
            if (!(b instanceof Map<?, ?>)) throw new GbError("field access expects a record", 1003, SOURCE, 232, 37);
            totalGood = sum(sum(totalGood, field(b, "goods", 232, 40), 232, 37), smoothing, 232, 47);
            totalBad = sum(sum(totalBad, field(b, "bads", 233, 38), 233, 35), smoothing, 233, 44);
        }
        if (le(totalGood, ZERO, 235, 23) || le(totalBad, ZERO, 235, 41))
            throw error(236, "scoring.woe_table: the population has " + totalGood + " goods and " + totalBad + " bads");
        List<Map<String, Object>> rows = new ArrayList<>();
        GbNumber iv = ZERO;
        for (Object b : bins) {
            Object goods = get(b, "goods"), bads = get(b, "bads");
            GbNumber g = add(goods, smoothing, 243), d = add(bads, smoothing, 244);
            if (le(g, ZERO, 245, 18) || le(d, ZERO, 245, 28)) {
                throw error(250, "scoring.woe_table: bin " + text(field(b, "label", 250, 60))
                        + " has no " + (le(g, ZERO, 247, 22) ? "goods" : "bads")
                        + ", so its weight of evidence is infinite. Re-bin, or declare a smoothing -- but note smoothing"
                        + " INVENTS evidence in proportion to how small the bin is");
            }
            double dg = divide(g, totalGood, 255).doubleValue();
            double db = divide(d, totalBad, 256).doubleValue();
            double log = log(divide(inexact(dg), inexact(db), 257, 31), 257, 13);
            GbNumber part = inexact((dg - db) * log);
            iv = add(iv, part, 264);
            Object label = field(b, "label", 265, 36), n = field(b, "n", 265, 78);
            rows.add(rec("label", label, "goods", goods, "bads", bads, "n", n,
                    "dist_good", inexact(dg), "dist_bad", inexact(db), "bad_rate", divide(bads, n, 267),
                    "woe", inexact("bad_good".equals(orientation) ? 0 - log : log), "iv_part", part));
        }
        return rec("orientation", orientation, "smoothing", smoothing, "rows", rows, "iv", iv, "goods", totalGood, "bads", totalBad);
    }

    public static Object woeOf(Map<String, ?> table, Object label) {
        if (get(table, "rows") instanceof List<?> rows) {
            for (Object row : rows) if (equal(get(row, "label"), label)) return get(row, "woe");
        }
        throw error(281, "scoring.woe_of: no bin labelled " + text(label)
                + " -- a value the table never saw has no evidence to offer");
    }

    public static Map<String, Object> auc(List<?> scores, List<?> outcomes) {
        lengths("auc", "scores", scores, outcomes, 299);
        Classes tally = outcomes(outcomes);
        int[] order = order(scores, 328);
        double[] ranks = new double[order.length];
        for (int i = 0; i < order.length; ) {
            int j = i;
            while (j + 1 < order.length && equal(scores.get(order[j + 1]), scores.get(order[i]))) j++;
            double average = (i + (double) j + 2) / 2;
            for (int k = i; k <= j; k++) ranks[order[k]] = average;
            i = j + 1;
        }
        double rankSumGood = 0;
        for (int i = 0; i < ranks.length; i++) if (!bad(outcomes.get(i))) rankSumGood += ranks[i];
        long ng = tally.goods, nb = tally.bads;
        double a = (rankSumGood - ng * (ng + 1) / 2.0) / (ng * nb);
        return rec("auc", inexact(a), "gini", inexact(2 * a - 1), "reversed", a < 0.5,
                "goods", GbNumber.integer(ng), "bads", GbNumber.integer(nb));
    }

    public static Map<String, Object> ks(List<?> scores, List<?> outcomes) {
        lengths("ks", "scores", scores, outcomes, 360);
        Classes tally = outcomes(outcomes);
        int[] order = order(scores, 370);
        long cg = 0, cb = 0;
        GbNumber best = ZERO;
        Object at = UNKNOWN;
        for (int index : order) {
            if (bad(outcomes.get(index))) cb++;
            else cg++;
            double gap = Math.abs((double) cb / tally.bads - (double) cg / tally.goods);
            if (gap > best.doubleValue()) {
                best = inexact(gap);
                at = scores.get(index);
            }
        }
        return rec("ks", best, "at", at);
    }

    public static Map<String, Object> scaling(Map<String, ?> spec) {
        if (spec == null) throw error(403, "scoring.scaling expects a record");
        for (String field : List.of("base_score", "base_odds", "pdo")) {
            if (get(spec, field) == UNKNOWN) throw error(407, "scoring.scaling needs a " + field
                    + " -- a default would silently redefine every cut-off");
        }
        Object baseScore = get(spec, "base_score"), baseOdds = get(spec, "base_odds"), pdo = get(spec, "pdo");
        if (le(baseOdds, ZERO, 411)) throw error(412, "scoring.scaling: base_odds must be above zero");
        if (equal(pdo, ZERO)) throw error(415, "scoring.scaling: pdo of zero gives every case the same score");
        GbNumber factor = divide(pdo, inexact(Math.log(2)), 417);
        GbNumber offset = arithmetic(baseScore, inexact(factor.doubleValue() * log(baseOdds, 418, 46)),
                SUBTRACT, 418);
        return rec("base_score", baseScore, "base_odds", baseOdds, "pdo", pdo, "factor", factor, "offset", offset);
    }

    public static Object pointsOf(Map<String, ?> scaling, Object logOdds) {
        Object offset = field(scaling, "offset", 426, 18);
        return sum(offset, arithmetic(field(scaling, "factor", 426, 30), logOdds, MULTIPLY, 426, 38), 426, 26);
    }

    public static GbNumber logOddsOf(Map<String, ?> scaling, Object points) {
        return divide(arithmetic(points, field(scaling, "offset", 430, 25), SUBTRACT, 430, 21),
                field(scaling, "factor", 430, 38), 430, 34);
    }

    public static Map<String, Object> psi(List<?> expected, List<?> actual) {
        if (expected.size() != actual.size()) throw error(440, "scoring.psi: " + expected.size() + " expected bands against "
                + actual.size() + " -- the bands must match");
        Object te = ZERO, ta = ZERO;
        for (int i = 0; i < expected.size(); i++) {
            te = sum(te, expected.get(i), 446, 21);
            ta = sum(ta, actual.get(i), 447, 21);
        }
        if (le(te, ZERO, 449, 15) || le(ta, ZERO, 449, 26)) throw error(450, "scoring.psi: a population is empty");
        GbNumber total = ZERO;
        List<GbNumber> parts = new ArrayList<>();
        for (int i = 0; i < expected.size(); i++) {
            double e = divide(expected.get(i), te, 455).doubleValue(), a = divide(actual.get(i), ta, 456).doubleValue();
            if (e <= 0 || a <= 0) throw error(458, "scoring.psi: band " + (i + 1) + " is empty in one"
                    + " population, so its contribution is infinite -- widen the bands rather than reporting an infinite index");
            GbNumber part = inexact((a - e) * log(divide(inexact(a), inexact(e), 462, 36), 462, 30));
            total = add(total, part, 463);
            parts.add(part);
        }
        return rec("psi", total, "parts", parts, "note", total.doubleValue() >= 0.25 ? "large shift"
                : total.doubleValue() >= 0.10 ? "some shift" : "stable", "thresholds", "rule of thumb: 0.10 look, 0.25 act");
    }

    private record Classes(long goods, long bads) {}

    private static Classes outcomes(List<?> outcomes) {
        if (outcomes == null || outcomes.isEmpty()) throw error(50, "scorecard: outcomes must be a non-empty array");
        long goods = 0, bads = 0;
        for (int i = 0; i < outcomes.size(); i++) {
            Object value = outcomes.get(i);
            if (bad(value)) bads++;
            else if (equal(value, ZERO) || Boolean.FALSE.equals(value)) goods++;
            else throw error(61, "scorecard: outcome " + (i + 1) + " is " + text(value)
                    + " -- outcomes are 1 for BAD and 0 for good");
        }
        if (goods == 0 || bads == 0) throw error(66, "scorecard: the outcome column has " + goods + " goods and " + bads
                + " bads -- one class is absent, so every rate is 0 or 1 and nothing can be learned");
        return new Classes(goods, bads);
    }

    private static boolean bad(Object value) {
        return Boolean.TRUE.equals(value) || equal(value, GbNumber.integer(1));
    }

    private static int[] order(List<?> scores, int line) {
        int[] order = new int[scores.size()];
        for (int i = 0; i < order.length; i++) {
            int j = i;
            while (j > 0 && lt(scores.get(i), scores.get(order[j - 1]), line)) {
                order[j] = order[j - 1];
                j--;
            }
            order[j] = i;
        }
        return order;
    }

    private static void lengths(String operation, String label, List<?> values, List<?> outcomes, int line) {
        if (values.size() != outcomes.size()) throw error(line, "scoring." + operation + ": " + values.size() + " "
                + label + " against " + outcomes.size() + " outcomes");
    }

    private static boolean contains(Object values, Object value) {
        if (values instanceof List<?> list) return list.stream().anyMatch(item -> equal(item, value));
        if (values instanceof String s) return s.contains(text(value));
        return false;
    }

    private static boolean equal(Object a, Object b) {
        GbNumber x = number(a), y = number(b);
        return x != null && y != null ? x.compare(y) == GbNumber.Order.EQUAL : java.util.Objects.equals(a, b);
    }

    private static boolean lt(Object a, Object b, int line) {
        return order(a, b, line, column(line)) == GbNumber.Order.LESS;
    }

    private static GbNumber.Order order(Object a, Object b, int line, int col) {
        try {
            return Decision.Numbers.order(a, b);
        } catch (IllegalArgumentException ex) {
            throw new GbError(ex.getMessage(), 1003, SOURCE, line, col);
        }
    }

    private static boolean le(Object a, Object b, int line) {
        return le(a, b, line, column(line));
    }

    private static boolean le(Object a, Object b, int line, int col) {
        var order = order(a, b, line, col);
        return order == GbNumber.Order.LESS || order == GbNumber.Order.EQUAL;
    }

    private static GbNumber number(Object value) {
        if (value instanceof GbNumber n) return n;
        if (value instanceof Byte || value instanceof Short || value instanceof Integer || value instanceof Long)
            return GbNumber.integer(((Number) value).longValue());
        if (value instanceof java.math.BigDecimal n) return GbNumber.parse(n.toPlainString());
        if (value instanceof Number n) return inexact(n.doubleValue());
        return null;
    }

    private static double log(Object value, int line, int col) {
        GbNumber n = number(value);
        if (n == null) throw new GbError("log expects a number", 1003, SOURCE, line, col);
        if (n.doubleValue() <= 0)
            throw new GbError("log of a non-positive number", 1003, SOURCE, line, col);
        return Math.log(n.doubleValue());
    }

    private static GbNumber inexact(double value) {
        return GbNumber.inexact(value);
    }

    private static GbNumber add(Object a, Object b, int line) {
        return arithmetic(a, b, ADD, line);
    }

    private static GbNumber arithmetic(Object a, Object b, GbNumber.Operator action, int line) {
        return arithmetic(a, b, action, line, column(line));
    }

    private static GbNumber arithmetic(Object a, Object b, GbNumber.Operator action, int line, int column) {
        String op = switch (action) { case ADD -> "+"; case SUBTRACT -> "-"; case MULTIPLY -> "*"; };
        GbNumber x = operand(a, b, op, line, column), y = operand(b, a, op, line, column);
        return x.calculate(action, y,
                code -> GbWarnings.exactnessOverflow(SOURCE, line, column, code, action, x, y));
    }

    private static Object sum(Object a, Object b, int line, int col) {
        if (a instanceof String || b instanceof String) return text(a) + text(b);
        return arithmetic(a, b, ADD, line, col);
    }

    private static GbNumber operand(Object value, Object other, String op, int line, int col) {
        if (value == UNKNOWN || other == UNKNOWN)
            throw new GbError("unknown cannot be used in arithmetic", 1003, SOURCE, line, col);
        GbNumber n = number(value);
        if (n == null) throw new GbError("arithmetic operator '" + op + "' expected number but got "
                + Decision.Numbers.kind(value), 1003, SOURCE, line, col);
        return n;
    }

    private static GbNumber divide(Object a, Object b, int line) {
        return divide(a, b, line, column(line));
    }

    private static GbNumber divide(Object a, Object b, int line, int col) {
        try {
            return operand(a, b, "/", line, col).divide(operand(b, a, "/", line, col));
        } catch (ArithmeticException ex) {
            throw new GbError(ex.getMessage(), 1002, SOURCE, line, col);
        }
    }

    private static String text(Object value) {
        return GbPrint.format(value);
    }

    private static Object get(Object record, String key) {
        return record instanceof Map<?, ?> map && map.containsKey(key) ? map.get(key) : UNKNOWN;
    }

    private static Object field(Object record, String key, int line, int col) {
        if (record instanceof Map<?, ?> map && map.containsKey(key)) return map.get(key);
        throw new GbError("unknown record field: " + key, 1003, SOURCE, line, col);
    }

    private static Map<String, Object> rec(Object... fields) {
        Map<String, Object> result = new LinkedHashMap<>();
        for (int i = 0; i < fields.length; i += 2) result.put((String) fields[i], fields[i + 1]);
        return result;
    }

    private static GbError error(int line, String message) {
        return new GbError(message, 2000, SOURCE, line, column(line));
    }

    private static int column(int line) {
        return switch (line) {
            case 61, 95, 144, 147, 162, 250, 407, 458 -> 17;
            case 281 -> 9;
            case 94, 244 -> 24;
            case 121 -> 18;
            case 243 -> 25;
            case 255, 456, 463 -> 27;
            case 256, 426 -> 26;
            case 264, 430, 446, 447 -> 21;
            case 267 -> 45;
            case 328 -> 46;
            case 370 -> 50;
            case 411, 417 -> 30;
            case 418 -> 37;
            case 225 -> 53;
            case 455 -> 29;
            case 38, 50, 66, 86, 91, 134, 139, 209, 212, 216, 226, 236, 299, 360, 403, 412, 415, 440, 450 -> 13;
            default -> throw new AssertionError("No scoring source position for line " + line);
        };
    }
}
