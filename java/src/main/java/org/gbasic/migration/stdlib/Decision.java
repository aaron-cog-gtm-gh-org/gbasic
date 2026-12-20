package org.gbasic.migration.stdlib;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import org.gbasic.migration.runtime.GbFunction;
import org.gbasic.migration.runtime.GbNumber;
import org.gbasic.migration.runtime.GbPrint;
import org.gbasic.migration.runtime.GbRuntimeException;

import static org.gbasic.migration.runtime.GbNumber.Operator.ADD;
import static org.gbasic.migration.runtime.GbNumber.Operator.MULTIPLY;
import static org.gbasic.migration.runtime.GbNumber.Operator.SUBTRACT;
import static org.gbasic.migration.runtime.GbPrint.Missing.UNKNOWN;
import static org.gbasic.migration.runtime.GbValues.record;

public final class Decision {
    private static final String SOURCE = "stdlib/decision.bas";
    private static final Numbers M = new Numbers(SOURCE);

    private Decision() {}

    public static List<String> sizings() {
        return List.of("aggregate", "leading_cell");
    }

    public static Map<String, Object> calibrate(Object evidences) {
        if (!(evidences instanceof List<?> es)) throw error(50, "decision.calibrate expects an array of evidence");
        int n = es.size();
        if (n < 2) throw error(54, "decision.calibrate: " + n + " observation is not a calibration -- an interval needs"
                + " at least two, and a single measurement offers no way to tell a real effect from the one time it happened to work");
        List<Object> effects = new ArrayList<>();
        Object about = UNKNOWN;
        for (int i = 0; i < n; i++) {
            Object e = es.get(i);
            String label = "decision.calibrate: item " + (i + 1);
            if (!(e instanceof Map<?, ?>) || !"prior_action".equals(get(e, "kind")))
                throw error(63, label + " is not evidence from reasoning.as_evidence");
            if (!Boolean.TRUE.equals(get(e, "controlled"))) throw error(67, label
                    + " is not controlled -- calibrating from what merely happened next reproduces the regression it measured (R10)");
            Object effect = get(e, "effect");
            if (effect == UNKNOWN) throw error(72, label + " has no measured effect");
            effects.add(effect);
            Object a = get(e, "about");
            if (!(a instanceof Map<?, ?>) || get(a, "measure") == UNKNOWN) throw error(88, label
                    + " does not say what it was about, so nothing can tell whether it belongs in this pool (design R16)");
            if (i == 0) about = a;
            if (!eq(get(a, "measure"), get(about, "measure"))) throw error(96, label + " measures "
                    + text(get(a, "measure")) + " and item 1 measures " + text(get(about, "measure"))
                    + " -- these are not observations of one quantity, and their average is not an estimate of anything (design R16)");
            if (!eq(get(a, "intervention"), get(about, "intervention"))) throw error(103, label + " is about "
                    + text(get(a, "intervention")) + " and item 1 about " + text(get(about, "intervention"))
                    + " -- calibrating one intervention from another's outcomes answers a question nobody asked, confidently (design R16)");
        }
        double mean = M.mean(effects, 110), sd = M.sd(effects, 111), se = sd / Math.sqrt(n);
        double critical = M.d(Stats.tQuantile(0.975, n - 1), 115);
        return record("n", integer(n), "estimate", binary(mean), "sd", binary(sd), "standard_error", binary(se),
                "low", binary(mean - critical * se), "high", binary(mean + critical * se), "level", GbNumber.parse("0.95"),
                "about", about, "from", "controlled outcomes");
    }

