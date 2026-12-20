package org.gbasic.migration.stdlib;

import org.gbasic.migration.runtime.GbDateTime;
import org.gbasic.migration.runtime.GbDuration;
import org.gbasic.migration.runtime.GbNumber;
import org.gbasic.migration.runtime.GbPrint;
import org.gbasic.migration.runtime.GoldenTestSupport;
import org.gbasic.migration.runtime.Money;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.function.Supplier;

import static org.gbasic.migration.runtime.GbPrint.Missing.NOTHING;
import static org.gbasic.migration.runtime.GbPrint.Missing.UNKNOWN;
import static org.gbasic.migration.stdlib.Rules.*;
import static org.junit.jupiter.api.Assertions.*;

class RulesTest {
    @Test
    void nonRecordStackIsRejectedByTheValidator() {
        assertEquals(false, validate("not a stack").get("ok"));
    }

    private static final Map<String, Object> EMPTY = Map.of();
    private static final Money.Unit USD = Money.Unit.iso("USD");

    @Test
    void contractStdoutAndDecisions() throws IOException {
        // tests/run_rules.sh:63-80 -> tests/rules_test.bas:39-104
        Object stack = stackOf(row("rate", val(num("0.80")), "cap", val(usd("500")),
                        "gross", op("*", targetOf("rate"), bind("eligible", "money", "the eligible amount")),
                        "payment", call("min", targetOf("gross"), targetOf("cap"))),
                List.of(ruleOf("amend-2027", "cap", op(">=", bind("service_date", "datetime", "the service date"),
                        val(dt("2027-01-01T00:00:00"))), val(usd("600")),
                        row("agreement", "MSA-4471", "version", 2, "clause", "3.1(b)", "wording",
                                "For services performed on or after January 1, 2027, the maximum increases to USD 600."))));
        var before = Map.of("eligible", usd("800"), "service_date", dt("2026-06-01T00:00:00"));
        var after = Map.of("eligible", usd("800"), "service_date", dt("2027-03-01T00:00:00"));
        var plan = condense(stack);
        var a = evaluate(stack, before, true);
        var b = evaluate(stack, after, true);
        assertEquals(true, validate(stack).get("ok"));
        assertEquals(List.of("rate", "cap", "gross", "payment"), targetOrder(stack).get("order"));
        assertEquals(usd("640"), cell(a, "gross").get("value"));
        assertEquals(usd("500"), cell(a, "payment").get("value"));
        assertEquals(usd("600"), cell(b, "payment").get("value"));
        assertEquals(cell(a, "payment"), cell(evaluateCompiled(plan, before), "payment"));
        assertEquals(cell(b, "payment"), cell(evaluateCompiled(plan, after), "payment"));
        assertEquals(List.of(), explainDecision(a, "cap").get("applied"));
        assertEquals(List.of("amend-2027"), explainDecision(b, "cap").get("applied"));
        GoldenTestSupport.assertStdoutAgainst(Path.of(System.getProperty("gbasic.repo.root"),
                "java/src/test/resources/rules-contract.stdout"), args -> {
            GbPrint.print(renderStack(stack));
            GbPrint.print(render(map(plan.get("expressions")).get("cap")));
            GbPrint.print(explainDecision(a, "payment").get("message"));
            GbPrint.print(explainDecision(b, "payment").get("message"));
        });
    }

