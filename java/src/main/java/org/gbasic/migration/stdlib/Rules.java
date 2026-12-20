package org.gbasic.migration.stdlib;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.IntConsumer;

import static org.gbasic.migration.runtime.GbPrint.Missing.NOTHING;
import static org.gbasic.migration.runtime.GbPrint.Missing.UNKNOWN;
import static org.gbasic.migration.stdlib.RulesData.*;

public final class Rules {
    private static final List<String> OPERATORS = List.of("+", "-", "*", "/", "neg", "=", "!=", "<", "<=", ">", ">=",
            "!>", "!<", "!>=", "!<=", "not", "and", "or", "in", "not in", "is unknown", "is nothing");
    private static final Set<String> UNARY = Set.of("neg", "not", "is unknown", "is nothing");
    private static final Map<String, String> NEGATES = Map.of("!=", "=", "!>", ">", "!<", "<", "!>=", ">=", "!<=", "<=");
    static final List<String> IF_FIELDS = List.of("cond", "then", "otherwise");
    private static final List<Map<String, Object>> REGISTRY = List.of(
            descriptor("min", 1, 32, "orderable", "the smaller of {args}"),
            descriptor("max", 1, 32, "orderable", "the greater of {args}"),
            descriptor("abs", 1, 1, "number", "the size of {args}"),
            descriptor("round", 1, 2, "number", "{args} rounded"));

    private Rules() {}

    public static int maxDepth() { return 100; }
    public static int maxNodes() { return 20000; }
    public static int maxCalls() { return 5000; }
    public static List<String> operators() { return OPERATORS; }
    public static List<Map<String, Object>> registry() { return REGISTRY; }
    static int arity(String op) { return UNARY.contains(op) ? 1 : 2; }
    static String negates(String op) { return NEGATES.get(op); }

    private static Map<String, Object> descriptor(String key, int least, int most, String kinds, String template) {
        return rec("key", key, "least", least, "most", most, "kinds", kinds, "template", template);
    }

    static Map<String, Object> registered(Object key) {
        for (var entry : REGISTRY) if (entry.get("key").equals(key)) return entry;
        return null;
    }

    public static Map<String, Object> val(Object value) { return rec("kind", "value", "value", value); }
    public static Map<String, Object> bind(Object name, Object declared) { return bind(name, declared, ""); }
    public static Map<String, Object> bind(Object name, Object declared, Object label) {
        return rec("kind", "binding", "name", name, "declared", declared, "label", "".equals(label) ? name : label);
    }
    public static Map<String, Object> targetOf(Object name) { return rec("kind", "target", "name", name); }
    public static Map<String, Object> opOf(Object op, Object args) { return rec("kind", "op", "op", op, "args", args); }
    public static Map<String, Object> ifOf(Object cond, Object a, Object b) {
        return rec("kind", "if", "cond", cond, "then", a, "otherwise", b);
    }
    public static Map<String, Object> callOf(Object fn, Object args) { return rec("kind", "call", "fn", fn, "args", args); }
    public static Map<String, Object> ruleOf(Object id, Object target, Object condition, Object replacement, Object meta) {
        return rec("id", id, "target", target, "condition", condition, "replacement", replacement, "meta", meta);
    }
    public static Object always() { return NOTHING; }
    public static Map<String, Object> stackOf(Object initial, Object rules) { return rec("initial", initial, "rules", rules); }

    record Item(Object expr, String rule, String target, String where) {}

    static List<Item> expressions(Object stack) {
        List<Item> items = new ArrayList<>();
        Object initial = has(stack, "initial") ? field(stack, "initial") : UNKNOWN;
        if (initial instanceof Map<?, ?>) for (String t : keys(initial)) items.add(new Item(lookup(initial, t), "", t, "initial"));
        if (has(stack, "rules") && field(stack, "rules") instanceof List<?> rules) {
            for (int i = 0; i < rules.size(); i++) {
                Object r = rules.get(i);
                String id = has(r, "id") ? str(field(r, "id")) : "rule " + i;
                String target = has(r, "target") ? str(field(r, "target")) : "";
                if (has(r, "condition") && field(r, "condition") != NOTHING) {
                    items.add(new Item(field(r, "condition"), id, target, "condition"));
                }
                if (has(r, "replacement")) items.add(new Item(field(r, "replacement"), id, target, "replacement"));
            }
        }
        return items;
    }

    static final class Refs {
        final Set<Object> bindings = new LinkedHashSet<>();
        final Set<Object> targets = new LinkedHashSet<>();
        final Set<Object> calls = new LinkedHashSet<>();