    public static Map<String, Object> evaluate(Object finding, Object context, Object alternatives, Object spec) {
        Object observation = get(finding, "observation");
        if (!(finding instanceof Map<?, ?>) || observation == UNKNOWN) throw error(129, "decision.evaluate expects a Finding");
        Reasoning.checkContext(context, "decision.evaluate");
        if (!(alternatives instanceof List<?> options) || options.isEmpty())
            throw error(133, "decision.evaluate expects a non-empty array of alternatives");
        if (!(spec instanceof Map<?, ?>)) throw error(136, "decision.evaluate expects a spec record");
        Object authority = get(context, "authority"), limit = get(authority, "spend_limit");
        if (authority == UNKNOWN || limit == UNKNOWN) throw error(140, "decision.evaluate: the context needs an authority with a"
                + " spend_limit -- an unset authority means NOTHING may execute, and leaving it out would silently mean the opposite (design §7)");

        boolean recovery = options.stream().anyMatch(a -> get(a, "recovers") != UNKNOWN);
        Object sizing = get(spec, "sizing");
        Object loss = integer(0);
        String quantity = "none";
        if (recovery) {
            if (sizing == UNKNOWN) throw error(159, "decision.evaluate: an alternative sized by `recovers` needs a declared"
                    + " `sizing` -- one of " + String.join(", ", sizings())
                    + ". They are different numbers and pick opposite actions (design R9)");
            if (!sizings().contains(sizing)) throw error(165, "decision.evaluate: sizing must be one of "
                    + String.join(", ", sizings()) + " (got " + text(sizing) + ")");
            quantity = (String) sizing;
            loss = size(finding, quantity);
        }
        List<Map<String, Object>> scored = new ArrayList<>();
        Map<String, Object> best = null;
        for (int i = 0; i < options.size(); i++) {
            Object a = options.get(i), name = get(a, "name"), cost = get(a, "cost");
            if (name == UNKNOWN || cost == UNKNOWN) throw error(182, "decision.evaluate: alternative " + (i + 1) + " needs a name and a cost");
            Object benefit = benefit(a, loss, null, 189);
            Object value = M.sub(benefit, cost, 193);
            var row = record("name", name, "cost", cost, "benefit", benefit, "expected_value", value,
                    "within_authority", M.le(cost, limit, 194));
            scored.add(row);
            if (best == null || M.lt(best.get("expected_value"), value, 199)) best = row;
        }
        Object recommendation = best.get("name"), cost = best.get("cost");
        boolean within = Boolean.TRUE.equals(best.get("within_authority"));
        Object assurance = UNKNOWN;
        Object assuranceIs = record("swept", UNKNOWN, "why",
                "no alternative is sized by a recovery assumption, so there was nothing to sweep");
        List<Map<String, Object>> sensitivities = new ArrayList<>();
        Object originalRange = get(spec, "sensitivity_range"), calibration = get(spec, "calibration");
        if (recovery) {
            Object range = originalRange;
            String from = "a range the caller declared";
            if (calibration != UNKNOWN) {
                Object low = get(calibration, "low"), high = get(calibration, "high"), base = get(calibration, "estimate");
                if (low == UNKNOWN || high == UNKNOWN) throw error(219, "decision.evaluate: a calibration needs low and high");
                if (eq(base, integer(0))) throw error(224,
                        "decision.evaluate: the calibrated estimate is zero, so it cannot scale an assumed recovery");
                from = "the calibrated interval, from " + text(get(calibration, "n")) + " controlled outcomes";
                GbNumber lo = M.div(low, base, 230), hi = M.div(high, base, 230);
                range = List.of(M.lt(integer(1), lo, 231) ? integer(1) : lo,
                        M.lt(hi, integer(1), 234) ? integer(1) : hi);
            }
            if (range == UNKNOWN) throw error(239, "decision.evaluate: an alternative sized by `recovers` needs a"
                    + " `sensitivity_range` to be assured over. A recommendation with no sensitivity is the"
                    + " \"Option A is best\" output this layer exists to improve on");
            if (!(range instanceof List<?> rng) || rng.size() != 2 || M.lt(integer(1), rng.get(0), 245)
                    || M.lt(rng.get(1), integer(1), 245)) throw error(246, "decision.evaluate: sensitivity_range must be [lo, hi]"
                    + " with lo <= 1 <= hi -- it scales the assumed recoveries, so a range excluding 1 never visits the"
                    + " assumption the recommendation was made under");
            Object previous = "";
            int held = 0;
            for (int k = 0; k <= 20; k++) {
                GbNumber r = point(rng.get(0), rng.get(1), k, 20, 534);
                Object w = winner(options, loss, r, 543);
                if (eq(w, recommendation)) held++;
                if (!eq(previous, "") && !eq(w, previous)) sensitivities.add(record("at", r.round(4), "from", previous, "to", w));
                previous = w;
            }
            assurance = binary(held / 21.0);
            assuranceIs = record("definition", "the share of the swept range of the recovery assumption over which the recommendation does not change",
                    "swept", "the recovery assumption, as a multiplier on the assumed recovery of every alternative",
                    "over", rng, "from", from, "steps", integer(21),
                    "held_fixed", List.of("the sized-off quantity (" + quantity + " = " + text(loss) + ")",
                            "the cost of every alternative", "the set of alternatives considered"),
                    "is_not", "not a probability that the recommendation is right, and not a statement about anything held fixed above");
            Object nominal = winner(options, loss, integer(1), 574);
            if (!eq(nominal, recommendation)) throw error(294, "decision.evaluate: the sensitivity sweep disagrees with"
                    + " the point estimate at the nominal assumption (" + text(nominal) + " against " + text(recommendation)
                    + ") -- one of them is wrong and the recommendation cannot be trusted either way");
        }
        Object measure = get(finding, "measure"), change = get(observation, "change");
        Object threshold = get(get(context, "thresholds"), text(measure));
        var materiality = record("threshold", threshold, "change", change,
                "is_material", threshold == UNKNOWN ? UNKNOWN : M.le(threshold, M.abs(change, 476), 476),
                "why", threshold == UNKNOWN ? "no threshold declared for " + text(measure) : "");
        Object objectives = get(context, "objectives");
        Object objective = record("measure", measure, "direction", "unstated");
        if (objectives instanceof List<?> list && !list.isEmpty()) {
            objective = list.get(0);
            for (Object o : list) {
                if (eq(get(o, "measure"), measure)) { objective = o; break; }
            }
        }
        return Reasoning.decision(record("objective", objective, "finding", finding, "materiality", materiality,
                "alternatives", scored, "recommendation", recommendation, "expected_value", best.get("expected_value"),
                "authority_required", !within, "authority_reason", "cost " + text(cost)
                        + (within ? " is within" : " exceeds") + " the spend limit of " + text(limit)
                        + (within ? "" : " -- this decision is a recommendation and needs approval before it may execute"),
                "assurance", assurance, "assurance_is", assuranceIs, "sensitivities", sensitivities,
                "sized_off", record("quantity", quantity, "established", true, "value", loss),
                "provenance", Reasoning.provenance(record("method", "evaluate/expected_value", "rows", integer(options.size()),
                        "parameters", record("sizing", sizing, "sensitivity_range", originalRange,
                                "calibrated_from", get(calibration, "n"), "spend_limit", limit),
                        "assumptions", List.of("alternatives are mutually exclusive", "the recovery fraction is the only uncertainty swept")))));
    }