    @Test
    void kleeneTruthTablesAndBindingAbsence() {
        // tests/rules_test.bas:112-225
        Object[] vals = {val(false), val(true), val(NOTHING), val(UNKNOWN)};
        String[][] and = {{"false","false","false","false"}, {"false","true","nothing","unknown"},
                {"false","nothing","nothing","unknown"}, {"false","unknown","unknown","unknown"}};
        String[][] or = {{"false","true","nothing","unknown"}, {"true","true","true","true"},
                {"nothing","true","nothing","unknown"}, {"unknown","true","unknown","unknown"}};
        for (int i = 0; i < vals.length; i++) for (int j = 0; j < vals.length; j++) {
            assertEquals(and[i][j], value(op("and", vals[i], vals[j])));
            assertEquals(or[i][j], value(op("or", vals[i], vals[j])));
        }
        var g = evaluate(stackOf(row("x", op("+", bind("b", "number"), bind("a", "number")),
                "y", bind("b", "number"), "z", bind("q", "number")), List.of()), EMPTY);
        assertEquals(true, g.get("ok"));
        assertEquals(List.of("x", "y", "z"), g.get("unresolved"));
        assertEquals(List.of("b", "a", "q"), g.get("waiting"));
        assertSame(UNKNOWN, cell(g, "x").get("value"));
        assertEquals("nothing", one(bind("b", "number"), Map.of("b", NOTHING)).get("absence"));
        assertEquals(5, one(bind("b", "boolean"), Map.of("b", 5)).get("value"));
        assertEquals("true", value(op("is nothing", val(NOTHING))));
        assertEquals("true", value(op("is unknown", val(UNKNOWN))));
        assertEquals("false", value(op("is unknown", val(NOTHING))));
        assertEquals("unknown", value(op("not", val(UNKNOWN))));
        assertEquals("false", value(op("not", val(true))));
        var bad = op("/", val(1), val(0));
        assertEquals("false", value(op("and", val(false), bad)));
        assertEquals("true", value(op("or", val(true), bad)));
        diagnostic("division by zero", "op /", op("and", val(UNKNOWN), bad));
        diagnostic("and requires booleans, got number", "op and", op("and", val(1), bad));
        diagnostic("or requires booleans, got string", "op or", op("or", val(false), val("bad")));
        diagnostic("not requires a boolean, got number", "op not", op("not", val(1)));
        diagnostic("division by zero", "op /", op("is unknown", bad));
        assertEquals("1", value(ifOf(val(true), val(1), bad)));
        assertEquals("2", value(ifOf(val(false), bad, val(2))));
        assertEquals("unknown", value(ifOf(val(UNKNOWN), bad, bad)));
        diagnostic("a condition must be a boolean, not number", "if", ifOf(val(1), bad, bad));
    }

    @Test
    void membershipAndCallOrder() {
        assertEquals("false", value(op("in", val(UNKNOWN), val(List.of()))));
        assertEquals("true", value(op("not in", val(NOTHING), val(List.of()))));
        assertEquals("unknown", value(op("in", val(UNKNOWN), val(List.of(1)))));
        assertEquals("nothing", value(op("in", val(UNKNOWN), val(NOTHING))));
        assertEquals("unknown", value(op("in", val(2), val(List.of(NOTHING, UNKNOWN, 1)))));
        assertEquals("nothing", value(op("not in", val(2), val(List.of(NOTHING, 1)))));
        assertEquals("false", value(op("not in", val(2), val(List.of(UNKNOWN, 2)))));
        assertEquals("true", value(op("not in", val(2), val(List.of(3)))));
        diagnostic("in requires an array on the right, got number", "op in", op("in", val(UNKNOWN), val(1)));
        diagnostic("money comparison requires money values", "op in", op("in", val(usd("1")), val(List.of(1, usd("1")))));
        assertEquals(List.of("x", "y"), one(call("max", bind("x", "number"), bind("y", "number"), bind("x", "number"))).get("missing"));
        diagnostic("division by zero", "op /", call("min", val(UNKNOWN), op("/", val(1), val(0))));
        diagnostic("function is not registered: custom", "call", call("custom", op("/", val(1), val(0))));
        diagnostic("min expects a non-empty array", "call min", call("min"));
        diagnostic("array index out of range", "call abs", call("abs"));
        assertEquals("2", value(call("round", val(num("1.5")), val(0), val(100))));
        diagnostic("max requires ordinary values to have the same type", "call max", call("max", val(1), val(true)));
        diagnostic("min supports only scalar array values", "call min", call("min", val(List.of(1))));
    }