        Map<String, Object> data() {
            return rec("bindings", new ArrayList<>(bindings), "targets", new ArrayList<>(targets), "calls", new ArrayList<>(calls));
        }
    }

    private static void walkRefs(Object e, Refs refs, int depth) {
        if (depth > maxDepth() || !has(e, "kind")) return;
        switch (kind(e)) {
            case "binding" -> refs.bindings.add(field(e, "name"));
            case "target" -> refs.targets.add(field(e, "name"));
            case "if" -> IF_FIELDS.forEach(f -> walkRefs(field(e, f), refs, depth + 1));
            case "call", "op" -> {
                if (isKind(e, "call")) refs.calls.add(field(e, "fn"));
                if (has(e, "args") && field(e, "args") instanceof List<?> args) {
                    for (Object arg : args) walkRefs(arg, refs, depth + 1);
                }
            }
            default -> { }
        }
    }

    static Map<String, Refs> targetRefs(Object stack) {
        Map<String, Refs> refs = new LinkedHashMap<>();
        if (has(stack, "initial") && field(stack, "initial") instanceof Map<?, ?>) {
            for (String target : keys(field(stack, "initial"))) refs.put(target, new Refs());
        }
        if (!refs.isEmpty()) for (Item i : expressions(stack)) {
            if (refs.containsKey(i.target)) walkRefs(i.expr, refs.get(i.target), 0);
        }
        return refs;
    }

    private static Refs refsOf(Object expr) {
        var refs = new Refs();
        walkRefs(expr, refs, 0);
        return refs;
    }

    record Order(List<String> order, List<String> cycle) {
        boolean ok() { return cycle.isEmpty(); }
    }

    static Order order(Object stack, Map<String, Refs> refs) {
        Set<String> pending = new LinkedHashSet<>();
        if (has(stack, "initial") && field(stack, "initial") instanceof Map<?, ?>) pending.addAll(keys(field(stack, "initial")));
        List<String> ordered = new ArrayList<>();
        while (!pending.isEmpty()) {
            List<String> moved = new ArrayList<>();
            for (String t : pending) {
                if (refs.get(t).targets.stream().noneMatch(pending::contains)) moved.add(t);
            }
            if (moved.isEmpty()) break;
            ordered.addAll(moved);
            pending.removeAll(moved);
        }
        return new Order(ordered, List.copyOf(pending));
    }

    public static Map<String, Object> targetOrder(Object stack) {
        var order = order(stack, targetRefs(stack));
        return rec("ok", order.ok(), "order", order.order, "cycle", order.cycle);
    }

    static String shapeProblem(Object stack) {
        if (!(stack instanceof Map<?, ?>)) return "a rule stack must be a record, not " + type(stack);
        if (!(lookup(stack, "initial") instanceof Map<?, ?>)) return "a rule stack needs an `initial` record of target name to expression";
        if (!(lookup(stack, "rules") instanceof List<?> rules)) return "a rule stack needs a `rules` array; pass [] for a stack with no overrides";
        for (Object r : rules) {
            if (!(r instanceof Map<?, ?>)) return "every entry of `rules` must be a record, not " + type(r);
            if (!has(r, "target") || !has(r, "replacement")) return "every rule needs a target and a replacement";
            if (!has(r, "id")) return "every rule needs an id";
        }
        return "";
    }

    public static Map<String, Object> evaluate(Object stack, Object context) { return evaluate(stack, context, false); }
    public static Map<String, Object> evaluate(Object stack, Object context, boolean trace) {
        return evaluate(stack, context, trace, RulesHost::warn);
    }
    public static Map<String, Object> evaluate(Object stack, Object context, boolean trace, IntConsumer warning) {
        return new RulesEvaluation(context, trace, warning).authored(stack);
    }
    public static Map<String, Object> evaluateCompiled(Object compiled, Object context) { return evaluateCompiled(compiled, context, false); }
    public static Map<String, Object> evaluateCompiled(Object compiled, Object context, boolean trace) {
        return evaluateCompiled(compiled, context, trace, RulesHost::warn);
    }
    public static Map<String, Object> evaluateCompiled(Object compiled, Object context, boolean trace, IntConsumer warning) {
        return new RulesEvaluation(context, trace, warning).compiled(compiled);
    }

