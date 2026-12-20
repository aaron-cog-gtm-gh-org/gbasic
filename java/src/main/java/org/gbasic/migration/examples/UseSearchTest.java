package org.gbasic.migration.examples;

import java.io.PrintStream;

import org.gbasic.migration.runtime.GbNumber;
import org.gbasic.migration.runtime.GbPrint;

public final class UseSearchTest {
    /*
     * examples/use_search_test.bas:2 `use math` has no path: the native search of the program's directory
     * resolves examples/library_test.bas and reports the other candidate examples/use_test.bas as warning 2103
     * (src/eval.c:13158-13160). The wording names paths as the native run from the repository root prints them.
     */
    static final String SEARCH_WARNING = "warning: library 'math' resolved to examples/library_test.bas; "
            + "ALSO FOUND and not used: examples/use_test.bas at examples/use_search_test.bas:2:5 [2103]";

    private UseSearchTest() {}

    public static void main(String[] args) {
        run(System.out, System.err);
    }

    static void run(PrintStream out, PrintStream err) {
        GbPrint.print(err, SEARCH_WARNING);
        GbPrint.print(out, LibraryTest.add(GbNumber.integer(10), GbNumber.integer(5)));
    }
}
