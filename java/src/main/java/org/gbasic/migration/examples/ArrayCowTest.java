package org.gbasic.migration.examples;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.gbasic.migration.runtime.GbNumber;
import org.gbasic.migration.runtime.GbSerialization;

import static org.gbasic.migration.runtime.GbArrays.*;
import static org.gbasic.migration.runtime.GbNumber.Operator.ADD;
import static org.gbasic.migration.runtime.GbNumber.Operator.MULTIPLY;
import static org.gbasic.migration.runtime.GbNumber.integer;
import static org.gbasic.migration.runtime.GbPrint.print;

public final class ArrayCowTest {
    private ArrayCowTest() {}

    private record Row(GbNumber v) {}
    private record Group(List<GbNumber> rows, String tag) {}

    static List<GbNumber> nums(long... values) {
        List<GbNumber> result = new ArrayList<>(values.length);
        for (long value : values) {
            result.add(integer(value));
        }
        return result;
    }

    static List<List<GbNumber>> nestedArrays() {
        return copy(List.of(nums(1, 2), nums(3, 4)));
    }

    static GbNumber readFirst(List<GbNumber> arr) {
        return arr.get(0);
    }

    static GbNumber mutateFirst(List<GbNumber> arr) {
        var local = copy(arr);
        local.set(0, integer(42));
        return local.get(0);
    }

    static List<GbNumber> makeArray() {
        return nums(0, 0, 0);
    }

    private static void warn(int code) {
        System.err.println("warning " + code);
    }

    public static void main(String[] args) {
        System.err.println("warning: this changes `arr`, a COPY of what the caller passed "
                + "(a function gets its own copy of a record or array), and `mutate_first` never hands "
                + "`arr` back afterwards -- the change is lost when it returns. Return it (`return arr`) "
                + "and assign it at the call (`x = mutate_first(x)`). at examples/array_cow_test.bas:12:5 [2125]");
        var a = nums(1, 2, 3);
        var b = copy(a);
        b.set(0, integer(99));
        print("assign: a=" + join(a, ",") + " b=" + join(b, ","));

        var x = nums(10, 20, 30);
        var y = copy(x);
        var z = copy(x);
        y.set(1, integer(200));
        print("aliases: x=" + join(x, ",") + " y=" + join(y, ",") + " z=" + join(z, ","));

        var u = nums(0, 0, 0);
        u.set(0, integer(1));
        u.set(1, integer(2));
        u.set(2, integer(3));
        print("unique: u=" + join(u, ","));

        var n1 = nestedArrays();
        var n2 = copy(n1);
        n2.set(0, copy(n2.get(0)));
        n2.get(0).set(0, integer(77));
        print("nested: n1[0][0]=" + n1.get(0).get(0) + " n2[0][0]=" + n2.get(0).get(0));
        print("nested deep: n1[1][1]=" + n1.get(1).get(1) + " n2[1][1]=" + n2.get(1).get(1));

        var r1 = List.of(new Row(integer(1)), new Row(integer(2)));
        var r2 = copy(r1);
        r2.set(0, new Row(integer(55)));
        print("arr-of-rec: r1[0].v=" + r1.get(0).v() + " r2[0].v=" + r2.get(0).v());

        var rec1 = new Group(nums(1, 2, 3), "t");
        var rec2 = new Group(copy(rec1.rows()), rec1.tag());
        rec2.rows().set(0, integer(88));
        print("rec-arr: rec1.rows[0]=" + rec1.rows().get(0) + " rec2.rows[0]=" + rec2.rows().get(0));

        var c = nums(1, 2, 3);
        print("arg read: first=" + readFirst(c) + " c[0]=" + c.get(0));

        var d = nums(1, 2, 3);
        var mutated = mutateFirst(d);
        print("arg mutate: d[0]=" + d.get(0) + " returned=" + mutated);

        var made = makeArray();
        made.set(0, integer(9));
        var again = makeArray();
        print("return: made[0]=" + made.get(0) + " fresh[0]=" + again.get(0));

        var e = nums(1, 2);
        var f = copy(e);
        append(e, integer(3));
        print("append bare: e=" + join(e, ",") + " f=" + join(f, ","));

        var g = nums(1, 2);
        var h = copy(g);
        var gg = copy(append(g, integer(3)));
        print("append assign: g=" + join(g, ",") + " h=" + join(h, ",") + " gg=" + join(gg, ","));

        var grow = nums();
        var gi = integer(0);
        while (gi.compare(integer(10)) == GbNumber.Order.LESS) {
            grow = append(grow, gi.calculate(MULTIPLY, gi, ArrayCowTest::warn));
            gi = gi.calculate(ADD, integer(1), ArrayCowTest::warn);
        }
        print("grow count=" + grow.size() + " grow[9]=" + grow.get(9) + " grow[0]=" + grow.get(0));

        var iv = nums(1, 2, 4);
        var ivc = copy(iv);
        insert(iv, 2, integer(3));
        print("insert: iv=" + join(iv, ",") + " ivc=" + join(ivc, ","));
        var rm = nums(1, 2, 3, 4);
        var rmc = copy(rm);
        remove(rm, 1);
        print("remove: rm=" + join(rm, ",") + " rmc=" + join(rmc, ","));

        var sv = nums(3, 1, 2);
        var svc = copy(sv);
        sort(sv);
        print("sort: sv=" + join(sv, ",") + " svc=" + join(svc, ","));
        var rv = nums(1, 2, 3);
        var rvc = copy(rv);
        reverse(rv);
        print("reverse: rv=" + join(rv, ",") + " rvc=" + join(rvc, ","));

        var it = List.of(new Row(integer(1)), new Row(integer(2)), new Row(integer(3)));
        var sum = integer(0);
        for (var item : it) {
            item = new Row(item.v().calculate(ADD, integer(100), ArrayCowTest::warn));
            sum = sum.calculate(ADD, item.v(), ArrayCowTest::warn);
        }
        print("iter: sum=" + sum + " it[0].v=" + it.get(0).v());

        var eqa = nums(1, 2, 3);
        var eqb = nums(1, 2, 3);
        var eqc = copy(eqa);
        print("equal: distinct=" + structurallyEqual(eqa, eqb) + " aliased=" + structurallyEqual(eqa, eqc));

        var ser = GbSerialization.serialize(List.of(integer(1), nums(2, 3), Map.of("k", integer(4))));
        var back = GbSerialization.deserializeArray(ser);
        back.set(0, integer(100));
        var nested = (List<?>) back.get(1);
        var record = (Map<?, ?>) back.get(2);
        print("ser: count=" + back.size() + " nested=" + nested.get(1) + " rec=" + record.get("k"));
    }
}