    public static Map<String, Object> condense(Object stack) {
        String bad = shapeProblem(stack);
        if (!bad.isEmpty()) return rec("expressions", Map.of(), "order", List.of(), "cyclic", false, "cycle", List.of(),
                "dependencies", Map.of(), "source", stack, "version", 1, "ok", false, "message", bad);
        var order = order(stack, targetRefs(stack));
        Object initial = field(stack, "initial");
        Map<String, Object> exprs = new LinkedHashMap<>(), deps = new LinkedHashMap<>();
        for (String t : keys(initial)) {
            Object e = lookup(initial, t);
            for (Object r : list(field(stack, "rules"))) if (t.equals(field(r, "target"))) {
                Object cond = field(r, "condition"), replacement = field(r, "replacement");
                e = cond == NOTHING ? replacement : ifOf(cond, replacement, e);
            }
            exprs.put(t, e);
            deps.put(t, refsOf(e).data());
        }
        return rec("expressions", exprs, "order", order.order, "cyclic", !order.ok(), "cycle", order.cycle,
                "dependencies", deps, "source", stack, "version", 1, "ok", true, "message", "");
    }

    public static Map<String, Object> expand(Object compiled, Object mode) {
        if ("source".equals(mode)) {
            if (!(compiled instanceof Map<?, ?>)) throw error("has: first argument must be a record");
            if (lookup(compiled, "source") instanceof Map<?, ?> source) return rec("ok", true, "claims_source", true, "stack", source);
            return rec("ok", false, "claims_source", false, "stack", NOTHING, "message",
                    "no retained source; ask for an equivalent expansion instead");
        }
        if ("equivalent".equals(mode)) {
            Map<String, Object> initial = new LinkedHashMap<>();
            List<Object> rules = new ArrayList<>();
            Object exprs = field(compiled, "expressions");
            for (String t : keys(exprs)) initial.put(t, peel(lookup(exprs, t), t, rules, 0));
            return rec("ok", true, "claims_source", false, "stack", stackOf(initial, rules), "message",
                    "equivalent, not original: clause order and wording are not recovered");
        }
        return rec("ok", false, "claims_source", false, "stack", NOTHING, "message", "mode must be source or equivalent");
    }

    private static Object peel(Object e, String t, List<Object> rules, int depth) {
        if (depth > maxDepth() || !isKind(e, "if")) return e;
        Object base = peel(field(e, "otherwise"), t, rules, depth + 1);
        rules.add(ruleOf("generated-" + t + "-" + rules.size(), t, field(e, "cond"), field(e, "then"), rec("generated", true)));
        return base;
    }

    public static Map<String, Object> dependencies(Object compiled) {
        Set<Object> bindings = new LinkedHashSet<>(), calls = new LinkedHashSet<>();
        Map<String, Object> declared = new LinkedHashMap<>(), targets = new LinkedHashMap<>();
        Object exprs = field(compiled, "expressions");
        for (String t : keys(exprs)) {
            var refs = refsOf(lookup(exprs, t));
            bindings.addAll(refs.bindings);
            calls.addAll(refs.calls);
            targets.put(t, new ArrayList<>(refs.targets));
        }
        for (Item item : expressions(field(compiled, "source"))) declaredOf(item.expr, declared, 0);
        return rec("bindings", new ArrayList<>(bindings), "declared", declared, "calls", new ArrayList<>(calls), "targets", targets);
    }

    private static void declaredOf(Object e, Map<String, Object> declared, int depth) {
        if (depth > maxDepth() || !has(e, "kind")) return;
        if (isKind(e, "binding")) declared.put(key(field(e, "name")), field(e, "declared"));
        else if (isKind(e, "if")) IF_FIELDS.forEach(f -> declaredOf(field(e, f), declared, depth + 1));
        else if (has(e, "args") && field(e, "args") instanceof List<?> args) {
            for (Object a : args) declaredOf(a, declared, depth + 1);
        }
    }

    public static Map<String, Object> validate(Object stack) { return RulesValidation.validate(stack); }

    public static String render(Object e) { return render(e, 0); }

    private static String render(Object e, int depth) {
        if (depth > maxDepth()) return "...";
        if (!has(e, "kind")) return "?";
        int child = depth + 1;
        return switch (kind(e)) {
            case "value" -> {
                Object v = lookup(e, "value");
                yield v instanceof List<?> a ? "[" + String.join(", ", a.stream().map(Rules::renderLiteral).toList()) + "]" : renderLiteral(v);
            }
            case "binding" -> str(field(e, "label"));
            case "target" -> str(field(e, "name"));
            case "call" -> str(field(e, "fn")) + "(" + String.join(", ", list(field(e, "args")).stream()
                    .map(a -> render(a, child)).toList()) + ")";
            case "if" -> "IF " + render(field(e, "cond"), child) + " THEN " + render(field(e, "then"), child)
                    + " ELSE " + render(field(e, "otherwise"), child);
            case "op" -> {
                String op = str(field(e, "op"));
                List<?> args = list(field(e, "args"));
                String a = render(at(args, 0), child);
                yield switch (op) {
                    case "neg" -> "-" + a;
                    case "not" -> "NOT " + a;
                    case "is unknown" -> a + " IS UNKNOWN";
                    case "is nothing" -> a + " IS NOTHING";
                    default -> "(" + a + " " + switch (op) {
                        case "and", "or", "in", "not in" -> op.toUpperCase(java.util.Locale.ROOT);
                        default -> op;
                    } + " " + render(at(args, 1), child) + ")";
                };
            }
            default -> "?";
        };
    }

