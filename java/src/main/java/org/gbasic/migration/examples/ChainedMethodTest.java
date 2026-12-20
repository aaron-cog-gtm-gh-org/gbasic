package org.gbasic.migration.examples;

import org.gbasic.migration.runtime.GbNumber;

import static org.gbasic.migration.runtime.GbNumber.Operator.MULTIPLY;
import static org.gbasic.migration.runtime.GbNumber.integer;
import static org.gbasic.migration.runtime.GbPrint.print;

public final class ChainedMethodTest {
    private long count;

    record Box(GbNumber w, GbNumber h, String tag) {
        GbNumber area() {
            return w.calculate(MULTIPLY, h, code -> System.err.println("warning " + code));
        }

        String label() {
            return tag + "=" + this.area();
        }
    }

    private record Outer(Box inner) {}

    static Box makeBox(GbNumber side) {
        return new Box(side, side, "sq");
    }

    Box bump() {
        count++;
        return new Box(integer(10), integer(1), "x");
    }

    long count() {
        return count;
    }

    public static void main(String[] args) {
        var outer = new Outer(new Box(integer(4), integer(3), "r"));
        print(outer.inner().area());
        print(outer.inner().label());

        var boxes = new Box[]{new Box(integer(2), integer(5), "a")};
        print(boxes[0].area());

        print(makeBox(integer(6)).area());
        print(makeBox(integer(3)).label());

        var run = new ChainedMethodTest();
        print(run.bump().area());
        print(run.count());
    }
}
