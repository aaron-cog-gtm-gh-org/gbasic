package org.gbasic.migration.examples;

import java.util.function.IntConsumer;
import org.gbasic.migration.runtime.GbPrint;

public final class WhileBreakContinueTest {
    private WhileBreakContinueTest() {}

    public static void main(String[] args) {
        breakBeforeIncrement(GbPrint::print);
        continueAfterIncrement(GbPrint::print);
        nestedFlow(GbPrint::print);
    }

    static void breakBeforeIncrement(IntConsumer print) {
        int i = 0;
        while (true) {
            if (i == 3) {
                break;
            }
            print.accept(i);
            i++;
        }
    }

    static void continueAfterIncrement(IntConsumer print) {
        int i = 0;
        while (i < 5) {
            i++;
            if (i == 3) {
                continue;
            }
            print.accept(i);
        }
    }

    static void nestedFlow(IntConsumer print) {
        int i = 0;
        while (true) {
            i++;
            if (i < 2) {
                continue;
            } else {
                if (i == 4) {
                    break;
                } else {
                    print.accept(i);
                }
            }
        }
    }
}