    @Test
    void exactNumbersMoneyAndHostTypedValues() {
        // tests/rules_test.bas:112-148,228-253
        var sum = (GbNumber) one(op("+", val(num("0.1")), val(num("0.2")))).get("value");
        assertEquals(GbNumber.Kind.DECIMAL, sum.kind());
        assertEquals("0.3", sum.toString());
        assertEquals(GbNumber.Kind.INEXACT, ((GbNumber) one(op("/", val(6), val(3))).get("value")).kind());
        List<Integer> warnings = new ArrayList<>();
        Object stack = stackOf(row("n", op("+", val(Long.MAX_VALUE), val(1)), "a", call("abs", val(Long.MIN_VALUE)),
                "different", op("=", val(1), val("1"))), List.of());
        var result = evaluate(stack, EMPTY, false, warnings::add);
        assertEquals(List.of(2112, 2112, 2122), warnings);
        assertEquals(GbNumber.Kind.INEXACT, ((GbNumber) cell(result, "n").get("value")).kind());
        var rounded = (GbNumber) one(call("round", val(num("-2.675")), val(2))).get("value");
        assertEquals("-2.68", rounded.toString());
        assertEquals(GbNumber.Kind.DECIMAL, rounded.kind());
        var zero = (GbNumber) one(call("round", val(num("0.001")), val(2))).get("value");
        assertEquals(GbNumber.Kind.DECIMAL, zero.kind());
        assertEquals("0", zero.toString());
        assertEquals("9007199254740993", value(call("abs", val(-9007199254740993L))));
        assertEquals("-922337203685477580.8", value(op("neg", op("-", val(num("-922337203685477580.7")), val(num("0.1"))))));
        assertEquals("9007199254740993", value(call("max", val(9007199254740992L), val(9007199254740993L))));
        diagnostic("round places must be a number", "call round", call("round", val(1), val(false)));
        diagnostic("abs expects a number", "call abs", call("abs", val(usd("1"))));
        assertEquals("true", value(op("=", val(1), val(true))));
        assertEquals(false, cell(result, "different").get("value"));
        assertEquals("false", value(op("=", val(1), val("NaN"))));
        assertEquals("true", value(op("=", val(List.of(row("a", 1, "b", NOTHING))), val(List.of(row("b", NOTHING, "a", 1L))))));
        diagnostic("arrays support only = and !=", "op <", op("<", val(List.of(1)), val(List.of(2))));
        for (String spelling : List.of("!>", "!<", "!>=", "!<=", "!=")) {
            assertEquals("true", value(op(spelling, val(Double.NaN), val(1))));
            assertEquals("(nan " + spelling + " 1)", render(op(spelling, val(Double.NaN), val(1))));
        }
        assertEquals("false", value(op("<=", val(Double.NaN), val(1))));
        assertEquals("1", value(call("min", val(Double.NaN), val(1))));
        assertEquals("nan", value(call("max", val(1), val(Double.NaN))));
        assertEquals(usd("0.000002"), one(op("*", val(usd("0.000003")), val(num("0.5")))).get("value"));
        assertEquals(usd("-0.000001"), one(op("neg", val(usd("0.000001")))).get("value"));
        assertEquals(usd("0.000002"), one(op("/", val(usd("0.000003")), val(2))).get("value"));
        assertEquals(usd("-0.000002"), one(op("/", val(usd("0.000003")), val(-2))).get("value"));
        diagnostic("money value is out of range", "op /", op("/", val(usd("4611686018427.387904")), val(num("-0.5"))));
        diagnostic("money value is out of range", "op neg", op("neg", val(new Money(USD, Long.MIN_VALUE))));
        Object eur = val(Money.of("EUR", "1"));
        diagnostic("cannot add money in different currencies (USD and EUR)", "op +", op("+", val(usd("1")), eur));
        diagnostic("min cannot order money in different currencies (USD and EUR)", "call min", call("min", val(usd("1")), eur));
        assertEquals("false", value(op("=", val(usd("1")), eur)));
        assertEquals("x5", value(op("+", val("x"), val(5))));
        diagnostic("arithmetic operator '-' expected number but got boolean", "op -", op("-", val(true), val(1)));
        GbDuration d = new GbDuration(0, 1, 0, 0, 0, 0, 0), seconds = new GbDuration(0, 0, 0, 0, 0, 0, 2);
        assertEquals(dt("2024-02-29T00:00:00"), one(op("+", val(dt("2024-01-31T00:00:00")), val(d))).get("value"));
        assertEquals("2", value(op("/", val(new GbDuration(0, 0, 0, 0, 0, 0, 4)), val(seconds))));
        diagnostic("a month has no fixed length; compare exact durations or use dates.between", "op >", op(">", val(d), val(seconds)));
    }

