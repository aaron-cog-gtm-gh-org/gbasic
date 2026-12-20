package org.gbasic.migration.stdlib;

import org.gbasic.migration.runtime.Money;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.gbasic.migration.stdlib.RulesData.*;

final class RulesValidation {
    private static final String KINDS = "value, binding, target, op, if or call";
    private static final List<String> CALLS = Rules.registry().stream().map(r -> str(r.get("key"))).toList();
    private final List<Map<String, Object>> problems = new ArrayList<>();
    private List<String> known;

    private RulesValidation() {}

    static Map<String, Object> validate(Object stack) { return new RulesValidation().check(stack); }

    private Map<String, Object> result() { return rec("ok", problems.isEmpty(), "problems", problems); }

    private void problem(String name, String rule, String target, String where, Object found, String wanted,
                         String spelling, String remedy) {
        String msg = name;
        if (!"".equals(found)) msg += ": found " + str(found);
        if (!wanted.isEmpty()) msg += ", wanted " + wanted;
        if (!remedy.isEmpty()) msg += " -- " + remedy;
        problems.add(rec("problem", name, "rule", rule, "target", target, "where", where,
                "found", found, "wanted", wanted, "spelling", spelling, "remedy", remedy, "message", msg));
    }

    private void problem(Rules.Item item, String name, Object found, String wanted, String spelling, String remedy) {
        problem(name, item.rule(), item.target(), item.where(), found, wanted, spelling, remedy);
    }

    private Map<String, Object> check(Object stack) {
        if (!(stack instanceof Map<?, ?>)) {
            problem("not-a-stack", "", "", "stack", type(stack), "record", "", "build the stack with rules.stack_of(initial, rules)");
            return result();
        }
        if (!(lookup(stack, "initial") instanceof Map<?, ?> initial)) {
            problem("no-targets", "", "", "stack", "", "a record of target name to expression", "", "give each target an initial expression");
            return result();
        }
        known = keys(initial);
        if (known.isEmpty()) problem("no-targets", "", "", "stack", "0 targets", "at least one", "", "a stack with no targets can decide nothing");
        if (!(lookup(stack, "rules") instanceof List<?> rules)) {
            problem("no-rule-array", "", "", "stack", "", "an array of rules", "", "pass [] for a stack with no overrides");
            return result();
        }

        Set<String> seen = new HashSet<>();
        for (int i = 0; i < rules.size(); i++) checkRule(rules.get(i), "rule " + i, seen);
        for (Rules.Item item : Rules.expressions(stack)) {
            expr(item.expr(), item, 0);
            if (item.where().equals("condition")) condition(item);
        }
        var order = Rules.order(stack, Rules.targetRefs(stack));
        if (!order.ok()) problem("cycle", "", String.join(", ", order.cycle()), "stack", String.join(" -> ", order.cycle()),
                "an acyclic set of targets", "", "break the loop: a target defined in terms of itself has no value to report");
        return result();
    }

    private void checkRule(Object r, String label, Set<String> seen) {
        if (!(r instanceof Map<?, ?>)) {
            problem("not-a-rule", label, "", "rule", type(r), "record", "", "build it with rules.rule_of(...)");
            return;
        }
        if (!has(r, "id")) {
            problem("missing-field", label, "", "rule", "no id", "id", "",
                    "every rule needs a stable id, because an index moves when the stack is reordered");
        } else {
            label = str(field(r, "id"));
            if (!seen.add(label)) problem("duplicate-id", label, "", "rule", label, "a unique id", "",
                    "two rules with one id cannot be told apart in an explanation");
        }
        if (!has(r, "target")) problem("missing-field", label, "", "rule", "no target", "target", "", "say which target this rule replaces");
        else {
            String target = str(field(r, "target"));
            if (!known.contains(target)) problem("unknown-target", label, target, "rule", target, String.join(", ", known), "",
                    "give " + target + " an initial expression, or write the rule against an existing target");
        }
        if (!has(r, "replacement")) problem("missing-field", label, "", "replacement", "no replacement", "an expression", "",
                "a rule with no replacement changes nothing");
    }

    private void condition(Rules.Item item) {
        Object e = item.expr();
        if (isKind(e, "value")) {
            Object v = lookup(e, "value");
            if (!absent(v) && !(v instanceof Boolean)) problem(item, "condition-not-boolean", type(v), "boolean", "",
                    "a condition must answer true or false; compare it to something, or use `is unknown` / `is nothing`");
        }
        if (isKind(e, "op")) {
            String op = str(lookup(e, "op"));
            if (List.of("+", "-", "*", "/", "neg").contains(op)) problem(item, "condition-not-boolean", "the result of " + op,
                    "boolean", op, "arithmetic cannot be a condition; did you mean a comparison such as >= ?");
        }
    }

