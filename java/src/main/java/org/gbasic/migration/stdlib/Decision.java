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
import org.gbasic.migration.runtime.GbWarnings;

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
        if (!(evidences instanceof List<?> es)) throw M.error(50, 13, "decision.calibrate expects an array of evidence");
        int n = es.size();
        if (n < 2) throw M.error(54, 13, "decision.calibrate: " + n + " observation is not a calibration -- an interval needs"
                + " at least two, and a single measurement offers no way to tell a real effect from the one time it happened to work");
        List<Object> effects = new ArrayList<>();
        Object about = UNKNOWN;
        for (int i = 0; i < n; i++) {
            Object e = es.get(i);
            String label = "decision.calibrate: item " + (i + 1);
            if (e instanceof Map<?, ?> && get(e, "kind") == UNKNOWN)
                throw M.error(1003, 62, 13, "unknown cannot be used as a condition");
            if (!(e instanceof Map<?, ?>) || !"prior_action".equals(get(e, "kind")))
                throw M.error(63, 17, label + " is not evidence from reasoning.as_evidence");
            if (get(e, "controlled") == UNKNOWN)
                throw M.error(1003, 66, 13, "unknown cannot be used as a condition");
            if (!Boolean.TRUE.equals(get(e, "controlled"))) throw M.error(67, 17, label
                    + " is not controlled -- calibrating from what merely happened next reproduces the regression it measured (R10)");
            Object effect = get(e, "effect");
            if (effect == UNKNOWN) throw M.error(72, 17, label + " has no measured effect");
            effects.add(effect);
            Object a = get(e, "about");
            if (!(a instanceof Map<?, ?>) || get(a, "measure") == UNKNOWN) throw M.error(88, 17, label
                    + " does not say what it was about, so nothing can tell whether it belongs in this pool (design R16)");
            if (i == 0) about = a;
            if (!eq(get(a, "measure"), get(about, "measure"))) throw M.error(96, 17, label + " measures "
                    + text(get(a, "measure")) + " and item 1 measures " + text(get(about, "measure"))
                    + " -- these are not observations of one quantity, and their average is not an estimate of anything (design R16)");
            if (!eq(get(a, "intervention"), get(about, "intervention"))) throw M.error(103, 17, label + " is about "
                    + text(get(a, "intervention")) + " and item 1 about " + text(get(about, "intervention"))
                    + " -- calibrating one intervention from another's outcomes answers a question nobody asked, confidently (design R16)");
        }
        for (int i = 0; i < effects.size(); i++) {
            Object effect = effects.get(i);
            if (Numbers.number(effect) == null)
                throw M.error(1003, 110, 9, "mean expects a numeric array; element " + i
                        + " is a " + Numbers.kind(effect));
        }
        double mean = M.mean(effects, 110), sd = M.sd(effects, 111), se = sd / Math.sqrt(n);
        double critical = M.d(Stats.tQuantile(0.975, n - 1), 115);
        return record("n", integer(n), "estimate", binary(mean), "sd", binary(sd), "standard_error", binary(se),
                "low", binary(mean - critical * se), "high", binary(mean + critical * se), "level", GbNumber.parse("0.95"),
                "about", about, "from", "controlled outcomes");
    }

    public static Map<String, Object> evaluate(Object finding, Object context, Object alternatives, Object spec) {
        Object observation = get(finding, "observation");
        if (!(finding instanceof Map<?, ?>) || observation == UNKNOWN) throw M.error(129, 13, "decision.evaluate expects a Finding");
        Reasoning.checkContext(context, "decision.evaluate");
        if (!(alternatives instanceof List<?> options) || options.isEmpty())
            throw M.error(133, 13, "decision.evaluate expects a non-empty array of alternatives");
        if (!(spec instanceof Map<?, ?>)) throw M.error(136, 13, "decision.evaluate expects a spec record");
        Object authority = get(context, "authority"), limit = get(authority, "spend_limit");
        if (authority == UNKNOWN || limit == UNKNOWN) throw M.error(140, 13, "decision.evaluate: the context needs an authority with a"
                + " spend_limit -- an unset authority means NOTHING may execute, and leaving it out would silently mean the opposite (design §7)");

        boolean recovery = options.stream().anyMatch(a -> get(a, "recovers") != UNKNOWN);
        Object sizing = get(spec, "sizing");
        Object loss = integer(0);
        String quantity = "none";
        if (recovery) {
            if (sizing == UNKNOWN) throw M.error(158, 17, "decision.evaluate: an alternative sized by `recovers` needs a declared"
                    + " `sizing` -- one of " + String.join(", ", sizings())
                    + ". They are different numbers and pick opposite actions (design R9)");
            if (!sizings().contains(sizing)) throw M.error(164, 17, "decision.evaluate: sizing must be one of "
                    + String.join(", ", sizings()) + " (got " + text(sizing) + ")");
            quantity = (String) sizing;
            loss = size(finding, quantity);
        }
        List<Map<String, Object>> scored = new ArrayList<>();
        Map<String, Object> best = null;
        for (int i = 0; i < options.size(); i++) {
            Object a = options.get(i), name = get(a, "name"), cost = get(a, "cost");
            if (name == UNKNOWN || cost == UNKNOWN) throw M.error(183, 17, "decision.evaluate: alternative " + (i + 1) + " needs a name and a cost");
            Object benefit = benefit(a, loss, null, 190);
            Object value = M.sub(benefit, cost, 194);
            var row = record("name", name, "cost", cost, "benefit", benefit, "expected_value", value,
                    "within_authority", M.le(cost, limit, 195));
            scored.add(row);
            if (best == null || M.lt(best.get("expected_value"), value, 200)) best = row;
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
                if (low == UNKNOWN || high == UNKNOWN) throw M.error(233, 21, "decision.evaluate: a calibration needs low and high");
                if (eq(base, integer(0))) throw M.error(237, 21,
                        "decision.evaluate: the calibrated estimate is zero, so it cannot scale an assumed recovery");
                from = "the calibrated interval, from " + text(get(calibration, "n")) + " controlled outcomes";
                GbNumber lo = M.div(low, base, 242, 35), hi = M.div(high, base, 242, 55);
                range = List.of(M.lt(integer(1), lo, 243) ? integer(1) : lo,
                        M.lt(hi, integer(1), 246) ? integer(1) : hi);
            }
            if (range == UNKNOWN) throw M.error(251, 17, "decision.evaluate: an alternative sized by `recovers` needs a"
                    + " `sensitivity_range` to be assured over. A recommendation with no sensitivity is the"
                    + " \"Option A is best\" output this layer exists to improve on");
            if (!(range instanceof List<?> rng) || rng.size() != 2 || M.lt(integer(1), rng.get(0), 264, 42)
                    || M.lt(rng.get(1), integer(1), 264, 56)) throw M.error(265, 17, "decision.evaluate: sensitivity_range must be [lo, hi]"
                    + " with lo <= 1 <= hi -- it scales the assumed recoveries, so a range excluding 1 never visits the"
                    + " assumption the recommendation was made under");
            Sweep swept = sweepRecovery(options, loss, rng, recommendation);
            assurance = swept.held();
            sensitivities = swept.sensitivities();
            assuranceIs = record("definition", "the share of the swept range of the recovery assumption over which the recommendation does not change",
                    "swept", "the recovery assumption, as a multiplier on the assumed recovery of every alternative",
                    "over", rng, "from", from, "steps", integer(21),
                    "held_fixed", List.of("the sized-off quantity (" + quantity + " = " + text(loss) + ")",
                            "the cost of every alternative", "the set of alternatives considered"),
                    "is_not", "not a probability that the recommendation is right, and not a statement about anything held fixed above");
            Object nominal = swept.atNominal();
            if (!eq(nominal, recommendation)) throw M.error(305, 17, "decision.evaluate: the sensitivity sweep disagrees with"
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
        if (!established) throw M.error(170, 17, "decision.evaluate: sized off the " + sizing + ", which"
                + " this finding did not establish -- " + text(why)
                + ". Size off something the evidence supports, or gather more evidence (design R9)");
        return value;
    }

    private static Object benefit(Object option, Object loss, GbNumber scale, int line) {
        Object benefit = get(option, "benefit"), recovers = get(option, "recovers");
        if (benefit != UNKNOWN) return benefit;
        if (recovers == UNKNOWN) return integer(0);
        int offset = line == 543 ? 4 : 0;
        GbNumber product = M.mul(loss, recovers, line, 40 + offset);
        if (scale != null) product = M.mul(product, scale, line, 56 + offset);
        return M.sub(integer(0), product, line, 33 + offset);
    }

    public record Sweep(GbNumber held, List<Map<String, Object>> sensitivities, Object atNominal) {}

    public static Sweep sweepRecovery(List<?> options, Object loss, List<?> range, Object chosen) {
        Object low = range.get(0), high = range.get(1), previous = "";
        int held = 0;
        List<Map<String, Object>> sensitivities = new ArrayList<>();
        for (int k = 0; k <= 20; k++) {
            GbNumber r = point(low, high, k, 20, 534);
            Object w = winner(options, loss, r, 543);
            if (eq(w, chosen)) held++;
            if (!eq(previous, "") && !eq(w, previous)) sensitivities.add(record("at", r.round(4), "from", previous, "to", w));
            previous = w;
        }
        return new Sweep(binary(held / 21.0), sensitivities, winner(options, loss, integer(1), 574));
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
        if (!(spec instanceof Map<?, ?>)) throw M.error(372, 13, "decision.quantity expects a record");
        for (String f : List.of("parameter", "map", "model")) {
            if (get(spec, f) == UNKNOWN) throw M.error(376, 17, "decision.quantity needs a " + f
                    + " -- `model` names the relationship being relied on, which is the thing a reader has to be able to argue with");
        }
        Object par = get(spec, "parameter");
        for (String f : List.of("estimate", "low", "high")) {
            if (get(par, f) == UNKNOWN) throw M.error(385, 17, "decision.quantity: the parameter needs a " + f
                    + " -- a point estimate alone cannot say whether the model still applies across the range the evidence supports");
        }
        Object low = get(par, "low"), high = get(par, "high"), f = get(spec, "map"), model = get(spec, "model");
        if (M.lt(high, low, 391)) throw M.error(392, 13, "decision.quantity: the parameter interval is inverted");
        Object broke = UNKNOWN, min = UNKNOWN, max = UNKNOWN;
        for (int k = 0; k <= 100; k++) {
            GbNumber v = point(low, high, k, 100, 404);
            Object q = apply(f, v, 405);
            if (q == UNKNOWN) {
                if (broke == UNKNOWN) broke = v;
            } else {
                if (min == UNKNOWN || M.lt(q, min, 411)) min = q;
                if (max == UNKNOWN || M.lt(max, q, 414)) max = q;
            }
        }
        Object estimate = apply(f, get(par, "estimate"), 420);
        if (broke != UNKNOWN) return record("recommended", UNKNOWN, "model", model, "defined", false,
                "broke_at", broke, "point_estimate_would_say", estimate,
                "why", "the parameter interval reaches " + text(M.n(broke, 429).round(4))
                        + ", where this model is undefined, so there is no quantity to recommend. A point estimate would have answered "
                        + (estimate == UNKNOWN ? "nothing" : text(M.round(estimate, 2, 424, 17))) + " with a straight face",
                "parameter", par);
        if (estimate == UNKNOWN) throw M.error(436, 13, "decision.quantity: the model is undefined at the estimate itself");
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
    private static Object apply(Object map, Object value, int line) {
        if (map instanceof GbFunction fn) {
            try {
                return fn.invoke(value);
            } catch (GbRuntimeException e) {
                if (e.source().isEmpty()) throw e;
                throw e.addFrame(new GbRuntimeException.Frame(fn.name().function(), fn.name().library(),
                                e.source(), e.line(), e.column()))
                        .addFrame(new GbRuntimeException.Frame("quantity", "decision", "stdlib/decision.bas", line, 13));
            }
        }
        if (map instanceof Function<?, ?> fn) return ((Function<GbNumber, ?>) fn).apply(M.n(value, line));
        throw M.error(1003, 405, 13, "undefined function: f -- no function, library function or builtin of that name is in scope"
                + " at this call (has_builtin(\"f\") asks without raising)");
    }

    private static GbNumber point(Object low, Object high, int k, int steps, int line) {
        boolean quantity = line == 404;
        var span = M.sub(high, low, line, quantity ? 43 : 30);
        var scaled = M.mul(span, integer(k), line, quantity ? 57 : 36);
        return M.add(low, M.div(scaled, integer(steps), line, quantity ? 61 : 40), line, quantity ? 28 : 24);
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

    static final class Numbers {
        private final String source;

        Numbers(String source) { this.source = source; }

        GbRuntimeException error(int line, int col, String message) {
            return error(2000, line, col, message);
        }

        GbRuntimeException error(int code, int line, int col, String message) {
            return new GbRuntimeException(code, message, source, line, col);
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
            if (n == null) throw error(1003, line, column(line), "expected a number");
            return n;
        }

        double d(Object v, int line) { return n(v, line).doubleValue(); }

        boolean lt(Object a, Object b, int line) { return lt(a, b, line, column(line)); }
        boolean lt(Object a, Object b, int line, int column) {
            try {
                return order(a, b) == GbNumber.Order.LESS;
            } catch (IllegalArgumentException ex) {
                throw error(1003, line, column, ex.getMessage());
            }
        }
        static GbNumber.Order order(Object a, Object b) {
            if (a instanceof List<?> || b instanceof List<?>) throw new IllegalArgumentException("arrays support only = and !=");
            if (a instanceof Map<?, ?> || b instanceof Map<?, ?>) throw new IllegalArgumentException("records support only = and !=");
            if (a instanceof GbFunction || b instanceof GbFunction) throw new IllegalArgumentException("functions support only = and !=");
            if (a instanceof GbPrint.Missing || b instanceof GbPrint.Missing)
                throw new IllegalArgumentException("unknown and nothing support only = and !=");
            if (a instanceof String x && b instanceof String y) {
                int cmp = x.compareTo(y);
                return cmp < 0 ? GbNumber.Order.LESS : cmp == 0 ? GbNumber.Order.EQUAL : GbNumber.Order.GREATER;
            }
            GbNumber x = a instanceof Boolean v ? binary(v ? 1 : 0) : number(a);
            GbNumber y = b instanceof Boolean v ? binary(v ? 1 : 0) : number(b);
            if (x != null && y != null) return x.compare(y);
            var pair = a instanceof String || b instanceof String ? "a string and a " + kind(a instanceof String ? b : a)
                    : "a " + kind(a) + " and a " + kind(b);
            throw new IllegalArgumentException(pair + " have no order; = and != answer, the ordering operators do not");
        }
        static String kind(Object value) {
            return value instanceof Map<?, ?> ? "record" : value instanceof List<?> ? "array"
                    : value instanceof String ? "string" : value instanceof Boolean ? "boolean"
                    : value instanceof GbFunction ? "function" : number(value) != null ? "number" : "nothing";
        }
        boolean le(Object a, Object b, int line) { return lt(a, b, line) || eq(a, b); }
        GbNumber add(Object a, Object b, int line) { return add(a, b, line, column(line)); }
        Object sum(Object a, Object b, int line) {
            if (a instanceof String || b instanceof String) return text(a) + text(b);
            return add(a, b, line);
        }
        GbNumber sub(Object a, Object b, int line) { return sub(a, b, line, column(line)); }
        GbNumber mul(Object a, Object b, int line) { return mul(a, b, line, column(line)); }
        GbNumber add(Object a, Object b, int line, int col) { return op(a, b, ADD, line, col); }
        GbNumber sub(Object a, Object b, int line, int col) { return op(a, b, SUBTRACT, line, col); }
        GbNumber mul(Object a, Object b, int line, int col) { return op(a, b, MULTIPLY, line, col); }
        GbNumber abs(Object v, int line) {
            GbNumber x = n(v, line);
            if (x.kind() == GbNumber.Kind.INEXACT) return binary(Math.abs(x.doubleValue()));
            return lt(x, integer(0), line) ? x.negate() : x;
        }

        GbNumber round(Object value, int places, int line, int col) {
            GbNumber n = number(value);
            if (n == null) throw error(1003, line, col, "round expects a number");
            return n.round(places);
        }

        GbNumber div(Object a, Object b, int line) {
            return div(a, b, line, column(line));
        }

        GbNumber div(Object a, Object b, int line, int col) {
            try { return operand(a, b, "/", line, col).divide(operand(b, a, "/", line, col)); }
            catch (ArithmeticException ex) { throw error(1002, line, col, ex.getMessage()); }
        }

        private GbNumber operand(Object value, Object other, String op, int line, int col) {
            if (value == UNKNOWN || other == UNKNOWN)
                throw error(1003, line, col, "unknown cannot be used in arithmetic");
            GbNumber n = number(value);
            if (n != null) return n;
            throw error(1003, line, col, "arithmetic operator '" + op + "' expected number but got " + kind(value));
        }

        private GbNumber op(Object a, Object b, GbNumber.Operator op, int line, int col) {
            String symbol = switch (op) { case ADD -> "+"; case SUBTRACT -> "-"; case MULTIPLY -> "*"; };
            GbNumber x = operand(a, b, symbol, line, col), y = operand(b, a, symbol, line, col);
            return x.calculate(op, y, code -> GbWarnings.exactnessOverflow(source, line, col, code, op, x, y));
        }

        private int column(int line) {
            if (source.equals("stdlib/decision.bas")) {
                return switch (line) {
                    case 110, 111, 115, 420 -> 9;
                    case 194 -> 54;
                    case 195 -> 58;
                    case 200, 391 -> 23;
                    case 243, 442 -> 27;
                    case 246 -> 27;
                    case 411, 414 -> 42;
                    case 429 -> 62;
                    case 441 -> 41;
                    case 443 -> 32;
                    case 448 -> 33;
                    case 454 -> 41;
                    case 476 -> 73;
                    case 546 -> 30;
                    case 547 -> 23;
                    case 577 -> 26;
                    case 578 -> 19;
                    default -> throw new IllegalArgumentException("No decision source position for line " + line);
                };
            }
            return switch (line) {
                case 121 -> 46;
                case 123, 124, 310, 381, 888, 900, 901, 985, 1050, 1051 -> 9;
                case 129 -> 37;
                case 130 -> 35;
                case 1004 -> 36;
                case 132 -> 25;
                case 154 -> 45;
                case 219, 230 -> 12;
                case 233, 446, 467 -> 27;
                case 234 -> 18;
                case 276 -> 26;
                case 362, 365 -> 18;
                case 454 -> 34;
                case 506 -> 23;
                case 766 -> 47;
                case 772, 780 -> 59;
                case 775 -> 45;
                case 799, 1027 -> 31;
                case 820 -> 30;
                case 821 -> 30;
                case 822 -> 24;
                case 823 -> 15;
                case 912, 913 -> 19;
                case 999, 1001 -> 33;
                case 1010 -> 31;
                case 1072 -> 52;
                default -> throw new IllegalArgumentException("No insight source position for line " + line);
            };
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