    @Test
    void traceDependenciesExpansionAndAuthorship() {
        // tests/rules_test.bas:256-312,532-553
        Object stack = stackOf(row("b", targetOf("a"), "a", bind("original", "number")), List.of(
                ruleOf("pruned", "a", bind("top", "boolean"), val(91), EMPTY),
                ruleOf("reset", "a", always(), val(10), Map.of("clause", "1")),
                ruleOf("no", "a", val(false), bind("dead", "money"), EMPTY),
                ruleOf("yes", "a", bind("top", "other"), val(12), EMPTY)));
        var plan = condense(stack);
        assertEquals(List.of("expressions","order","cyclic","cycle","dependencies","source","version","ok","message"), List.copyOf(plan.keySet()));
        assertEquals(List.of("a", "b"), plan.get("order"));
        var deps = dependencies(plan);
        assertEquals(List.of("top", "dead"), deps.get("bindings"));
        assertEquals(List.of("original", "top", "dead"), List.copyOf(map(deps.get("declared")).keySet()));
        assertEquals("other", map(deps.get("declared")).get("top"));
        assertEquals(Map.of("a", List.of(), "b", List.of("a")), deps.get("targets"));
        var a = evaluate(stack, Map.of("top", true), true);
        var b = evaluateCompiled(plan, Map.of("top", true), true);
        assertEquals(List.of("ok", "targets", "reads", "unresolved", "errors", "waiting", "trace", "nodes", "calls"), List.copyOf(a.keySet()));
        assertEquals(List.of("state", "value", "absence", "missing", "message", "where"), List.copyOf(cell(a, "b").keySet()));
        assertEquals(12, cell(a, "b").get("value"));
        assertEquals(a.get("targets"), b.get("targets"));
        assertEquals(List.of("pruned", "reset", "yes"), explainDecision(a, "b").get("applied"));
        assertEquals(List.of(), explainDecision(b, "b").get("applied"));
        assertEquals(0, a.get("nodes"));
        assertEquals(0, b.get("calls"));
        assertEquals("no such target in this result: missing", explainDecision(a, "missing").get("message"));
        assertEquals(false, explainDecision(evaluate(stack, EMPTY), "a").get("ok"));
        assertEquals(stack, expand(plan, "source").get("stack"));
        assertEquals(true, expand(plan, "source").get("claims_source"));
        var equiv = expand(plan, "equivalent");
        assertEquals(false, equiv.get("claims_source"));
        var generated = list(map(equiv.get("stack")).get("rules"));
        assertEquals(List.of("generated-a-0", "generated-a-1"), generated.stream().map(r -> map(r).get("id")).toList());
        assertEquals(a.get("targets"), evaluate(equiv.get("stack"), Map.of("top", true)).get("targets"));
        assertSame(NOTHING, expand(Map.of(), "source").get("stack"));
        assertSame(NOTHING, expand(plan, "unknown").get("stack"));
        assertEquals("NOT [\"a\", nothing, unknown]", render(op("not", val(List.of("a", NOTHING, UNKNOWN)))));
        assertEquals("?", render(row("kind", "custom")));
    }