    private static Object size(Object finding, String sizing) {
        Object value;
        boolean established;
        Object why;
        if ("aggregate".equals(sizing)) {
            established = Boolean.TRUE.equals(get(finding, "shares_reportable"));
            why = get(finding, "shares_withheld_because");
            if (why == UNKNOWN) why = "the finding did not establish the aggregate change";
            value = get(get(finding, "observation"), "change");
        } else {
            established = Boolean.TRUE.equals(get(get(finding, "strength"), "clears"));
            why = "the leading cell does not clear the threshold for a search of "
                    + text(get(get(finding, "search"), "cells")) + " cells";
            value = get(((List<?>) get(finding, "contributors")).get(0), "change");
        }
        if (!established) throw error(170, "decision.evaluate: sized off the " + sizing + ", which"
                + " this finding did not establish -- " + text(why)
                + ". Size off something the evidence supports, or gather more evidence (design R9)");
        return value;
    }

    private static Object benefit(Object option, Object loss, GbNumber scale, int line) {
        Object benefit = get(option, "benefit"), recovers = get(option, "recovers");
        if (benefit != UNKNOWN) return benefit;
        if (recovers == UNKNOWN) return integer(0);
        GbNumber product = M.mul(loss, recovers, line);
        if (scale != null) product = M.mul(product, scale, line);
        return M.sub(integer(0), product, line);
    }

