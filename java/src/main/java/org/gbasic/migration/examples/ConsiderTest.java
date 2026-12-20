package org.gbasic.migration.examples;

import static org.gbasic.migration.runtime.GbPrint.print;

/**
 * Port of {@code examples/consider_test.bas}. A {@code consider} block runs the FIRST arm whose
 * value equals the subject, else its {@code else} arm (if any); a {@code break} inside it leaves
 * only the consider block, never an enclosing loop. Spec: docs/specs/consider_test.md.
 */
public final class ConsiderTest {
    private ConsiderTest() {}

    public static void main(String[] args) {
        considerCommand("look");      // :1-9
        considerCommand("inventory"); // :11-19
        considerCommand("dance");     // :21-29
        considerSame("same");         // :31-39
        considerStop("stop");         // :41-49
        print("after consider");      // :50

        long i = 0;                   // :52
        while (i < 2) {               // :53
            considerLoopValue(i);     // :54-61
            print("loop continues");  // :62
            i = i + 1;                // :63
        }

        considerChoice(2);            // :66-74
        considerFlag(true);           // :76-82
    }

    /** :2-9 (and the identical blocks at :12-19, :22-29). */
    static void considerCommand(String command) {
        if (command.equals("look")) {
            print("look");
        } else if (command.equals("inventory")) {
            print("inventory");
        } else {
            print("unknown");
        }
    }

    /** :32-39: two arms with the same value; only the first matching arm runs. */
    static void considerSame(String command) {
        if (command.equals("same")) {
            print("first");
        } else if (command.equals("same")) {
            print("second");
        } else {
            print("none");
        }
    }

    /** :42-49: {@code break} at :45 leaves the consider block; :46 is unreachable. */
    static void considerStop(String command) {
        consider:
        {
            if (command.equals("stop")) {
                print("before break");
                break consider;
            } else {
                print("not stop");
            }
        }
    }

    /** :54-61: the {@code break} at :57 leaves the consider block, not the {@code while}; :58 is unreachable. */
    static void considerLoopValue(long i) {
        consider:
        {
            if (i == 0) {
                print("zero");
                break consider;
            } else {
                print("other");
            }
        }
    }

    /** :67-74. */
    static void considerChoice(long choice) {
        if (choice == 1) {
            print("one");
        } else if (choice == 2) {
            print("two");
        } else {
            print("number unknown");
        }
    }

    /** :77-82: no {@code else}, so an unmatched subject prints nothing. */
    static void considerFlag(boolean flag) {
        if (flag == false) {
            print("false");
        } else if (flag == true) {
            print("true");
        }
    }
}