    @Test
    void validationAndCyclesAndMalformedInputs() {
        // tests/rules_test.bas:315-394,474-531
        Object cyc = stackOf(row("a", targetOf("b"), "b", targetOf("a"), "c", targetOf("b"), "d", val(4)), List.of());
        assertEquals(List.of("a", "b", "c"), targetOrder(cyc).get("cycle"));
        assertEquals(List.of("d"), targetOrder(cyc).get("order"));
        assertEquals(List.of("cycle"), problems(cyc));
        var r = evaluate(cyc, EMPTY, true);
        assertEquals(List.of("a", "b", "c", "d"), List.copyOf(map(r.get("targets")).keySet()));
        assertEquals("target depends on itself through a, b, c", cell(r, "c").get("message"));
        assertEquals(r.get("targets"), evaluateCompiled(condense(cyc), EMPTY).get("targets"));
        diagnostic("no such target: other", "target other", targetOf("other"));
        assertEquals(List.of(), targetOrder("bad").get("order"));
        assertEquals(true, evaluate(stackOf(EMPTY, List.of()), EMPTY).get("ok"));
        assertEquals(List.of("no-targets"), problems(stackOf(EMPTY, List.of())));
        assertEquals(List.of("not-a-stack"), problems("bad"));
        assertEquals(List.of("no-targets", "no-rule-array"), problems(Map.of("initial", EMPTY)));
        for (Object bad : List.of(1, EMPTY, row("initial", EMPTY), stackOf(EMPTY, List.of(true)),
                stackOf(EMPTY, List.of(EMPTY)), stackOf(EMPTY, List.of(Map.of("target", "t", "replacement", val(1)))))) {
            var refusal = evaluate(bad, EMPTY);
            assertEquals(false, refusal.get("ok"));
            assertEquals(condense(bad).get("message"), map(list(refusal.get("errors")).get(0)).get("message"));
            assertEquals(refusal, evaluateCompiled(condense(bad), EMPTY));
        }
        assertEquals(false, evaluateCompiled(EMPTY, EMPTY).get("ok"));
        diagnostic("expression is not a record", "shape", 2);
        diagnostic("expression has no kind", "shape", EMPTY);
        diagnostic("unknown expression kind: wow", "shape", Map.of("kind", "wow"));
        diagnostic("operator + has no argument array", "op", opOf("+", "bad"));
        diagnostic("operator + takes 2 operand(s), given 1", "op +", op("+", val(1)));
        Object stack = stackOf(row("t", op("<>", val(1), val(2)), "u", val(2)), List.of(3, row(),
                ruleOf("dup", "t", val(3), call("roun", val(2)), EMPTY),
                ruleOf("dup", "u", op("+", val(1), val("2")), call("min"), EMPTY),
                ruleOf("bad", "else", always(), op(">", val(usd("1")), val(Money.of("EUR", "2"))), EMPTY)));
        assertEquals(List.of("not-a-rule", "missing-field", "missing-field", "missing-field", "duplicate-id", "unknown-target",
                "unknown-operator", "condition-not-boolean", "unregistered-function", "type-mismatch", "condition-not-boolean",
                "call-arity", "currency-mismatch"), problems(stack));
        var p = map(list(validate(stack).get("problems")).get(6));
        assertEquals(List.of("problem", "rule", "target", "where", "found", "wanted", "spelling", "remedy", "message"), List.copyOf(p.keySet()));
        assertEquals("'<>' is not an operator; not-equal is != -- a != b", p.get("remedy"));
        assertTrue(map(list(validate(stack).get("problems")).get(8)).get("remedy").toString().contains("'round'"));
        var traced = evaluate(stackOf(row("t", val(0), "u", val(0), "v", val(0)), List.of(
                ruleOf("absent", "t", bind("missing", "boolean"), val(1), EMPTY),
                ruleOf("error", "u", op("/", val(1), val(0)), val(1), EMPTY),
                ruleOf("bad-value", "v", val(5), val(1), EMPTY))), EMPTY, true);
        assertTrue(explainDecision(traced, "t").get("message").toString().contains("waiting on missing"));
        assertTrue(explainDecision(traced, "u").get("message").toString().contains("Rule error cannot be evaluated."));
        assertEquals("a rule condition must be a boolean, not number", cell(traced, "v").get("message"));
        assertEquals("unknown record field: condition", assertThrows(IllegalArgumentException.class,
                () -> evaluate(stackOf(Map.of("t", val(1)), List.of(row("id", "x", "target", "t", "replacement", val(1)))), EMPTY)).getMessage());
    }

    @Test
    void depthEffectiveCountersAndInertValues() {
        // tests/run_rules.sh:130-185 and tests/rules_test.bas:396-472
        Object e = val(1);
        for (int i = 0; i < 100; i++) e = op("+", e, val(1));
        assertEquals("101", value(e));
        diagnostic("expression is nested deeper than 100 levels", "depth", op("+", e, val(1)));
        for (int i = 0; i < 2900; i++) e = op("+", e, val(1));
        assertTrue(render(e).contains("..."));
        assertTrue(problems(stackOf(Map.of("t", e), List.of())).contains("too-deep"));
        Object wide = callOf("min", Collections.nCopies(10001, call("abs", val(1))));
        var res = evaluate(stackOf(Map.of("t", wide), List.of()), EMPTY);
        assertEquals("1", GbPrint.format(cell(res, "t").get("value")));
        assertEquals(0, res.get("calls"));
        assertEquals(0, res.get("nodes"));
        assertEquals(List.of("call-arity"), problems(stackOf(Map.of("t", wide), List.of())));
        assertEquals(List.of("min", "max", "abs", "round"), registry().stream().map(r -> r.get("key")).toList());
        Supplier<Object> inert = () -> { throw new AssertionError("must not invoke a function operand"); };
        diagnostic("a function value cannot be evaluated", "value", val(inert));
        assertEquals("a function value cannot be evaluated", one(bind("fn", "function"), Map.of("fn", inert)).get("message"));
        assertEquals(List.of("function-value"), problems(stackOf(Map.of("t", val(inert)), List.of())));
        List<Object> values = new ArrayList<>(List.of(1));
        var node = val(values);
        values.add(2);
        assertEquals(List.of(1), one(node).get("value"));
        var compiled = condense(stackOf(Map.of("a", call("max", call("abs", bind("score", "number")))), List.of()));
        assertEquals(List.of("max", "abs"), dependencies(compiled).get("calls"));
    }

