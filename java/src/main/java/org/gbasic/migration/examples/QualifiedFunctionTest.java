package org.gbasic.migration.examples;

import java.util.function.IntConsumer;

import org.gbasic.migration.runtime.GbNumber;
import org.gbasic.migration.runtime.GbPrint;

import static org.gbasic.migration.runtime.GbNumber.Operator.ADD;
import static org.gbasic.migration.runtime.GbNumber.integer;

public final class QualifiedFunctionTest {
    private QualifiedFunctionTest() {}

    public static void main(String[] args) {
        IntConsumer warning = code -> System.err.println("gBASIC warning " + code);
        GbPrint.print(MathLibrary.add(integer(2), integer(3), warning));
        GbPrint.print(WeirdMathLibrary.add(integer(2), integer(3), warning));
    }

    static final class MathLibrary {
        private MathLibrary() {}

        static GbNumber add(GbNumber a, GbNumber b, IntConsumer warning) {
            return a.calculate(ADD, b, warning);
        }
    }

    static final class WeirdMathLibrary {
        private WeirdMathLibrary() {}

        static GbNumber add(GbNumber a, GbNumber b, IntConsumer warning) {
            return a.calculate(ADD, b, warning).calculate(ADD, integer(100), warning);
        }
    }
}
