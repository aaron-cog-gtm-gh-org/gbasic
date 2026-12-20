package org.gbasic.migration.stdlib;

import java.time.DateTimeException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.function.IntConsumer;
import java.util.function.Supplier;

import static org.gbasic.migration.runtime.GbPrint.Missing.NOTHING;
import static org.gbasic.migration.runtime.GbPrint.Missing.UNKNOWN;
import static org.gbasic.migration.stdlib.RulesData.*;

final class RulesEvaluation {
    private record Cell(String state, Object value, String absence, List<?> missing, String message, String where) {
        Map<String, Object> data() {
            return rec("state", state, "value", value, "absence", absence, "missing", missing, "message", message, "where", where);
        }
        boolean ok() { return state.equals("ok"); }
        boolean failed() { return state.equals("error"); }
    }

    private final Object context;
    private final boolean trace;
    private final IntConsumer warning;
    private final Map<String, Cell> cells = new LinkedHashMap<>();
    private final Map<String, Object> reads = new LinkedHashMap<>();
    private final List<String> unresolved = new ArrayList<>();
    private final LinkedHashSet<Object> waiting = new LinkedHashSet<>();
    private final List<Object> errors = new ArrayList<>(), traces = new ArrayList<>();
    private boolean cyclic;

    RulesEvaluation(Object context, boolean trace, IntConsumer warning) {
        this.context = context;
        this.trace = trace;
        this.warning = warning;
    }

    private static Cell ok(Object v) { return new Cell("ok", v, "", List.of(), "", ""); }
    private static Cell missing(String kind, List<?> names) { return new Cell("absent", UNKNOWN, kind, names, "", ""); }
    private static Cell fail(String message, String where) { return new Cell("error", UNKNOWN, "", List.of(), message, where); }
    private static Cell merge(Cell a, Cell b) {
        var names = new LinkedHashSet<Object>(a.missing);
        names.addAll(b.missing);
        return missing(a.absence.equals("unknown") || b.absence.equals("unknown") ? "unknown" : "nothing", new ArrayList<>(names));
    }

    private Map<String, Object> result() {
        Map<String, Object> targets = new LinkedHashMap<>();
        cells.forEach((t, cell) -> targets.put(t, cell.data()));
        // st[0] assignments detach inside _eval; the caller's counters stay zero (stdlib/rules.bas:359-368,935-936).
        return rec("ok", !cyclic && errors.isEmpty(), "targets", targets, "reads", reads, "unresolved", unresolved, "errors", errors,
                "waiting", new ArrayList<>(waiting), "trace", traces, "nodes", 0, "calls", 0);
    }

    private void put(String t, Cell cell) {
        cells.put(t, cell);
        if (cell.failed()) errors.add(rec("target", t, "rule", "", "where", cell.where, "message", cell.message));
        else if (!cell.ok()) {
            unresolved.add(t);
            waiting.addAll(cell.missing);
        }
    }

    private void trace(String rule, String target, String where, boolean applied, String state, Object value) {
        if (trace) traces.add(rec("rule", rule, "target", target, "where", where, "applied", applied, "state", state, "value", value));
    }

    private Map<String, Object> refused(String message) {
        errors.add(rec("target", "", "rule", "", "where", "stack", "message", message));
        return result();
    }

    private void cycle(List<?> targets) {
        String message = "target depends on itself through " + String.join(", ", targets.stream().map(RulesData::str).toList());
        for (Object t : targets) put(key(t), fail(message, "cycle"));
    }

    Map<String, Object> authored(Object stack) {
        String bad = Rules.shapeProblem(stack);
        if (!bad.isEmpty()) return refused(bad);
        var refs = Rules.targetRefs(stack);
        var order = Rules.order(stack, refs);
        if (!order.ok()) cycle(order.cycle());
        for (String t : order.order()) {
            reads.put(t, new ArrayList<>(refs.get(t).targets));
            Cell cell = eval(lookup(field(stack, "initial"), t), 0);
            trace("", t, "initial", true, cell.state, cell.value);
            for (Object r : list(field(stack, "rules"))) {
                if (!t.equals(field(r, "target"))) continue;
                Object c = field(r, "condition");
                Object replacement = field(r, "replacement");
                if (c == NOTHING) {
                    cell = eval(replacement, 0);
                    if (trace) trace(str(field(r, "id")), t, "unconditional", true, cell.state, cell.value);
                } else {
                    Cell condition = eval(c, 0);
                    boolean applied = false;
                    if (!condition.ok()) cell = condition;
                    else if (!(condition.value instanceof Boolean b)) {
                        cell = fail("a rule condition must be a boolean, not " + type(condition.value), "condition");
                    } else if (b) {
                        cell = eval(replacement, 0);
                        applied = true;
                    }
                    if (trace) trace(str(field(r, "id")), t, "condition", applied, condition.state, cell.value);
                }
            }
            put(t, cell);
        }
        return result();
    }

    Map<String, Object> compiled(Object compiled) {
        if (!(compiled instanceof Map<?, ?>)) return refused("a compiled result must be a record, not " + type(compiled));
        for (String f : List.of("expressions", "order", "cyclic", "cycle")) {
            if (!has(compiled, f)) return refused("a compiled result needs `" + f + "`; build it with rules.condense(stack)");
        }
        if (has(compiled, "ok") && !truth(field(compiled, "ok"))) return refused(str(lookup(compiled, "message")));
        cyclic = truth(field(compiled, "cyclic"));
        if (cyclic) cycle(list(field(compiled, "cycle")));
        for (Object target : list(field(compiled, "order"))) {
            String t = key(target);
            reads.put(t, field(lookup(field(compiled, "dependencies"), t), "targets"));
            Cell cell = eval(lookup(field(compiled, "expressions"), t), 0);
            trace("", t, "compiled", true, cell.state, cell.value);
            put(t, cell);
        }
        return result();
    }

