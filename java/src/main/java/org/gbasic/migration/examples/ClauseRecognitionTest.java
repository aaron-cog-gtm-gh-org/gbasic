package org.gbasic.migration.examples;

import java.util.Locale;
import java.util.Map;
import java.util.regex.Pattern;

import org.gbasic.migration.examples.libs.ClauseProbe;
import org.gbasic.migration.runtime.GbFs;
import org.gbasic.migration.runtime.GbFunction;
import org.gbasic.migration.runtime.GbPrint;

public final class ClauseRecognitionTest {
    private ClauseRecognitionTest() {}

    public static void main(String[] args) {
        int a = 5;
        int b = 2;
        GbPrint.print("-- class A: a parenthesised expression followed by a comparison");
        if ((a - b) > 0) {
            GbPrint.print("if           ok");
        }
        int n = 0;
        while ((a - b) > 99) {
            n++;
        }
        GbPrint.print("while        ok");
        GbPrint.print("return       ok=" + retCompare(a, b));
        GbPrint.print((a - b) > 0);
        boolean c = (a - b) > 0;
        GbPrint.print("assign       ok=" + c);
        String d = "" + ((a - b) > 0);
        GbPrint.print("operator     ok=" + d);
        GbPrint.print("comma        ok=" + twoArgs(1, (a - b) > 0));
        boolean e = ((a - b) > 0);
        GbPrint.print("open paren   ok=" + e);
        if (a > 0) {
            GbPrint.print("bare ident   ok");
        }

        GbPrint.print("-- class B: a call the lookahead cannot see");
        if (ClauseProbe.kind(1).equals("record")) {
            GbPrint.print("qualified    ok");
        }
        var holder = Map.of("m", new GbFunction(new GbFunction.Name("same_file", null), 1,
                call -> sameFile(call.argument(0))));
        if ("record".equals(GbFunction.invokeMethod(holder, "m", 1))) {
            GbPrint.print("method       ok");
        }
        if (sameFile(1).equals("record")) {
            GbPrint.print("same file    ok");
        }
        if (ClauseProbe.kind(1).equals("record")) {
            GbPrint.print("unqual num   ok");
        }
        if (ClauseProbe.kind("q").equals("record")) {
            GbPrint.print("unqual str   ok");
        }
        if (ClauseProbe.kind(ClauseProbe.one(1)).equals("record")) {
            GbPrint.print("unqual nest  ok");
        }

        GbPrint.print("-- clauses that already worked, and must keep working");
        Object filename = GbFs.fileName(new GbFs.FileRef("/tmp/gbasic_clause_probe"));
        GbPrint.print("file ref     ok=" + (filename instanceof String));
        String t = "  hi  ".trim();
        GbPrint.print("trimmed      ok=[" + t + "]");
        GbPrint.print("split        ok=" + split("a,b,c", ",").length);
        GbPrint.print("split esc    ok=" + split("one\ntwo", "\n").length);
        if (caseless("Joe Barnes", "joe barnes")) {
            GbPrint.print("compare      ok");
        }
        String[] arr = {"  x  "};
        arr[0] = arr[0].trim();
        GbPrint.print("index target ok=[" + arr[0] + "]");

        GbPrint.print("-- the {...} lens form, including multiple arguments");
        if (wrap("x", "L", "T", "xLT")) {
            GbPrint.print("lens 2 args  ok");
        }
        if (wrap("x", "L,R", "T", "xL,RT")) {
            GbPrint.print("comma in arg ok");
        }
        if (wrap("x", "A\"B", "T", "xA\"BT")) {
            GbPrint.print("quote in arg ok");
        }
    }

    private static String sameFile(Object x) {
        return "record";
    }

    static boolean retCompare(int a, int b) {
        return (a - b) > 0;
    }

    private static boolean twoArgs(int x, boolean y) {
        return y;
    }

    private static String[] split(String text, String separator) {
        return text.split(Pattern.quote(separator), -1);
    }

    static boolean caseless(String left, String right) {
        return left.toLowerCase(Locale.ROOT).equals(right.toLowerCase(Locale.ROOT));
    }

    static boolean wrap(String left, String a, String b, String right) {
        return (left + a + b).equals(right);
    }
}
