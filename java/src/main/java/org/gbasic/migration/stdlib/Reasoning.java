package org.gbasic.migration.stdlib;

import org.gbasic.migration.runtime.GbDateTime;
import org.gbasic.migration.runtime.GbDuration;
import org.gbasic.migration.runtime.GbNumber;
import org.gbasic.migration.runtime.GbPrint;
import org.gbasic.migration.runtime.Money;

import java.nio.charset.StandardCharsets;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.IntConsumer;

import static org.gbasic.migration.runtime.GbPrint.Missing.NOTHING;
import static org.gbasic.migration.runtime.GbPrint.Missing.UNKNOWN;

public final class Reasoning {
    private static final String[] FINDING = {"subject", "measure", "observation", "search", "null",
            "strength", "contributors", "provenance"};
    private static final String[] DECISION = {"objective", "alternatives", "recommendation", "expected_value",
            "authority_required", "sized_off", "finding", "provenance"};
    private static final String[] PROVENANCE = {"method", "rows", "parameters"};

    private Reasoning() {}

    public static List<String> nulls() {
        return List.of("siblings", "siblings_permuted");
    }

    public static List<String> comparisons() {
        return List.of("period_over_period", "versus_last_year");
    }

    public static List<String> confidenceKinds() {
        return List.of("confidence", "support", "assurance");
    }

    public static int compareConfidence(Object kindA, Object a, Object kindB, Object b) {
        for (Object kind : new Object[]{kindA, kindB}) {
            if (!confidenceKinds().contains(kind)) {
                throw error("reasoning: " + GbPrint.format(kind) + " is not a confidence kind -- "
                        + String.join(", ", confidenceKinds()));
            }
        }
        if (!kindA.equals(kindB)) {
            throw error("reasoning: cannot compare " + kindA + " with " + kindB
                    + " -- they answer different questions and share no scale."
                    + " `confidence` is how well a quantity is estimated,"
                    + " `support` how well a hypothesis accounts for the evidence,"
                    + " `assurance` how sure we are an action is right");
        }
        return switch (order(a, b)) {
            case GREATER -> 1;
            case LESS -> -1;
            default -> 0;
        };
    }

    public static Map<String, Object> finding(Object spec) {
        Map<?, ?> fields = expectRecord(spec, "finding");
        for (Object field : fields.keySet()) {
            String why = switch ((String) field) {
                case "materiality" -> "materiality is not a property of a Finding: it needs"
                        + " objectives, objectives belong to the decision layer, and"
                        + " putting it here forces `insight` to know the business's"
                        + " goals (design §4.6). Compute it in `decision`, from the Context";
                case "cause", "causes" -> "a Finding carries `associations`, never a cause. A"
                        + " hypothesis becomes an explanation only by passing a"
                        + " declared test whose result is recorded (design R3)";
                case "assurance" -> "`assurance` is the decision layer's -- how sure we are an"
                        + " action is right. A Finding carries `confidence` (design §4.5)";
                default -> "";
            };
            if (!why.isEmpty()) {
                throw error("reasoning.finding: " + why);
            }
        }
        require(fields, "finding", FINDING);
        Object search = get(fields, "search");
        Object cells = get(search, "cells");
        if (cells == UNKNOWN || switch (order(cells, 0)) {
            case LESS, EQUAL -> true;
            default -> false;
        }) {
            throw error("reasoning.finding: `search.cells` is required and must be"
                    + " above zero -- the significance threshold is a function of"
                    + " how wide the search was, so a finding that cannot state"
                    + " it cannot be judged (design R1)");
        }
        if (get(search, "width") == UNKNOWN) {
            throw error("reasoning.finding: `search.width` is required (design R1)");
        }
        Object kind = get(get(fields, "null"), "kind");
        if (kind == UNKNOWN || !nulls().contains(kind)) {
            throw error("reasoning.finding: the null must be declared and be one of "
                    + String.join(", ", nulls()) + " -- what counts as ordinary changes"
                    + " every answer downstream (design R8)");
        }
        var out = select(fields, FINDING);
        for (String field : List.of("period", "comparison", "associations", "hypotheses", "confidence",
                "shares_reportable", "shares_withheld_because")) {
            if (get(fields, field) != UNKNOWN) {
                out.put(field, get(fields, field));
            }
        }
        out.putIfAbsent("associations", List.of());
        out.putIfAbsent("hypotheses", List.of());
        return freezeRecord(out);
    }