    private Cell eval(Object e, int depth) {
        if (depth > Rules.maxDepth()) return fail("expression is nested deeper than " + Rules.maxDepth() + " levels", "depth");
        if (!(e instanceof Map<?, ?>)) return fail("expression is not a record", "shape");
        if (!has(e, "kind")) return fail("expression has no kind", "shape");
        int next = depth + 1;
        return switch (kind(e)) {
            case "value" -> value(lookup(e, "value"), List.of(), "value");
            case "binding" -> {
                Object name = field(e, "name");
                if (!(context instanceof Map<?, ?>)) yield missing("unknown", List.of(name));
                String nm = key(name);
                yield value(lookup(context, nm), List.of(nm), "binding " + nm);
            }
            case "target" -> {
                String nm = key(field(e, "name"));
                yield cells.getOrDefault(nm, fail("no such target: " + nm, "target " + nm));
            }
            case "if" -> {
                Cell c = eval(field(e, "cond"), next);
                if (!c.ok()) yield c;
                if (!(c.value instanceof Boolean b)) yield fail("a condition must be a boolean, not " + type(c.value), "if");
                yield eval(field(e, b ? "then" : "otherwise"), next);
            }
            case "call" -> call(e, next);
            case "op" -> op(e, next);
            default -> fail("unknown expression kind: " + kind(e), "shape");
        };
    }

    private static Cell value(Object v, List<?> names, String where) {
        if (absent(v)) return missing(str(v), names);
        if (type(v).equals("function")) return fail("a function value cannot be evaluated", where);
        return ok(v);
    }

    private Cell call(Object e, int depth) {
        Object fn = field(e, "fn");
        if (Rules.registered(fn) == null) return fail("function is not registered: " + str(fn), "call");
        List<Object> values = new ArrayList<>();
        Cell absence = null;
        for (Object arg : list(field(e, "args"))) {
            Cell cell = eval(arg, depth);
            if (cell.failed()) return cell;
            if (cell.ok()) values.add(cell.value);
            else absence = absence == null ? cell : merge(absence, cell);
        }
        String name = str(fn);
        return absence == null ? host(() -> RulesHost.call(name, values, warning), "call " + name) : absence;
    }

    private Cell op(Object e, int depth) {
        String op = str(field(e, "op")), where = "op " + op;
        Object raw = field(e, "args");
        if (!(raw instanceof List<?> args)) return fail("operator " + op + " has no argument array", "op");
        if (!Rules.operators().contains(op)) return fail("unknown operator: " + op, where);
        int arity = Rules.arity(op);
        if (args.size() != arity) return fail("operator " + op + " takes " + arity + " operand(s), given " + args.size(), where);
        Cell a = eval(args.get(0), depth);
        if (a.failed()) return a;
        if (op.equals("is unknown") || op.equals("is nothing")) return ok(!a.ok() && op.substring(3).equals(a.absence));
        if (op.equals("not")) return !a.ok() ? a : a.value instanceof Boolean b ? ok(!b)
                : fail("not requires a boolean, got " + type(a.value), where);
        if (op.equals("neg")) return a.ok() ? host(() -> RulesHost.negate(a.value), where) : a;
        if (op.equals("and") || op.equals("or")) return logical(op, where, a, args.get(1), depth);
        Cell b = eval(args.get(1), depth);
        if (b.failed()) return b;
        if (op.equals("in") || op.equals("not in")) return member(op, where, a, b);
        if (!a.ok() || !b.ok()) return merge(a, b);
        String plain = Rules.negates(op);
        return host(() -> plain == null ? RulesHost.binary(op, a.value, b.value, warning)
                : !(Boolean) RulesHost.binary(plain, a.value, b.value, warning), where);
    }

    private Cell logical(String op, String where, Cell a, Object rhs, int depth) {
        boolean decides = op.equals("or");
        if (a.ok()) {
            if (!(a.value instanceof Boolean b)) return fail(op + " requires booleans, got " + type(a.value), where);
            if (b == decides) return ok(decides);
        }
        Cell b = eval(rhs, depth);
        if (b.failed()) return b;
        if (b.ok()) {
            if (!(b.value instanceof Boolean v)) return fail(op + " requires booleans, got " + type(b.value), where);
            if (v == decides) return ok(decides);
        }
        if (a.ok() && b.ok()) return ok(!decides);
        if (a.ok()) return b;
        if (b.ok()) return a;
        return merge(a, b);
    }

    private Cell member(String op, String where, Cell a, Cell b) {
        boolean negated = op.equals("not in");
        if (!b.ok()) return b;
        if (!(b.value instanceof List<?> values)) return fail(op + " requires an array on the right, got " + type(b.value), where);
        if (!a.ok()) return values.isEmpty() ? ok(negated) : a;
        Object absence = null;
        for (Object el : values) {
            if (el == UNKNOWN || el == NOTHING && absence == null) absence = el;
            else if (!absent(el)) {
                Cell hit = host(() -> RulesHost.binary("=", a.value, el, warning), where);
                if (hit.failed()) return hit;
                if (Boolean.TRUE.equals(hit.value)) return ok(!negated);
            }
        }
        return absence == null ? ok(negated) : missing(str(absence), a.missing);
    }

    private static Cell host(Supplier<Object> body, String where) {
        try {
            return ok(body.get());
        } catch (IllegalArgumentException | ArithmeticException | DateTimeException e) {
            return fail(e.getMessage(), where);
        }
    }
}