    @Test
    void generatedAgreement() {
        // Same decision agreement property as tests/rules_agreement.bas, not a parity oracle for particular seeds.
        var random = new Random(81421);
        for (int i = 0; i < 2000; i++) {
            List<Object> overrides = new ArrayList<>();
            int n = random.nextInt(6);
            for (int j = 0; j < n; j++) {
                Object c = switch (random.nextInt(6)) {
                    case 0 -> always();
                    case 1 -> val(true);
                    case 2 -> val(false);
                    case 3 -> val(NOTHING);
                    case 4 -> bind("flag", "boolean");
                    default -> op("and", val(UNKNOWN), val(false));
                };
                overrides.add(ruleOf("r" + j, "a", c, generatedExpr(random), EMPTY));
            }
            var stack = stackOf(row("b", op("is unknown", targetOf("a")), "a", generatedExpr(random)), overrides);
            var ctx = Map.of("flag", random.nextBoolean());
            assertEquals(GbPrint.format(evaluate(stack, ctx).get("targets")),
                    GbPrint.format(evaluateCompiled(condense(stack), ctx).get("targets")), "generated case " + i);
        }
    }

    private static Object generatedExpr(Random r) {
        return switch (r.nextInt(6)) {
            case 0 -> val(r.nextInt(5));
            case 1 -> val(NOTHING);
            case 2 -> val(UNKNOWN);
            case 3 -> op("/", val(1), val(0));
            case 4 -> call("abs", val(-r.nextInt(5)));
            default -> bind("amount", "number");
        };
    }

    private static Money usd(String n) { return Money.of(USD, n); }
    private static GbNumber num(String n) { return GbNumber.parse(n); }
    private static GbDateTime dt(String t) { return new GbDateTime(LocalDateTime.parse(t), GbDateTime.Precision.SECOND, false); }
    private static Object op(String name, Object... args) { return opOf(name, List.of(args)); }
    private static Object call(String name, Object... args) { return callOf(name, List.of(args)); }
    private static Map<?, ?> one(Object e) { return one(e, EMPTY); }
    private static Map<?, ?> one(Object e, Object ctx) { return cell(evaluate(stackOf(Map.of("t", e), List.of()), ctx), "t"); }
    private static Map<?, ?> cell(Map<?, ?> r, String t) { return map(map(r.get("targets")).get(t)); }
    private static Map<?, ?> map(Object m) { return (Map<?, ?>) m; }
    private static List<?> list(Object l) { return (List<?>) l; }
    private static String value(Object e) {
        var c = one(e);
        return switch (c.get("state").toString()) {
            case "ok" -> GbPrint.format(c.get("value"));
            case "absent" -> c.get("absence").toString();
            default -> fail(c.get("message").toString());
        };
    }
    private static List<?> problems(Object stack) {
        return list(validate(stack).get("problems")).stream().map(p -> map(p).get("problem")).toList();
    }
    private static void diagnostic(String message, String where, Object e) {
        var c = one(e);
        assertEquals("error", c.get("state"));
        assertEquals(message, c.get("message"));
        assertEquals(where, c.get("where"));
        assertSame(UNKNOWN, c.get("value"));
    }
    private static Map<String, Object> row(Object... fields) {
        Map<String, Object> r = new LinkedHashMap<>();
        for (int i = 0; i < fields.length; i += 2) r.put((String) fields[i], fields[i + 1]);
        return r;
    }
}