    public static List<String> contextFields() {
        return List.of("objectives", "thresholds", "authority", "approval");
    }

    public static GbPrint.Missing checkContext(Object context, String who) {
        if (!(context instanceof Map<?, ?> fields)) {
            throw error(who + " expects a context record");
        }
        var known = contextFields();
        for (Object field : fields.keySet()) {
            if (!known.contains(field)) {
                throw error(who + ": a context has no field `" + field
                        + "`. It carries " + String.join(", ", known)
                        + " -- and an unrecognised name is refused rather than"
                        + " ignored, because a misspelled `thresholds` reports"
                        + " materiality `unknown`, which is exactly what an"
                        + " honestly undeclared threshold reports (design §5)");
            }
        }
        return NOTHING;
    }

    public static Map<String, Object> decision(Object spec) {
        Map<?, ?> fields = expectRecord(spec, "decision");
        for (Object field : fields.keySet()) {
            String why = switch ((String) field) {
                case "confidence" -> "`confidence` is the insight layer's -- how well a quantity"
                        + " is estimated. A Decision carries `assurance`: how sure"
                        + " we are the recommended action is right (design §4.5)";
                case "authorized", "permitted" -> "a Decision does not decide whether it is allowed. It states"
                        + " the authority it REQUIRES, and enforcement happens at"
                        + " the action -- a decision may freely recommend what it"
                        + " may not execute, and suppressing that hides the case a"
                        + " human most needs to see (design R6)";
                default -> "";
            };
            if (!why.isEmpty()) {
                throw error("reasoning.decision: " + why);
            }
        }
        require(fields, "decision", DECISION);
        Object f = get(fields, "finding");
        if (!(f instanceof Map<?, ?>) || get(f, "subject") == UNKNOWN || get(f, "measure") == UNKNOWN) {
            throw error("reasoning.decision: `finding` must name the finding this"
                    + " decision came from -- at minimum its subject and its"
                    + " measure. Pass the Finding itself, or a record carrying"
                    + " those two fields (design §9)");
        }
        Object sized = get(fields, "sized_off");
        Object quantity = get(sized, "quantity");
        Object established = get(sized, "established");
        if (quantity == UNKNOWN || established == UNKNOWN) {
            throw error("reasoning.decision: `sized_off` must name the quantity the"
                    + " decision was sized off and whether the finding established it (design R9)");
        }
        if (!equalsTrue(established)) {
            throw error("reasoning.decision: sized off " + GbPrint.format(quantity)
                    + ", which the finding did NOT establish -- a decision built"
                    + " on a quantity its own evidence declined to establish is"
                    + " the failure recipe 5 exists to prevent (design R9)");
        }
        return freezeRecord(fields);
    }

    public static Map<String, Object> hypothesis(Object spec) {
        Map<?, ?> fields = expectRecord(spec, "hypothesis");
        require(fields, "hypothesis", "name", "predicts");
        if (get(fields, "discriminator") == UNKNOWN) {
            throw error("reasoning.hypothesis needs a discriminator: the"
                    + " observation that would tell this apart from its"
                    + " rivals. A hypothesis nobody can imagine a test"
                    + " for is a story, and a story scores against a"
                    + " pattern just as well as an explanation does");
        }
        if (!(get(fields, "predicts") instanceof Map<?, ?>)) {
            throw error("reasoning.hypothesis: `predicts` must be a record of dimension -> value constraints");
        }
        var out = select(fields, "name", "predicts", "discriminator", "rationale");
        out.put("explains", false);
        return freezeRecord(out);
    }

    public static Map<String, Object> action(Object spec) {
        Map<?, ?> fields = expectRecord(spec, "action");
        require(fields, "action", "decision", "context", "rehearsal", "authority", "result", "provenance");
        Object d = get(fields, "decision");
        if (!(d instanceof Map<?, ?>) || get(d, "finding") == UNKNOWN) {
            throw error("reasoning.action: this decision does not name the finding it"
                    + " came from, so the action cannot either -- and an action"
                    + " that cannot say what it was about is pooled with"
                    + " actions about something else (design §9, R16)");
        }
        return freezeRecord(fields);
    }

