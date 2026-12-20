package org.gbasic.migration.examples;

import static org.gbasic.migration.runtime.GbPrint.print;

/**
 * Port of {@code examples/gosub_test.gb}: two {@code gosub}s inside a function, each coming back
 * to the statement after it. Spec: docs/specs/gosub_test.md.
 */
public final class GosubTest {
    private GosubTest() {}

    public static void main(String[] args) {
        print(process()); // :15
    }

    /** :1-13. */
    static boolean process() {
        setup();          // :2
        finish();         // :3
        return true;      // :4
    }

    /** :6-8. */
    private static void setup() {
        print("setup");
    }

    /** :10-12. */
    private static void finish() {
        print("finish");
    }
}