    private static Object winner(List<?> options, Object loss, GbNumber scale, int line) {
        Object name = "";
        GbNumber max = integer(-999999999999L);
        for (Object a : options) {
            GbNumber value = M.sub(benefit(a, loss, scale, line), get(a, "cost"), line + 3);
            if (M.lt(max, value, line + 4)) {
                name = get(a, "name");
                max = value;
            }
        }
        return name;
    }

    public static Map<String, Object> quantity(Object spec) {
        if (!(spec instanceof Map<?, ?>)) throw error(372, "decision.quantity expects a record");
        for (String f : List.of("parameter", "map", "model")) {
            if (get(spec, f) == UNKNOWN) throw error(376, "decision.quantity needs a " + f
                    + " -- `model` names the relationship being relied on, which is the thing a reader has to be able to argue with");
        }
        Object par = get(spec, "parameter");
        for (String f : List.of("estimate", "low", "high")) {
            if (get(par, f) == UNKNOWN) throw error(385, "decision.quantity: the parameter needs a " + f
                    + " -- a point estimate alone cannot say whether the model still applies across the range the evidence supports");
        }
        Object low = get(par, "low"), high = get(par, "high"), f = get(spec, "map"), model = get(spec, "model");
        if (M.lt(high, low, 391)) throw error(392, "decision.quantity: the parameter interval is inverted");
        Object broke = UNKNOWN, min = UNKNOWN, max = UNKNOWN;
        for (int k = 0; k <= 100; k++) {
            GbNumber v = point(low, high, k, 100, 404);
            Object q = apply(f, v);
            if (q == UNKNOWN) {
                if (broke == UNKNOWN) broke = v;
            } else {
                if (min == UNKNOWN || M.lt(q, min, 411)) min = q;
                if (max == UNKNOWN || M.lt(max, q, 414)) max = q;
            }
        }
        Object estimate = apply(f, M.n(get(par, "estimate"), 420));
        if (broke != UNKNOWN) return record("recommended", UNKNOWN, "model", model, "defined", false,
                "broke_at", broke, "point_estimate_would_say", estimate,
                "why", "the parameter interval reaches " + text(M.n(broke, 429).round(4))
                        + ", where this model is undefined, so there is no quantity to recommend. A point estimate would have answered "
                        + (estimate == UNKNOWN ? "nothing" : text(M.n(estimate, 424).round(2))) + " with a straight face",
                "parameter", par);
        if (estimate == UNKNOWN) throw error(436, "decision.quantity: the model is undefined at the estimate itself");
        GbNumber ps = integer(1), qs = integer(1);
        if (!eq(low, integer(0)) && !eq(high, integer(0))) {
            ps = M.abs(M.div(low, high, 441), 441);
            if (M.lt(ps, integer(1), 442)) ps = M.div(integer(1), ps, 443);
        }
        if (!eq(min, integer(0))) qs = M.abs(M.div(max, min, 448), 448);
        return record("recommended", estimate, "model", model, "defined", true, "low", min, "high", max,
                "parameter", par, "parameter_spread", ps, "quantity_spread", qs, "amplification", M.div(qs, ps, 454),
                "amplification_is", "how much this model magnifies the parameter's uncertainty into the answer's; 1 would be proportional");
    }

