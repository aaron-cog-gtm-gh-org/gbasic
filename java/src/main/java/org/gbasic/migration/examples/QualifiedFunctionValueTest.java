package org.gbasic.migration.examples;

import java.io.PrintStream;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import org.gbasic.migration.examples.libs.Heartbeat;
import org.gbasic.migration.runtime.GbFunction;
import org.gbasic.migration.runtime.GbNumber;
import org.gbasic.migration.runtime.GbPrint;

public final class QualifiedFunctionValueTest {
    /** `heartbeat.tick` / `heartbeat.label` as values (examples/qualified_function_value_test.bas:13,34). */
    static final GbFunction TICK = new GbFunction(new GbFunction.Name("tick", "heartbeat"), 1,
            call -> Heartbeat.tick(call.argument(0)));
    static final GbFunction LABEL = new GbFunction(new GbFunction.Name("label", "heartbeat"), 0,
            call -> Heartbeat.label());

    private QualifiedFunctionValueTest() {}

    public static void main(String[] args) {
        run(System.out);
    }

    static void run(PrintStream out) {
        List<Boolean> results = new ArrayList<>();

        // examples/qualified_function_value_test.bas:31
        results.add(check(out, "qualified call", "tick 1", Heartbeat.tick(GbNumber.integer(1))));

        // examples/qualified_function_value_test.bas:34-40
        GbFunction f = TICK;
        results.add(check(out, "qualified name is a function value", "function", f.type()));
        results.add(check(out, "the value calls", "tick 2", f.invoke(GbNumber.integer(2))));
        results.add(check(out, "passes as a callback", "tick 10/tick 20", runTwice(TICK)));
        Map<String, Object> reg = new LinkedHashMap<>();
        reg.put("beat", TICK);
        reg.put("name", LABEL);
        results.add(check(out, "stores in a record", "tick 3",
                GbFunction.invokeMethod(reg, "beat", GbNumber.integer(3))));
        results.add(check(out, "a second one, no arguments", "heartbeat", GbFunction.invokeMethod(reg, "name")));

        // examples/qualified_function_value_test.bas:50-52
        List<GbFunction> table = List.of(TICK, TICK);
        GbFunction beatFn = table.get(0);
        results.add(check(out, "stores in an array", "tick 7", beatFn.invoke(GbNumber.integer(7))));

        // examples/qualified_function_value_test.bas:57-58: a variable named `heartbeat` shadows the library.
        Map<String, Object> heartbeat = new LinkedHashMap<>();
        heartbeat.put("tick", "I am a record field");
        results.add(check(out, "a variable shadows the library", "I am a record field", heartbeat.get("tick")));

        // examples/qualified_function_value_test.bas:60-69
        int badCount = 0;
        for (boolean v : results) {
            if (!v) {
                badCount += 1;
            }
        }
        GbPrint.print(out, "");
        GbPrint.print(out, "checks: " + results.size());
        GbPrint.print(out, "mismatches: " + badCount);
    }

    /** examples/qualified_function_value_test.bas:17-24 */
    static boolean check(PrintStream out, String label, Object expected, Object actual) {
        if (Objects.equals(expected, actual)) {
            GbPrint.print(out, "ok   " + label);
            return true;
        }
        GbPrint.print(out, "MISMATCH " + label + ": expected '" + GbPrint.format(expected) + "', got '"
                + GbPrint.format(actual) + "'");
        return false;
    }

    /** examples/qualified_function_value_test.bas:26-28 */
    static String runTwice(GbFunction cb) {
        return GbPrint.format(cb.invoke(GbNumber.integer(10))) + "/"
                + GbPrint.format(cb.invoke(GbNumber.integer(20)));
    }
}