    public static Map<String, Object> outcome(Object spec) {
        return outcome(spec, code -> {
            boolean integers = number(get(spec, "observed")).kind() == GbNumber.Kind.INTEGER
                    && number(get(spec, "holdout")).kind() == GbNumber.Kind.INTEGER;
            System.err.println("warning: this difference of two exact " + (integers ? "integers" : "numbers")
                    + " does not fit a whole number the runtime can hold, so the answer is approximate"
                    + " from here on at stdlib/reasoning.bas:406:46 [" + code + "]");
        });
    }

    public static Map<String, Object> outcome(Object spec, IntConsumer warning) {
        Map<?, ?> fields = expectRecord(spec, "outcome");
        for (String field : List.of("expected", "observed", "measured_at")) {
            if (get(fields, field) == UNKNOWN) {
                throw error("reasoning.outcome needs a " + field + " -- an outcome without a measurement is a memory");
            }
        }
        var out = select(fields, "expected", "observed", "measured_at", "met");
        out.put("controlled", false);
        out.put("effect", UNKNOWN);
        Object holdout = get(fields, "holdout");
        if (holdout != UNKNOWN) {
            out.put("holdout", holdout);
            out.put("controlled", true);
            out.put("effect", subtract(get(fields, "observed"), holdout, warning));
        }
        return freezeRecord(out);
    }

    public static Map<String, Object> asEvidence(Object act) {
        Object o = measured(act, "as_evidence",
                "this action has no measured outcome, so it is not evidence -- it is a memory. Measure it with"
                        + " automation.observe first (design R7)");
        if (!equalsTrue(get(o, "controlled"))) {
            throw error("reasoning.as_evidence: this outcome has no comparison, so it"
                    + " is not evidence that the action WORKED -- only that"
                    + " something happened next. An action is taken when a"
                    + " measure is extreme, and extremes revert on their own:"
                    + " measured at 52% apparent recovery for an intervention"
                    + " that did nothing at all. Supply a holdout, or read it"
                    + " with reasoning.as_observation and do not call it"
                    + " evidence (design R10)");
        }
        Object d = get(act, "decision");
        Object rec = get(d, "recommendation");
        var out = new LinkedHashMap<String, Object>();
        out.put("kind", "prior_action");
        out.put("decision", rec);
        out.put("about", about(d, rec));
        for (String field : List.of("expected", "observed", "holdout", "effect", "met")) {
            out.put(field, get(o, field));
        }
        out.put("controlled", true);
        return freezeRecord(out);
    }

    public static Map<String, Object> asObservation(Object act) {
        Object o = measured(act, "as_observation", "this action has no measured outcome (design R7)");
        Object d = get(act, "decision");
        Object rec = get(d, "recommendation");
        var out = new LinkedHashMap<String, Object>();
        out.put("kind", "prior_observation");
        out.put("uncontrolled", true);
        out.put("decision", rec);
        out.put("about", about(d, rec));
        for (String field : List.of("expected", "observed", "met")) {
            out.put(field, get(o, field));
        }
        out.put("caveat", "no comparison, so this is what happened next and not the effect of acting");
        return freezeRecord(out);
    }

    public static Map<String, Object> provenance(Object spec) {
        Map<?, ?> fields = expectRecord(spec, "provenance");
        require(fields, "provenance", PROVENANCE);
        var out = select(fields, PROVENANCE);
        Object assumptions = get(fields, "assumptions");
        out.put("assumptions", assumptions == UNKNOWN ? List.of() : assumptions);
        if (get(fields, "as_of") != UNKNOWN) {
            out.put("as_of", get(fields, "as_of"));
        }
        return freezeRecord(out);
    }

    public static List<String> provenanceComplete(Object f) {
        Object p = get(f, "provenance");
        if (p == UNKNOWN) {
            return List.of("provenance");
        }
        List<String> missing = new ArrayList<>();
        for (String field : PROVENANCE) {
            if (get(p, field) == UNKNOWN) {
                missing.add("provenance." + field);
            }
        }
        for (String field : List.of("search", "null", "observation", "measure")) {
            if (get(f, field) == UNKNOWN) {
                missing.add(field);
            }
        }
        return List.copyOf(missing);
    }

