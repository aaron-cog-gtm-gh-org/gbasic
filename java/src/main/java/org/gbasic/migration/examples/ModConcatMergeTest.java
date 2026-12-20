package org.gbasic.migration.examples;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.gbasic.migration.runtime.GbNumber;

import static org.gbasic.migration.runtime.GbNumber.integer;
import static org.gbasic.migration.runtime.GbPrint.format;
import static org.gbasic.migration.runtime.GbPrint.print;

public final class ModConcatMergeTest {
    private ModConcatMergeTest() {}

    public static void main(String[] args) {
        print("-- mod: FLOORED, so the result takes the sign of the DIVISOR");
        print(mod(integer(7), integer(3)) + " " + mod(integer(-7), integer(3)) + " "
                + mod(integer(7), integer(-3)) + " " + mod(integer(-7), integer(-3)));
        print("cyclic indexing is the point: " + mod(integer(-1), integer(5)));
        print("reals: " + mod(GbNumber.parse("7.5"), integer(2)));
        double handRolled = -7 - Math.floor(-7.0 / 3) * 3;
        print("matches the hand-rolled idiom: " + (mod(integer(-7), integer(3)).doubleValue() == handRolled));

        print("");
        print("-- concat: arrays, variadic, a NEW array");
        List<Integer> a = List.of(1, 2);
        List<Integer> b = List.of(3);
        List<Integer> c = concat(a, b, List.of(4, 5));
        print(format(c));
        print("sources untouched: " + format(a) + format(b));
        print("empty pieces are fine: " + format(concat(List.of(), List.of(1), List.of())));
        print("one argument is a copy: " + format(concat(a)));

        print("");
        print("-- merge: records, variadic, LATER WINS, a NEW record");
        Map<String, Integer> x = new LinkedHashMap<>();
        x.put("a", 1);
        x.put("b", 2);
        Map<String, Integer> y = new LinkedHashMap<>();
        y.put("b", 20);
        y.put("c", 3);
        Map<String, Integer> m = merge(x, y);
        print("a=" + m.get("a") + " b=" + m.get("b") + " c=" + m.get("c"));
        print("sources untouched: b=" + x.get("b"));
        print("three-way: " + merge(Map.of("k", 1), Map.of("k", 2), Map.of("k", 3)).get("k"));

        print("");
        print("-- and the thing merge was logged for: composing onto a library result");
        Map<String, Object> base = new LinkedHashMap<>();
        base.put("status", 200);
        base.put("body", "ok");
        Map<String, Object> full = merge(base, Map.of("id", 7));
        print("status=" + full.get("status") + " id=" + full.get("id"));
    }

    static GbNumber mod(GbNumber a, GbNumber b) {
        if (b.doubleValue() == 0) {
            throw new ArithmeticException("mod by zero");
        }
        if (a.kind() == GbNumber.Kind.INTEGER && b.kind() == GbNumber.Kind.INTEGER) {
            return integer(Math.floorMod(a.exactValue().longValueExact(), b.exactValue().longValueExact()));
        }
        double x = a.doubleValue();
        double y = b.doubleValue();
        return GbNumber.inexact(x - Math.floor(x / y) * y);
    }

    @SafeVarargs
    static <T> List<T> concat(List<T> first, List<T>... rest) {
        List<T> result = new ArrayList<>(first);
        for (List<T> part : rest) {
            result.addAll(part);
        }
        return result;
    }

    @SafeVarargs
    static <T> Map<String, T> merge(Map<String, T> first, Map<String, T>... rest) {
        Map<String, T> result = new LinkedHashMap<>(first);
        for (Map<String, T> part : rest) {
            result.putAll(part);
        }
        return result;
    }
}