    private static String renderLiteral(Object value) { return value instanceof String s ? "\"" + s + "\"" : str(value); }

    public static String renderStack(Object stack) {
        List<String> lines = new ArrayList<>();
        for (String t : order(stack, targetRefs(stack)).order) lines.add(t + " = " + render(lookup(field(stack, "initial"), t)));
        for (Object r : list(field(stack, "rules"))) {
            Object cond = field(r, "condition");
            lines.add((cond == NOTHING ? "ALWAYS" : "WHEN " + render(cond)) + " SET " + str(field(r, "target")) + " = "
                    + render(field(r, "replacement")) + "   [" + str(field(r, "id")) + "]");
        }
        return String.join("\n", lines);
    }

    public static Map<String, Object> explainDecision(Object result, Object target) {
        String t = key(target);
        if (!has(field(result, "targets"), t)) return explanationRefusal("no such target in this result: " + t);
        if (list(field(result, "trace")).isEmpty()) return explanationRefusal(
                "this result carries no trace; evaluate with want_trace set, because an explanation may not be reconstructed after the fact");
        List<String> lines = new ArrayList<>(), applied = new ArrayList<>();
        explain(result, t, lines, applied, new LinkedHashSet<>(), 0);
        return rec("ok", true, "lines", lines, "applied", applied, "state", field(lookup(field(result, "targets"), t), "state"),
                "message", String.join(" ", lines));
    }

    private static Map<String, Object> explanationRefusal(String message) {
        return rec("ok", false, "lines", List.of(), "applied", List.of(), "state", "", "message", message);
    }

    private static void explain(Object result, String target, List<String> lines, List<String> applied, Set<String> told, int depth) {
        if (depth > maxDepth() || !told.add(target)) return;
        Object reads = field(result, "reads"), targets = field(result, "targets");
        List<?> feeds = has(reads, target) ? list(lookup(reads, target)) : List.of();
        for (Object dep : feeds) if (!target.equals(dep)) explain(result, key(dep), lines, applied, told, depth + 1);
        var trace = list(field(result, "trace")).stream().filter(tr -> target.equals(field(tr, "target"))).toList();
        boolean touched = trace.stream().anyMatch(tr -> !baseTrace(tr));
        for (Object tr : trace) {
            String rule = str(field(tr, "rule")), state = str(field(tr, "state"));
            if (baseTrace(tr)) {
                if (touched) lines.add("The agreed " + target + " is " + switch (state) {
                    case "ok" -> str(field(tr, "value"));
                    case "absent" -> "not yet known";
                    default -> "undecidable";
                } + ".");
            } else if ("unconditional".equals(field(tr, "where"))) {
                lines.add("Rule " + rule + " applies unconditionally.");
                applied.add(rule);
            } else if (truth(field(tr, "applied"))) {
                lines.add("Rule " + rule + " applies.");
                applied.add(rule);
            } else {
                lines.add("Rule " + rule + switch (state) {
                    case "absent" -> " cannot be decided: a fact it needs is missing.";
                    case "error" -> " cannot be evaluated.";
                    default -> " does not apply.";
                });
            }
        }
        String value = say(lookup(targets, target));
        if (!feeds.isEmpty()) {
            List<String> parts = new ArrayList<>();
            for (Object dep : feeds) parts.add(str(dep) + " is " + say(lookup(targets, key(dep))));
            lines.add("With " + String.join(" and ", parts) + ", " + target + " is " + value + ".");
        } else lines.add((touched ? "So " : "The agreed ") + target + " is " + value + ".");
    }

    private static boolean baseTrace(Object tr) { return List.of("initial", "compiled").contains(field(tr, "where")); }

    private static String say(Object cell) {
        return switch (str(field(cell, "state"))) {
            case "ok" -> str(field(cell, "value"));
            case "absent" -> {
                var missing = list(field(cell, "missing"));
                yield missing.isEmpty() ? "not known" : "not yet known (waiting on " + String.join(", ", missing.stream()
                        .map(RulesData::str).toList()) + ")";
            }
            default -> "undecidable: " + str(field(cell, "message"));
        };
    }
}