    private void expr(Object e, Rules.Item item, int depth) {
        if (depth > Rules.maxDepth()) {
            problem(item, "too-deep", "deeper than " + Rules.maxDepth(), "at most " + Rules.maxDepth() + " levels", "",
                    "a rule nested that deeply cannot be read, and the evaluator will not walk it");
            return;
        }
        if (!(e instanceof Map<?, ?>)) {
            problem(item, "not-an-expression", type(e), "an expression record", "", "wrap a plain value with rules.val(...)");
            return;
        }
        if (!has(e, "kind")) {
            problem(item, "no-kind", "a record with no kind", KINDS, "", "build expressions with the rules builders rather than by hand");
            return;
        }
        switch (kind(e)) {
            case "value" -> {
                if (type(lookup(e, "value")).equals("function")) problem(item, "function-value", "a function value", "data", "",
                        "a rule may hold a function value as data and may never call one; remove it or register a pure function instead");
            }
            case "binding" -> {
                if (!has(e, "name") || str(field(e, "name")).isEmpty()) problem(item, "missing-field", "a binding with no name",
                        "a name", "", "a binding needs a stable identity so a watcher can find it");
                if (!has(e, "declared") || str(field(e, "declared")).isEmpty()) problem(item, "missing-field",
                        "binding " + str(lookup(e, "name")) + " with no declared type", "a declared native type", "",
                        "declare the type you expect, so a mismatch is caught before the decision is made");
            }
            case "target" -> {
                String name = str(field(e, "name"));
                if (!known.contains(name)) problem(item, "unknown-target", name, String.join(", ", known), "", "give " + name + " an initial expression");
            }
            case "if" -> {
                for (String part : Rules.IF_FIELDS) {
                    if (!has(e, part)) problem(item, "missing-field", "a conditional with no " + part, part, "",
                            "build it with rules.if_of(cond, then, otherwise)");
                    else expr(field(e, part), item, depth + 1);
                }
            }
            case "call" -> checkCall(e, item, depth);
            case "op" -> checkOp(e, item, depth);
            default -> problem(item, "unknown-kind", field(e, "kind"), KINDS, "", "build expressions with the rules builders");
        }
    }

    private void checkCall(Object e, Rules.Item item, int depth) {
        String fn = str(lookup(e, "fn"));
        var entry = Rules.registered(fn);
        if (entry == null) problem(item, "unregistered-function", fn, String.join(", ", CALLS), fn, callRemedy(fn));
        else if (!(lookup(e, "args") instanceof List<?> args)) problem(item, "missing-field", "a call with no argument array",
                "an array", fn, "pass [] for a call with no arguments");
        else {
            int lo = (int) entry.get("least"), hi = (int) entry.get("most"), n = args.size();
            if (n < lo || n > hi) problem(item, "call-arity", n + " argument(s)", lo + " to " + hi, fn,
                    fn + " takes between " + lo + " and " + hi + " arguments");
            for (Object a : args) expr(a, item, depth + 1);
        }
    }

    private void checkOp(Object e, Rules.Item item, int depth) {
        String op = str(lookup(e, "op"));
        if (!Rules.operators().contains(op)) problem(item, "unknown-operator", op, String.join(" ", Rules.operators()), op, operatorRemedy(op));
        else if (!(lookup(e, "args") instanceof List<?> args)) problem(item, "missing-field", "operator " + op + " with no argument array",
                "an array", op, "build it with rules.op_of(op, args)");
        else {
            int n = args.size(), arity = Rules.arity(op);
            if (n != arity) problem(item, "operator-arity", n + " operand(s)", str(arity), op, op + " takes " + arity + " operand(s)");
            for (Object a : args) expr(a, item, depth + 1);
            if (n == 2) literalPair(args, op, item);
        }
    }

    private static String operatorRemedy(String op) {
        return switch (op) {
            case "<>" -> "'<>' is not an operator; not-equal is != -- a != b";
            case "!in" -> "membership is spelled 'not in', not '!in'";
            case "notin" -> "membership is spelled 'not in', with a space";
            case "==" -> "equality is a single = in gBASIC -- a = b";
            case "&&" -> "conjunction is spelled 'and'";
            case "||" -> "disjunction is spelled 'or'";
            case "!" -> "negation is spelled 'not'";
            case "%" -> "there is no modulo operator in this increment";
            case "unary-" -> "unary negation is spelled 'neg'";
            default -> "use one of the listed operators";
        };
    }

    private static String callRemedy(String fn) {
        String prefix = fn.substring(0, fn.offsetByCodePoints(0, Math.min(2, fn.codePointCount(0, fn.length()))));
        for (String call : CALLS) if (call.startsWith(prefix)) return "not registered; did you mean '" + call
                + "'? Only registered pure functions can be called from a rule";
        return "only registered pure functions can be called from a rule, and " + fn + " is not one";
    }

    private void literalPair(List<?> args, String op, Rules.Item item) {
        if (!isKind(args.get(0), "value") || !isKind(args.get(1), "value")) return;
        Object a = lookup(args.get(0), "value"), b = lookup(args.get(1), "value");
        if (absent(a) || absent(b) || List.of("=", "!=", "in", "not in").contains(op)) return;
        if (a instanceof Money x && b instanceof Money y) {
            String c = x.currency().code(), d = y.currency().code();
            if (!c.equals(d)) problem(item, "currency-mismatch", c + " and " + d, "one currency", op,
                    "convert one side first -- money.convert(amount, \"" + c + "\", on_date)");
        } else if (!type(a).equals(type(b))) problem(item, "type-mismatch", type(a) + " and " + type(b),
                "two operands of one type", op, "this library does not convert text into numbers, dates or money; make both sides the same type");
    }
}
