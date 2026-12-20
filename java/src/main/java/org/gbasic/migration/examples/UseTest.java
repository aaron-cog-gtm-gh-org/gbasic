package org.gbasic.migration.examples;

import java.util.Locale;
import java.util.function.IntConsumer;

import org.gbasic.migration.runtime.GbNumber;
import org.gbasic.migration.runtime.GbPrint;

import static org.gbasic.migration.runtime.GbNumber.Operator.ADD;
import static org.gbasic.migration.runtime.GbNumber.integer;

public final class UseTest {
    private UseTest() {}

    public static void main(String[] args) {
        IntConsumer warning = code -> System.err.println("gBASIC warning " + code);
        GbPrint.print(MathLibrary.add(integer(2), integer(3), warning));

        String msg = shout("hello");
        GbPrint.print(msg);
    }

    static final class MathLibrary {
        private MathLibrary() {}

        static GbNumber add(GbNumber a, GbNumber b, IntConsumer warning) {
            return a.calculate(ADD, b, warning);
        }
    }

    static String shout(String value) {
        return value.toUpperCase(Locale.ROOT);
    }
}