    private static Object measured(Object act, String name, String notMeasured) {
        if (!(act instanceof Map<?, ?>) || get(act, "decision") == UNKNOWN) {
            throw error("reasoning." + name + " expects an Action");
        }
        Object out = get(act, "outcome");
        if (out == UNKNOWN) {
            throw error("reasoning." + name + ": " + notMeasured);
        }
        return out;
    }

    private static Object about(Object d, Object rec) {
        var out = new LinkedHashMap<String, Object>();
        out.put("measure", get(get(d, "finding"), "measure"));
        out.put("intervention", rec);
        return out;
    }

    private static Map<?, ?> expectRecord(Object spec, String name) {
        if (spec instanceof Map<?, ?> fields) {
            return fields;
        }
        throw error("reasoning." + name + " expects a record");
    }

    private static void require(Map<?, ?> fields, String name, String... required) {
        for (String field : required) {
            if (get(fields, field) == UNKNOWN) {
                throw error("reasoning." + name + " needs a " + field);
            }
        }
    }

    private static LinkedHashMap<String, Object> select(Map<?, ?> fields, String... keys) {
        var out = new LinkedHashMap<String, Object>();
        for (String key : keys) {
            out.put(key, get(fields, key));
        }
        return out;
    }

    private static Object get(Object record, String key) {
        if (record instanceof Map<?, ?> fields) {
            return fields.containsKey(key) ? fields.get(key) : UNKNOWN;
        }
        if (record instanceof List<?>) {
            throw error("indexing an array expected number but got string");
        }
        throw error("indexing expected array or record but got " + kind(record)
                + (record instanceof String ? "; use mid for part of a string" : ""));
    }

    private static Map<String, Object> freezeRecord(Map<?, ?> fields) {
        var out = new LinkedHashMap<String, Object>();
        fields.forEach((key, value) -> out.put((String) key, freeze(value)));
        return Collections.unmodifiableMap(out);
    }

    private static Object freeze(Object value) {
        if (value instanceof Map<?, ?> record) return freezeRecord(record);
        if (value instanceof List<?> list) return list.stream().map(Reasoning::freeze).toList();
        return value;
    }

    private static String kind(Object value) {
        if (value == UNKNOWN) return "unknown";
        if (value == NOTHING) return "nothing";
        if (value instanceof Map<?, ?>) return "record";
        if (value instanceof List<?>) return "array";
        if (value instanceof Boolean) return "boolean";
        if (value instanceof String) return "string";
        if (value instanceof Money) return "money";
        if (value instanceof GbDateTime) return "datetime";
        if (value instanceof GbDuration) return "duration";
        if (number(value) != null) return "number";
        return "value";
    }

    private static IllegalArgumentException error(String message) {
        return new IllegalArgumentException(message);
    }

    private static GbNumber number(Object value) {
        if (value instanceof GbNumber n) return n;
        if (value instanceof Integer n) return GbNumber.integer(n);
        if (value instanceof Long n) return GbNumber.integer(n);
        if (value instanceof Double n) return GbNumber.inexact(n);
        return null;
    }

    private static boolean equalsTrue(Object value) {
        if (value == UNKNOWN) throw error("unknown cannot be used as a condition");
        if (value instanceof GbDateTime) throw error("date/time comparison requires date/time values");
        if (Boolean.TRUE.equals(value)) return true;
        if (value instanceof Money) throw error("money comparison requires money values");
        GbNumber n = number(value);
        return n != null && n.doubleValue() == 1;
    }

