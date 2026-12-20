package org.gbasic.migration.examples;

import java.io.PrintStream;
import java.util.Locale;
import java.util.function.BiPredicate;

import org.gbasic.migration.runtime.GbPrint;

public final class QualifiedModifierTest {
    private QualifiedModifierTest() {}

    public static void main(String[] args) {
        printMatches(System.out, "Joe", "joe");
    }

    static void printMatches(PrintStream out, String name, String expected) {
        if (TextLibrary.caseless(name, String::equals, expected)) {
            GbPrint.print(out, "text match");
        }
        if (StrictTextLibrary.caseless(name, String::equals, expected)) {
            GbPrint.print(out, "strict match");
        }
    }

    private static final class TextLibrary {
        private TextLibrary() {}

        static boolean caseless(String left, BiPredicate<String, String> operator, String right) {
            return operator.test(left.toLowerCase(Locale.ROOT), right.toLowerCase(Locale.ROOT));
        }
    }

    private static final class StrictTextLibrary {
        private StrictTextLibrary() {}

        static boolean caseless(String left, BiPredicate<String, String> operator, String right) {
            // examples/qualified_modifier_test.bas:8–10 uses equality regardless of the caller's operator.
            return left.equals(right);
        }
    }
}
