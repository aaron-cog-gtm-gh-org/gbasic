package org.gbasic.migration.examples;

import java.io.PrintStream;
import org.gbasic.migration.runtime.GbPrint;

public final class InlineIfTest {
    private InlineIfTest() {}

    public static void main(String[] args) {
        if (true) GbPrint.print("inline then");

        if (false) {
            GbPrint.print("bad");
        } else GbPrint.print("block then, inline else");

        if (false) GbPrint.print("bad");
        else GbPrint.print("inline then and else");

        if (false) GbPrint.print("bad");
        else {
            GbPrint.print("inline then, block else");
        }

        long x = 0;
        if (true) x = 7;
        GbPrint.print(x);

        // The else binds to the inner if (inline_if_test.bas:19–22).
        if (true) {
            if (false) GbPrint.print("bad");
            else GbPrint.print("else matches nearest if");
        }

        if (true) announce();
        GbPrint.print(choose(true));
        GbPrint.print(choose(false));
        GbPrint.print(jump(true));
        GbPrint.print(runSubroutine(System.out));

        loop(System.out);
        GbPrint.print("after inline if");
    }

    private static void announce() {
        GbPrint.print("inline call");
    }

    static String choose(boolean flag) {
        if (flag) return "yes";
        else return "no";
    }

    static String jump(boolean flag) {
        if (flag) return "inline goto";
        return "bad";
    }

    static String runSubroutine(PrintStream out) {
        if (true) selected(out);
        return "subroutine done";
    }

    private static void selected(PrintStream out) {
        GbPrint.print(out, "inline gosub");
    }

    static void loop(PrintStream out) {
        long i = 0;
        while (i < 4) {
            i++;
            if (i == 2) continue;
            if (i == 4) break;
            GbPrint.print(out, "loop " + i);
        }
    }
}
