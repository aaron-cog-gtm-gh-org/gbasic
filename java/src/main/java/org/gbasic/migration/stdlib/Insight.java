package org.gbasic.migration.stdlib;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.gbasic.migration.runtime.GbNumber;
import org.gbasic.migration.runtime.GbRuntimeException;

import static org.gbasic.migration.runtime.GbPrint.Missing.UNKNOWN;
import static org.gbasic.migration.runtime.GbValues.record;
import static org.gbasic.migration.stdlib.Decision.binary;
import static org.gbasic.migration.stdlib.Decision.eq;
import static org.gbasic.migration.stdlib.Decision.get;
import static org.gbasic.migration.stdlib.Decision.integer;
import static org.gbasic.migration.stdlib.Decision.text;

public final class Insight {
    private static final Decision.Numbers M = new Decision.Numbers("stdlib/insight.bas");
    private static final GbNumber ZERO = integer(0);
    private static final GbNumber ONE = integer(1);

    private Insight() {}

    public static Map<String, Object> explainChange(Frame frame, Object spec) {
        if (!(spec instanceof Map<?, ?>)) throw M.error(38, 13, "insight.explain_change expects a spec record");
        for (String f : List.of("measure", "period", "baseline", "current", "dimensions", "comparison", "null")) {
            if (get(spec, f) != UNKNOWN) continue;
            if ("null".equals(f)) throw M.error(48, 21, "insight.explain_change: the null must be declared"
                    + " -- what counts as ordinary changes every answer downstream, and `siblings` is right for a"
                    + " stationary measure and wrong under seasonality (design R8). One of " + String.join(", ", Reasoning.nulls()));
            if ("comparison".equals(f)) throw M.error(56, 21, "insight.explain_change: the comparison must be declared"
                    + " -- period over period, versus last year and versus forecast disagree routinely and each"
                    + " answers a different question. One of " + String.join(", ", Reasoning.comparisons()));
            throw M.error(62, 17, "insight.explain_change needs a " + f);
        }
        Object comparison = get(spec, "comparison"), nullKind = get(spec, "null");
        if (!Reasoning.comparisons().contains(comparison)) throw M.error(66, 13, "insight.explain_change: comparison must be one of "
                + String.join(", ", Reasoning.comparisons()) + " -- period over period, versus last year and versus"
                + " forecast disagree routinely and each answers a different question (got " + text(comparison) + ")");
        if (!Reasoning.nulls().contains(nullKind)) throw M.error(73, 13, "insight.explain_change: the null must be declared and be one of "
                + String.join(", ", Reasoning.nulls()) + " (got " + text(nullKind) + ")");
        if (!(get(spec, "dimensions") instanceof List<?> dims) || dims.isEmpty())
            throw M.error(79, 13, "insight.explain_change needs a non-empty list of dimensions");
        var rows = frame.toRows();
        if (rows.isEmpty()) throw M.error(84, 13, "insight.explain_change: the frame has no rows");
        var columns = rows.get(0).keySet();
        for (Object c : dims) if (!columns.contains(c))
            throw M.error(89, 17, "insight.explain_change: no column " + text(c) + " to decompose by");
        Object measure = get(spec, "measure"), period = get(spec, "period");
        for (Object c : List.of(measure, period)) if (!columns.contains(c))
            throw M.error(95, 17, "insight.explain_change: no column " + text(c));
        Object assoc = get(spec, "associations");
        if (assoc != UNKNOWN && !(assoc instanceof List<?>))
            throw M.error(1003, 102, 9, "for in expects an array, a file, an sql block or a csv source");
        List<?> assocNames = assoc instanceof List<?> list ? list : List.of();
        for (Object c : assocNames) if (!columns.contains(c))
            throw M.error(104, 17, "insight.explain_change: no association column " + text(c));

        Object baseline = get(spec, "baseline"), current = get(spec, "current");
        List<Cell> cells = accumulate(rows, dims, assocNames, text(measure), text(period), baseline, current);
        int n = cells.size();
        if (n < 2) throw M.error(114, 13, "insight.explain_change: the decomposition produced " + n
                + " cell -- a null needs siblings to be drawn from, so there is nothing to compare this against");
        List<GbNumber> changes = new ArrayList<>(), baselines = new ArrayList<>();
        for (Cell c : cells) changes.add(M.sub(c.current, c.baseline, 121));
        double mean = M.mean(changes, 123), sd = M.sd(changes, 124);
        GbNumber baseTotal = ZERO, currentTotal = ZERO;
        for (Cell c : cells) {
            baselines.add(M.n(c.baseline, 129));
            baseTotal = M.add(baseTotal, c.baseline, 129);
            currentTotal = M.add(currentTotal, c.current, 130);
        }
        GbNumber net = M.sub(currentTotal, baseTotal, 132);
        GbNumber alpha = Decision.Numbers.number(fallback(get(spec, "alpha"), GbNumber.parse("0.05")));
        if (alpha == null || M.le(alpha, ZERO, 154) || M.le(ONE, alpha, 154))
            throw M.error(155, 13, "insight.explain_change: alpha must be a number between 0 and 1");
        if (n < 4) throw M.error(177, 13, "insight.explain_change: " + n + " cells is too few to judge one against the others"
                + " -- a leave-one-out spread needs at least two degrees of freedom, and a search this narrow cannot establish"
                + " anything. Decompose by fewer dimensions, or accept that this question is not answerable from this data");

        Object draws = fallback(get(spec, "draws"), integer(200)), seed = fallback(get(spec, "permute_seed"), ONE);
        GbNumber repetitions = whole(fallback(get(spec, "repetitions"), ONE), 219, "repetitions must be a whole number"
                + " of runs, at least 1 -- it is how many times this same search will be asked, and the correction is family-wise"
                + " over cells TIMES runs (design R18)");
        GbNumber maxCauses = whole(fallback(get(spec, "max_causes"), ONE), 230, "max_causes must be a whole number of cells, at least 1");
        GbNumber trimNumber = M.sub(maxCauses, ONE, 233);
        GbNumber remaining = M.sub(integer(n - 1), trimNumber, 234);
        if (M.lt(remaining, integer(3), 234)) throw M.error(235, 13, "insight.explain_change: max_causes " + text(maxCauses)
                + " would leave " + text(remaining) + " cells to define ordinary out of " + n + " -- allowing for that"
                + " many simultaneous causes in a search this narrow means there is no population left to judge them against");
        int trim = (int) trimNumber.doubleValue();
        boolean permuted = "siblings_permuted".equals(nullKind);
        if (trim > 0 && !permuted) throw M.error(250, 13, "insight.explain_change: max_causes above 1 needs"
                + " null: \"siblings_permuted\" -- trimming the reference changes the statistic, and the t threshold is a formula"
                + " for the untrimmed one. The permuted null takes its threshold from the statistic actually used, so it"
                + " follows the trim; the t formula does not and would report causes that are not there");
        double threshold;
        Map<String, Object> calibration;
        if (permuted) {
            double adjusted = M.div(alpha, repetitions, 276).doubleValue();
            if (M.mul(binary(adjusted), draws, 276, 40).doubleValue() < 10)
                throw M.error(278, 17, "insight.explain_change: a permuted threshold at alpha "
                    + text(alpha) + " over " + text(repetitions) + " run(s) needs at least "
                    + text(binary(Math.ceil(M.div(M.mul(integer(10), repetitions, 281, 41), alpha, 281, 55).doubleValue())))
                    + " draws and has " + text(draws) + " -- with fewer, the threshold is just the largest draw and its coverage"
                    + " is not the alpha you asked for. Raise `draws`, or use null: \"siblings\" and accept its tail-weight assumption instead");
            threshold = permutedThreshold(cells, adjusted, draws, seed, trim);
            calibration = record("method", "period-label permutation", "assumed", false, "draws", draws, "seed", seed,
                    "measured_null_rate", "0.085 at 20 cells and 0.050 at 40, at 200 draws; 0.070 at 20 cells at 800 draws"
                            + " (lognormal revenue, 200 trials each). More draws estimate the quantile better and cost proportionally more",
                    "note", "the threshold comes from this data's own variability, so it follows the tails rather than assuming them");
        } else {
            GbNumber denom = M.mul(integer(2L * n), repetitions, 310, 61);
            Object critical = Stats.tQuantile(1 - M.div(alpha, denom, 310, 52).doubleValue(), n - 2);
            threshold = critical == UNKNOWN ? Double.NaN : M.d(critical, 310);
            calibration = record("method", "t quantile", "assumed", true,
                    "measured_null_rate", "0.047 light-tailed; 0.100 at 20 cells and 0.130 at 40 for lognormal revenue",
                    "note", "EXACT ONLY FOR LIGHT-TAILED cell changes. A change is a difference of two independent sums"
                            + " so its skew cancels; tail weight does not, and revenue-like data has it."
                            + " Declare null: \"siblings_permuted\" to take the threshold from the data instead");
        }

        double se = sd > 0 ? sd / Math.sqrt(n) : 0, t = se > 0 ? mean / se : 0;
        long down = 0, up = 0;
        for (GbNumber d : changes) {
            if (M.lt(d, ZERO, 362)) down++;
            if (M.lt(ZERO, d, 365)) up++;
        }
        long moved = down + up;
        double sign = moved == 0 ? 1 : Math.min(1, 2 * M.d(Stats.binomCdf(Math.min(down, up), moved, 0.5), 381));
        boolean common = sign < alpha.doubleValue(), reportable = Math.abs(t) >= 2;
        String withheld = "";
        if (!reportable) withheld = "the net change is not distinguishable from zero (t = " + rounded(t, 2)
                + " over " + n + " cells), so a share of it would be a share of something not established";
        else if (common) {
            reportable = false;
            withheld = "this movement is common to the population -- " + Math.max(up, down) + " of " + moved
                    + " cells moved " + (up > down ? "up" : "down") + " (sign test p = " + rounded(sign, 5)
                    + "), so it happened everywhere and the decomposition has not located it. A share would attribute to one"
                    + " cell what every cell did. Seasonality, a common shock and a broken feed all look like this and the"
                    + " data cannot tell them apart; compare like with like (comparison: \"versus_last_year\")"
                    + " if the measure has a season (design R13)";
        }
        baselines.sort(Insight::compareNumbers);
        GbNumber typical = (n & 1) == 0 ? binary((baselines.get(n / 2 - 1).doubleValue()
                + baselines.get(n / 2).doubleValue()) / 2)
                : baselines.get(n / 2);
        GbNumber detectable = binary(threshold * sd);
        Sums sums = sums(changes);
        List<Map<String, Object>> contributors = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            Cell c = cells.get(i);
            GbNumber d = M.sub(c.current, c.baseline, 454);
            GbNumber z = trim == 0 ? loo(d, n, sums) : trimmed(changes, i, trim);
            Object share = reportable && !eq(net, ZERO) ? M.div(d, net, 467) : UNKNOWN;
            contributors.add(record("path", c.path, "change", d, "baseline", c.baseline, "current", c.current,
                    "share", share, "z", z, "clears", Math.abs(z.doubleValue()) > threshold));
        }
        contributors.sort((a, b) -> compareNumbers(M.abs(b.get("change"), 1072), M.abs(a.get("change"), 1072)));
        if (Double.isNaN(threshold)) throw M.error(1003, 478, 13, "unknown cannot be used as a condition");
        List<Object> clearing = contributors.stream().filter(c -> Boolean.TRUE.equals(c.get("clears"))).map(c -> c.get("path")).toList();
        var top = contributors.get(0);
        List<Map<String, Object>> associations = new ArrayList<>();
        for (int i = 0; i < assocNames.size(); i++) {
            List<GbNumber> other = new ArrayList<>();
            for (Cell c : cells) other.add(M.sub(c.assocCurrent[i], c.assocBaseline[i], 799));
            associations.add(record("measure", assocNames.get(i), "correlation", correlation(changes, other),
                    "relationship", "moved with", "explains", false));
        }
        var provenance = Reasoning.provenance(record("method", "explain_change/siblings", "rows", integer(rows.size()),
                "parameters", record("measure", measure, "period", period, "baseline", baseline, "current", current,
                        "dimensions", dims, "comparison", comparison, "null", nullKind, "alpha_requested", alpha,
                        "repetitions", repetitions, "threshold_method", calibration.get("method"), "threshold_assumed", calibration.get("assumed")),
                "assumptions", List.of("ordinary movement is stationary across cells", "cells vary independently"), "as_of", get(spec, "as_of")));
        return Reasoning.finding(record("subject", fallback(get(spec, "subject"), measure), "measure", measure,
                "period", record("baseline", baseline, "current", current), "comparison", comparison,
                "observation", record("baseline", baseTotal, "current", currentTotal, "change", net,
                        "change_pct", eq(baseTotal, ZERO) ? UNKNOWN : M.div(net, baseTotal, 506)),
                "search", record("dimensions", dims, "cells", integer(n), "width", binary(threshold), "alpha_requested", alpha,
                        "correction", eq(repetitions, ONE) ? "bonferroni over the cells of this one search"
                                : "bonferroni over the cells of this search times " + text(repetitions) + " runs",
                        "repetitions", repetitions, "max_causes", maxCauses, "detectable", record("change", detectable,
                                "typical_cell", typical, "share", eq(typical, ZERO) ? UNKNOWN : M.div(detectable, typical, 446))),
                "null", record("kind", nullKind, "mean", binary(mean), "sd", binary(sd), "threshold", binary(threshold),
                        "net_t", se > 0 ? binary(t) : ZERO, "standardized", "leave_one_out", "df", integer(n - 2),
                        "common_movement", record("down", integer(down), "up", integer(up),
                                "p", moved == 0 || sign >= 1 ? ONE : binary(sign), "common", common),
                        "calibration", calibration, "draws", draws, "permute_seed", seed),
                "strength", record("z", top.get("z"), "clears", top.get("clears"), "leader", top.get("path"), "clearing", clearing),
                "contributors", contributors, "shares_reportable", reportable, "shares_withheld_because", withheld,
                "associations", associations, "provenance", provenance));
    }

    private static final class Cell {
        private final List<String> path;
        private final List<Object> values = new ArrayList<>();
        private Object baseline = ZERO;
        private Object current = ZERO;
        private int baselineCount;
        private final Object[] assocBaseline;
        private final Object[] assocCurrent;

        private Cell(List<String> path, int associations) {
            this.path = path;
            this.assocBaseline = new Object[associations];
            this.assocCurrent = new Object[associations];
            java.util.Arrays.fill(assocBaseline, ZERO);
            java.util.Arrays.fill(assocCurrent, ZERO);
        }
    }

    private static List<Cell> accumulate(List<? extends Map<String, ?>> rows, List<?> dims, List<?> assoc,
                                         String measure, String period, Object baseline, Object current) {
        Map<List<String>, Cell> cells = new LinkedHashMap<>();
        for (var row : rows) {
            List<String> path = dims.stream().map(d -> text(row.get(d))).toList();
            Cell c = cells.computeIfAbsent(path, p -> new Cell(p, assoc.size()));
            boolean base = eq(row.get(period), baseline);
            if (!base && !eq(row.get(period), current)) continue;
            Object value = row.get(measure);
            if (base) {
                c.baseline = M.sum(c.baseline, value, 766);
                c.baselineCount++;
            } else c.current = M.sum(c.current, value, 775);
            c.values.add(value);
            for (int i = 0; i < assoc.size(); i++) {
                Object[] dest = base ? c.assocBaseline : c.assocCurrent;
                dest[i] = M.sum(dest[i], row.get(assoc.get(i)), base ? 772 : 780);
            }
        }
        return new ArrayList<>(cells.values());
    }

    private record Sums(GbNumber total, GbNumber squares) {}

    private static Sums sums(List<GbNumber> xs) {
        GbNumber t = ZERO, q = ZERO;
        for (GbNumber x : xs) {
            t = M.add(t, x, 912);
            q = M.add(q, M.mul(x, x, 913, 23), 913);
        }
        return new Sums(t, q);
    }

    private static GbNumber loo(GbNumber x, int n, Sums sums) {
        if (n < 3) return ZERO;
        GbNumber total = M.sub(sums.total, x, 820);
        double mean = M.div(total, integer(n - 1), 820, 35).doubleValue();
        GbNumber q = M.sub(sums.squares, M.mul(x, x, 821, 34), 821);
        GbNumber left = M.sub(sums.total, x, 822, 33), right = M.sub(sums.total, x, 822, 47);
        GbNumber ss = M.sub(q, M.div(M.mul(left, right, 822, 38), integer(n - 1), 822, 52), 822);
        if (M.le(ss, ZERO, 823)) return ZERO;
        double sd = Math.sqrt(ss.doubleValue() / (n - 2));
        return sd <= 0 ? ZERO : binary((x.doubleValue() - mean) / sd);
    }

    private static GbNumber trimmed(List<GbNumber> xs, int at, int trim) {
        if (xs.size() - 1 - trim < 3) return ZERO;
        List<GbNumber> others = new ArrayList<>(xs);
        others.remove(at);
        for (int k = 0; k < trim; k++) {
            double mean = M.mean(others, 888), max = -1;
            int worst = 0;
            for (int i = 0; i < others.size(); i++) {
                double delta = Math.abs(others.get(i).doubleValue() - mean);
                if (delta > max) {
                    max = delta;
                    worst = i;
                }
            }
            others.remove(worst);
        }
        double sd = M.sd(others, 901);
        return sd <= 0 ? ZERO : binary((xs.get(at).doubleValue() - M.mean(others, 900)) / sd);
    }

    private static double permutedThreshold(List<Cell> cells, double alpha, Object draws, Object seed, int trim) {
        List<Double> maxes = new ArrayList<>();
        for (long b = 1; M.le(integer(b), draws, 985); b++) {
            List<GbNumber> changes = new ArrayList<>();
            for (int i = 0; i < cells.size(); i++) {
                Cell c = cells.get(i);
                int[] order = shuffle(c.values.size(), seed, i, b);
                GbNumber lo = ZERO, hi = ZERO;
                for (int j = 0; j < order.length; j++) {
                    if (j < c.baselineCount) lo = M.add(lo, c.values.get(order[j]), 999);
                    else hi = M.add(hi, c.values.get(order[j]), 1001);
                }
                changes.add(M.sub(hi, lo, 1004));
            }
            Sums totals = trim == 0 ? sums(changes) : null;
            double max = 0;
            for (int i = 0; i < changes.size(); i++) {
                var z = trim == 0 ? loo(changes.get(i), changes.size(), totals) : trimmed(changes, i, trim);
                max = Math.max(max, Math.abs(z.doubleValue()));
            }
            maxes.add(max);
        }
        maxes.sort(Double::compare);
        long index = (long) Math.floor((1 - alpha) * M.d(draws, 1010));
        return maxes.get((int) Math.min(maxes.size() - 1L, Math.max(0, index)));
    }

    private static int[] shuffle(int n, Object seed, int cell, long b) {
        int[] a = new int[n];
        for (int i = 0; i < n; i++) a[i] = i;
        for (int i = n - 1; i > 0; i--) {
            GbNumber cellSeed = M.add(seed, integer(cell), 1027);
            int j = (int) (permutationBit(cellSeed, integer(b), integer(i)) % (i + 1));
            int tmp = a[i];
            a[i] = a[j];
            a[j] = tmp;
        }
        return a;
    }

    public static long permutationBit(Object seed, Object draw, Object step) {
        GbNumber seedPart = M.mul(seed, integer(2654435), 1039, 22);
        GbNumber drawPart = M.mul(draw, integer(40503), 1039, 36);
        GbNumber stepPart = M.mul(step, integer(12289), 1039, 48);
        GbNumber x = M.add(M.add(seedPart, drawPart, 1039, 32), stepPart, 1039, 44);
        double h = x.kind() == GbNumber.Kind.INTEGER ? Math.floorMod(x.exactValue().longValue(), 1000003)
                : x.doubleValue() - Math.floor(x.doubleValue() / 1000003) * 1000003;
        if (h != Math.floor(h) || !(h >= 0 && h < 0x1.0p32)) throw M.error(1040, 9, "shl: value must be an integer in [0, 2^32)");
        long bits = (long) h;
        bits ^= (bits << 7) & 0xffffffffL;
        bits ^= bits >>> 11;
        return (bits * 2654435 + 12345) % 1000003;
    }

    private static Object correlation(List<GbNumber> a, List<GbNumber> b) {
        if (a.size() < 2) return UNKNOWN;
        double ma = M.mean(a, 1050), mb = M.mean(b, 1051), sa = 0, sb = 0, sab = 0;
        for (int i = 0; i < a.size(); i++) {
            double da = a.get(i).doubleValue() - ma, db = b.get(i).doubleValue() - mb;
            sa += da * da;
            sb += db * db;
            sab += da * db;
        }
        return sa <= 0 || sb <= 0 ? UNKNOWN : binary(sab / Math.sqrt(sa * sb));
    }

    public static Map<String, Object> weigh(Object finding, Object hypotheses) {
        if (!(finding instanceof Map<?, ?>) || get(finding, "contributors") == UNKNOWN)
            throw M.error(562, 13, "insight.weigh expects a Finding");
        if (!(hypotheses instanceof List<?> hs) || hs.isEmpty()) throw M.error(565, 13, "insight.weigh expects a non-empty array of hypotheses");
        List<?> contributors = (List<?>) get(finding, "contributors");
        List<?> dims = (List<?>) get(get(finding, "search"), "dimensions");
        List<String> affected = new ArrayList<>();
        for (Object c : contributors) if (Boolean.TRUE.equals(get(c, "clears"))) affected.add(hypothesisKey((List<?>) get(c, "path")));
        if (affected.isEmpty()) throw M.error(575, 13, "insight.weigh: this finding has no cell that cleared its threshold, so there"
                + " is no pattern to explain -- weighing hypotheses against nothing would rank stories by how little they claim");
        List<Prediction> scored = new ArrayList<>();
        for (Object h : hs) {
            Object predicts = get(h, "predicts"), discriminator = get(h, "discriminator");
            if (predicts == UNKNOWN || discriminator == UNKNOWN) throw M.error(584, 17, "insight.weigh: every hypothesis must be built"
                    + " with reasoning.hypothesis");
            List<String> predicted = new ArrayList<>();
            List<Boolean> coverage = new ArrayList<>();
            for (Object c : contributors) {
                List<?> path = (List<?>) get(c, "path");
                boolean matches = matches(path, dims, (Map<?, ?>) predicts);
                coverage.add(matches);
                if (matches) predicted.add(hypothesisKey(path));
            }
            long hit = affected.stream().filter(predicted::contains).count();
            long union = predicted.size() + (long) affected.size() - hit;
            GbNumber agreement = union > 0 ? binary((double) hit / union) : ZERO;
            var row = record("name", get(h, "name"), "predicts", predicts, "discriminator", discriminator,
                    "predicted", integer(predicted.size()), "hit", integer(hit), "over_predicted", integer(predicted.size() - hit),
                    "unexplained", integer(affected.size() - hit), "agreement", agreement, "explains", false);
            scored.add(new Prediction(row, coverage, agreement.doubleValue()));
        }
        scored.sort(Comparator.comparingDouble(Prediction::agreement).reversed());
        Object leader = scored.get(0).row.get("name");
        List<Map<String, Object>> ties = new ArrayList<>();
        List<?> leaderPair = null;
        for (int i = 0; i < scored.size(); i++) {
            var a = scored.get(i);
            for (int j = i + 1; j < scored.size(); j++) {
                var b = scored.get(j);
                if (!a.coverage.equals(b.coverage)) continue;
                List<?> separate = List.of(a.row.get("discriminator"), b.row.get("discriminator"));
                ties.add(record("a", a.row.get("name"), "b", b.row.get("name"), "agreement", a.row.get("agreement"), "separate_them_by", separate));
                if (leaderPair == null && (eq(leader, a.row.get("name")) || eq(leader, b.row.get("name")))) leaderPair = separate;
            }
        }
        String next = leaderPair == null ? "to confirm the leader rather than merely rank it, observe: " + text(scored.get(0).row.get("discriminator"))
                : "the leading hypotheses predict the same cells and this data cannot separate them. Observe: "
                + String.join("  OR  ", leaderPair.stream().map(Decision::text).toList());
        return record("affected_cells", integer(affected.size()), "hypotheses", scored.stream().map(Prediction::row).toList(),
                "leader", leader, "leader_is_separable", leaderPair == null, "indistinguishable", ties,
                "agreement_is", "set agreement between predicted and affected cells (hits / union), NOT a probability that the hypothesis is true",
                "next_test", next);
    }

    private record Prediction(Map<String, Object> row, List<Boolean> coverage, double agreement) {}

    private static boolean matches(List<?> path, List<?> dims, Map<?, ?> predicts) {
        for (var e : predicts.entrySet()) {
            int index = dims.indexOf(e.getKey());
            if (index < 0) throw M.error(682, 17, "insight.weigh: a hypothesis predicts on `" + text(e.getKey())
                    + "`, which is not one of the dimensions this finding searched ("
                    + String.join(", ", dims.stream().map(Decision::text).toList()) + ")");
            if (!eq(path.get(index), e.getValue())) return false;
        }
        return true;
    }

    private static String hypothesisKey(List<?> path) {
        return String.join("/", path.stream().map(Decision::text).toList());
    }

    private static int compareNumbers(GbNumber a, GbNumber b) {
        return switch (a.compare(b)) {
            case LESS -> -1;
            case GREATER -> 1;
            default -> 0;
        };
    }

    private static GbNumber whole(Object value, int line, String message) {
        GbNumber n = Decision.Numbers.number(value);
        if (n == null || M.lt(n, ONE, line) || (n.kind() == GbNumber.Kind.INEXACT
                ? n.doubleValue() != Math.floor(n.doubleValue())
                : n.exactValue().remainder(BigDecimal.ONE).signum() != 0)) throw M.error(line, 13, "insight.explain_change: " + message);
        return n;
    }

    private static Object fallback(Object value, Object fallback) { return value == UNKNOWN ? fallback : value; }
    private static String rounded(double v, int places) { return text(binary(v).round(places)); }
}
