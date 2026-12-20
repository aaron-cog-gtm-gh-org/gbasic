package org.gbasic.migration.examples;

import org.gbasic.migration.runtime.GbNumber;
import org.gbasic.migration.runtime.GbPrint;
import org.gbasic.migration.runtime.GbStrings;

public final class LoadTest {
    private LoadTest() {}

    private static final class MathLibrary {
        private static GbNumber add(GbNumber a, GbNumber b) {
            return a.calculate(GbNumber.Operator.ADD, b,
                    code -> System.err.println("warning " + code + " at examples/load_test.bas:3"));
        }
    }

    static final class TextLibrary {
        static String shout(Object value) {
            return GbStrings.upper(value);
        }
    }

    public static void main(String[] args) {
        // examples/load_test.bas:1-15: both declarations are local to this source file.
        GbPrint.print(MathLibrary.add(GbNumber.integer(2), GbNumber.integer(3)));
        String msg = TextLibrary.shout("hello");
        GbPrint.print(msg);
    }
}
