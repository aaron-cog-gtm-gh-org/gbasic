package org.gbasic.migration.examples.finio_lab;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.function.IntConsumer;

import org.gbasic.migration.runtime.GbError;
import org.gbasic.migration.runtime.GbNumber;
import org.gbasic.migration.runtime.GbPrint;
import org.gbasic.migration.runtime.GbText;
import org.gbasic.migration.runtime.GbValues;

/**
 * examples/finio_lab/make_nacha.bas: a NACHA-shaped fixed-width file of
 * fabricated type-6 entry details, 94 characters per line.
 * Arguments: [count (default 1000)] [output file (default nacha.txt)].
 */
public final class MakeNacha {
    static final int WIDTH = 94;
    private static final IntConsumer WARNINGS = code -> System.err.println("warning " + code);

    private MakeNacha() {}

    public static void main(String[] args) {
        run(args, Path.of(""));
    }

    /** main(args), with a relative output path resolved against {@code workingDirectory}. */
    static void run(String[] args, Path workingDirectory) {
        GbNumber n = GbNumber.integer(1000);
        if (args.length > 0) {
            n = GbValues.number(args[0]);
        }
        List<String> lines = lines(n);
        String file = "nacha.txt";
        if (args.length > 1) {
            file = args[1];
        }
        String text = String.join("\n", lines);
        Path target = workingDirectory.resolve(file);
        try {
            Files.write(target, (text + "\n").getBytes(StandardCharsets.UTF_8));
        } catch (IOException e) {
            throw new GbError("could not write file: " + file + " (" + e.getMessage() + ")", e);
        }
        GbPrint.print("records " + n + " bytes " + (GbText.len(text) + 1));
    }

    /** make_nacha.bas:28-38: file header, batch header, n entries, control, file control. */
    static List<String> lines(GbNumber n) {
        List<String> lines = new ArrayList<>();
        lines.add(pad("101 021000021 1234567890" + nowStamp(), WIDTH));
        lines.add(pad("5220ACME PAYROLL" + GbText.repeat(" ", 24) + "1234567890PPDPAYROLL", WIDTH));
        long i = 0;
        while (GbNumber.integer(i).compare(n) == GbNumber.Order.LESS) {
            lines.add(entry(i));
            i++;
        }
        lines.add(pad("82200000" + right(n.toString(), 6, "0"), WIDTH));
        lines.add(pad("9999999", WIDTH));
        return lines;
    }

    /** make_nacha.bas:47-63: the 11 fields of an entry detail record. */
    static String entry(long i) {
        GbNumber amount = GbNumber.integer(125000).calculate(GbNumber.Operator.ADD,
                GbNumber.integer(i).calculate(GbNumber.Operator.MULTIPLY, GbNumber.integer(37), WARNINGS), WARNINGS);
        return "6"
                + "22"
                + "02100002"
                + "1"
                + pad("ACCT" + right(Long.toString(i), 9, "0"), 17)
                + right(amount.toString(), 10, "0")
                + pad("EMP" + right(Long.toString(i), 8, "0"), 15)
                + pad("EMPLOYEE " + right(Long.toString(i), 6, "0"), 22)
                + "  "
                + "0"
                + "021000021" + right(Long.toString(i + 1), 6, "0");
    }

    /** _pad: cut to width, or fill with spaces on the right. */
    static String pad(String s, int width) {
        if (GbText.len(s) >= width) {
            return GbText.left(s, width);
        }
        return s + GbText.repeat(" ", width - GbText.len(s));
    }

    /** _right: the last width characters, or fill on the left. */
    static String right(String s, int width, String fill) {
        if (GbText.len(s) >= width) {
            return GbText.right(s, width);
        }
        return GbText.repeat(fill, width - GbText.len(s)) + s;
    }

    /** _now_stamp: fixed, so the file is deterministic. */
    static String nowStamp() {
        return "0000000000000000000000000000000000000000000000";
    }
}