    private static GbNumber.Order order(Object a, Object b) {
        if (a == UNKNOWN || b == UNKNOWN) throw error("unknown cannot be used as a condition");
        if (a instanceof GbDateTime || b instanceof GbDateTime) {
            if (a instanceof GbDateTime x && b instanceof GbDateTime y) {
                if (x.timeOnly() != y.timeOnly()) return sign(Boolean.compare(x.timeOnly(), y.timeOnly()));
                int cmp = x.timeOnly() ? x.value().toLocalTime().compareTo(y.value().toLocalTime())
                        : x.value().compareTo(y.value());
                return sign(cmp == 0 ? x.precision().compareTo(y.precision()) : cmp);
            }
            throw error("date/time comparison requires date/time values");
        }
        if (a instanceof GbDuration || b instanceof GbDuration) {
            if (a instanceof GbDuration x && b instanceof GbDuration y) {
                if (months(x) != 0 || months(y) != 0) {
                    throw error("a month has no fixed length; compare exact durations or use dates.between");
                }
                return sign(Long.compare(seconds(x), seconds(y)));
            }
            throw error("duration comparison requires duration values");
        }
        if (a instanceof Money || b instanceof Money) {
            if (a instanceof Money x && b instanceof Money y) return sign(x.compareTo(y));
            throw error("money comparison requires money values");
        }
        if (a instanceof List<?> || b instanceof List<?>) throw error("arrays support only = and !=");
        if (a instanceof Map<?, ?> || b instanceof Map<?, ?>) throw error("records support only = and !=");
        if (a == NOTHING || b == NOTHING) throw error("unknown and nothing support only = and !=");
        if (a instanceof String x && b instanceof String y) {
            return sign(Arrays.compareUnsigned(x.getBytes(StandardCharsets.UTF_8), y.getBytes(StandardCharsets.UTF_8)));
        }
        if (a instanceof String || b instanceof String) {
            throw error("a string and a " + kind(a instanceof String ? b : a)
                    + " have no order; = and != answer, the ordering operators do not");
        }
        GbNumber x = a instanceof Boolean v ? GbNumber.inexact(v ? 1 : 0) : number(a);
        GbNumber y = b instanceof Boolean v ? GbNumber.inexact(v ? 1 : 0) : number(b);
        if (x == null || y == null) throw error("values have no order");
        if (a instanceof Boolean || b instanceof Boolean) {
            return GbNumber.inexact(x.doubleValue()).compare(GbNumber.inexact(y.doubleValue()));
        }
        return x.compare(y);
    }

    private static GbNumber.Order sign(int cmp) {
        return cmp < 0 ? GbNumber.Order.LESS : cmp > 0 ? GbNumber.Order.GREATER : GbNumber.Order.EQUAL;
    }

    private static long months(GbDuration d) {
        return 12L * d.years() + d.months();
    }

    private static long seconds(GbDuration d) {
        return 604800L * d.weeks() + 86400L * d.days() + 3600L * d.hours() + 60L * d.minutes() + d.seconds();
    }

    private static GbDuration duration(long months, long seconds) {
        return new GbDuration((int) (months / 12), (int) (months % 12), 0, (int) (seconds / 86400),
                (int) (seconds % 86400 / 3600), (int) (seconds % 3600 / 60), (int) (seconds % 60));
    }

    private static Object subtract(Object a, Object b, IntConsumer warning) {
        if (a instanceof GbDateTime x && b instanceof GbDateTime y) {
            if (x.timeOnly() || y.timeOnly()) throw error("a time-only value has no epoch");
            return duration(0, ChronoUnit.SECONDS.between(y.value(), x.value()));
        }
        if (a instanceof GbDateTime x && b instanceof GbDuration y) {
            return x.plus(new GbDuration(-y.years(), -y.months(), -y.weeks(), -y.days(),
                    -y.hours(), -y.minutes(), -y.seconds()));
        }
        if (a instanceof GbDuration x && b instanceof GbDuration y) {
            return duration(months(x) - months(y), seconds(x) - seconds(y));
        }
        if (a instanceof Money x && b instanceof Money y) {
            return x.subtract(y);
        }
        if (a instanceof Money || b instanceof Money) {
            Money money = a instanceof Money x ? x : (Money) b;
            Object other = a instanceof Money ? b : a;
            if (number(other) != null) {
                throw error("cannot use '-' between money and a plain number; money needs a currency -- write {"
                        + money.currency().code() + "}\"0.00\" rather than 0");
            }
            throw error("cannot use '-' between money and " + kind(other));
        }
        if (a == UNKNOWN || b == UNKNOWN) throw error("unknown cannot be used in arithmetic");
        GbNumber x = number(a);
        GbNumber y = number(b);
        if (x == null || y == null) throw error("arithmetic operator '-' expected number but got " + kind(x == null ? a : b));
        return x.calculate(GbNumber.Operator.SUBTRACT, y, warning);
    }
}
