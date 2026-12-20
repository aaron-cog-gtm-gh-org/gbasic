package org.gbasic.migration.examples;

import org.gbasic.migration.runtime.GbNumber;
import org.gbasic.migration.runtime.GbPrint;
import org.gbasic.migration.runtime.GbRecord;
import org.gbasic.migration.runtime.GbRecord.Field;
import org.gbasic.migration.runtime.GbRecord.Method;

public final class ThisMethodTest {
    private ThisMethodTest() {}

    private static GbNumber multiply(GbNumber left, GbNumber right) {
        return left.calculate(GbNumber.Operator.MULTIPLY, right,
                code -> System.err.println("warning " + code + " (exactness): product lost exactness"));
    }

    private static Object area(GbRecord receiver, Object... args) {
        return multiply((GbNumber) receiver.get("width"), (GbNumber) receiver.get("height"));
    }

    private static Object describe(GbRecord receiver, Object... args) {
        return receiver.get("label") + " area=" + GbPrint.format(receiver.call("area"));
    }

    private static Object scaled(GbRecord receiver, Object... args) {
        return multiply((GbNumber) receiver.call("area"), (GbNumber) args[0]);
    }

    static GbRecord rectangle(String label, long width, long height) {
        return GbRecord.of(new Field("label", label),
                new Field("width", GbNumber.integer(width)), new Field("height", GbNumber.integer(height)),
                new Field("area", (Method) ThisMethodTest::area),
                new Field("describe", (Method) ThisMethodTest::describe));
    }

    static GbRecord addScaled(GbRecord receiver) {
        return receiver.with("scaled", (Method) ThisMethodTest::scaled);
    }

    public static void main(String[] args) {
        GbRecord box = addScaled(rectangle("box", 4, 3));
        GbPrint.print(box.call("area"));
        GbPrint.print(box.call("describe"));
        GbPrint.print(box.call("scaled", GbNumber.integer(10)));

        GbRecord other = rectangle("tile", 2, 5);
        GbPrint.print(other.call("describe"));
    }
}