    @SuppressWarnings("unchecked")
    private static Object apply(Object map, GbNumber value) {
        if (map instanceof Function<?, ?> fn) return ((Function<GbNumber, ?>) fn).apply(value);
        if (map instanceof GbFunction fn) return fn.invoke(value);
        throw error(405, "expected a function");
    }

    private static GbNumber point(Object low, Object high, int k, int steps, int line) {
        return M.add(low, M.div(M.mul(M.sub(high, low, line), integer(k), line), integer(steps), line), line);
    }

    static Object get(Object map, String name) {
        return map instanceof Map<?, ?> m && m.containsKey(name) ? m.get(name) : UNKNOWN;
    }

    static String text(Object value) { return GbPrint.format(value); }
    static GbNumber integer(long n) { return GbNumber.integer(n); }
    static GbNumber binary(double n) { return GbNumber.inexact(n); }

    static boolean eq(Object a, Object b) {
        GbNumber x = Numbers.number(a), y = Numbers.number(b);
        return x != null && y != null ? x.compare(y) == GbNumber.Order.EQUAL : java.util.Objects.equals(a, b);
    }

    private static GbRuntimeException error(int line, String message) {
        return M.error(line, 13, message);
    }

    static final class Numbers {
        private final String source;

        Numbers(String source) { this.source = source; }

        GbRuntimeException error(int line, int col, String message) {
            return new GbRuntimeException(2000, message, source, line, col);
        }

        static GbNumber number(Object v) {
            if (v instanceof GbNumber n) return n;
            if (v instanceof Byte || v instanceof Short || v instanceof Integer || v instanceof Long)
                return integer(((Number) v).longValue());
            if (v instanceof BigDecimal n) return GbNumber.parse(n.toPlainString());
            if (v instanceof Number n) return binary(n.doubleValue());
            return null;
        }

        GbNumber n(Object v, int line) {
            GbNumber n = number(v);
            if (n == null) throw error(line, 9, "expected a number");
            return n;
        }

        double d(Object v, int line) { return n(v, line).doubleValue(); }

        boolean lt(Object a, Object b, int line) { return n(a, line).compare(n(b, line)) == GbNumber.Order.LESS; }
        boolean le(Object a, Object b, int line) { return lt(a, b, line) || eq(a, b); }
        GbNumber add(Object a, Object b, int line) { return op(a, b, ADD, line); }
        GbNumber sub(Object a, Object b, int line) { return op(a, b, SUBTRACT, line); }
        GbNumber mul(Object a, Object b, int line) { return op(a, b, MULTIPLY, line); }
        GbNumber abs(Object v, int line) { GbNumber x = n(v, line); return lt(x, integer(0), line) ? x.negate() : x; }

        GbNumber div(Object a, Object b, int line) {
            try { return n(a, line).divide(n(b, line)); }
            catch (ArithmeticException ex) { throw error(line, 9, ex.getMessage()); }
        }

        private GbNumber op(Object a, Object b, GbNumber.Operator op, int line) {
            GbNumber x = n(a, line), y = n(b, line);
            return x.calculate(op, y, code -> System.err.println("warning: this " + switch (op) {
                case ADD -> "sum"; case SUBTRACT -> "difference"; case MULTIPLY -> "product";
            } + " of two exact " + (x.kind() == GbNumber.Kind.INTEGER && y.kind() == GbNumber.Kind.INTEGER ? "integers" : "numbers")
                    + " does not fit a whole number the runtime can hold, so the answer is approximate from here on at "
                    + source + ":" + line + ":9 [" + code + "]"));
        }

        double mean(List<?> values, int line) {
            double sum = 0;
            for (Object x : values) sum += d(x, line);
            return sum / values.size();
        }

        double sd(List<?> values, int line) {
            double m = mean(values, line), sum = 0;
            for (Object x : values) {
                double delta = d(x, line) - m;
                sum += delta * delta;
            }
            return Math.sqrt(sum / (values.size() - 1));
        }
    }
}
