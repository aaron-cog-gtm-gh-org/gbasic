package org.gbasic.migration.examples;

import java.io.IOException;
import java.io.PrintStream;
import java.nio.file.FileSystemException;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.function.IntConsumer;
import org.gbasic.migration.runtime.GbNumber;
import org.gbasic.migration.runtime.GbPrint;
import org.gbasic.migration.stdlib.Ownership;

import static org.gbasic.migration.runtime.GbValues.num;

public final class Ownership13FTest {
    private static final String Q1 = "examples/fixtures/edgar/f13_infotable_2026q1_sample.xml";
    private static final String Q2 = "examples/fixtures/edgar/f13_infotable_sample.xml";

    private Ownership13FTest() {}

    public static void main(String[] args) {
        try {
            run(Path.of(""), System.out);
        } catch (IOException failure) {
            GbPrint.print(System.err, failure.getMessage());
            System.exit(1);
        }
    }

    static void run(Path root, PrintStream out) throws IOException {
        var q1 = report13f(root, Q1, "2026-04-08");
        var q2 = report13f(root, Q2, "2026-07-02");

        GbPrint.print(out, "== report field-check ==");
        report(out, "q1", q1, warningsAt(15));
        report(out, "q2", q2, warningsAt(17));

        var old = report13f(root, Q2, "2019-02-14");
        GbPrint.print(out, "== normalization ==");
        GbNumber modernValue = (GbNumber) q2.get("value").get(0);
        GbNumber oldValue = (GbNumber) old.get("value").get(0);
        boolean normalized = oldValue.compare(modernValue.calculate(GbNumber.Operator.MULTIPLY, num(1000),
                warningsAt(23))) == GbNumber.Order.EQUAL;
        GbPrint.print(out, "2019-filed value0 == 2026 value0 * 1000 ? " + normalized);

        var real = Ownership.delta(q1, q2);
        GbPrint.print(out, "== real delta q1->q2 ==");
        int ne = 0, nx = 0, nc = 0, nu = 0;
        for (Object status : real.get("status")) {
            switch ((String) status) {
                case "new" -> ne++;
                case "exited" -> nx++;
                case "changed" -> nc++;
                case "unchanged" -> nu++;
                default -> { }
            }
        }
        GbPrint.print(out, "counts new=" + ne + " exited=" + nx + " changed=" + nc + " unchanged=" + nu);
        for (int i = 0; i < real.get("status").size(); i++) {
            if (real.get("status").get(i).equals("exited")) {
                GbPrint.print(out, "exited: " + cell(real, "issuer", i) + " | " + cell(real, "cusip", i)
                        + " | prior_shares=" + cell(real, "prior_shares", i)
                        + " delta_shares=" + cell(real, "delta_shares", i));
            }
        }
        int j = ownershipIndex(real.get("cusip"), "G1151C101");
        GbPrint.print(out, "changed Accenture: prior_shares=" + cell(real, "prior_shares", j)
                + " shares=" + cell(real, "shares", j) + " delta_shares=" + cell(real, "delta_shares", j)
                + " delta_value=" + cell(real, "delta_value", j));

        var prior = Map.of("cusip", List.of("AAA", "BBB", "CCC"), "issuer", List.of("Alpha", "Beta", "Gamma"),
                "value", List.of(num(1000), num(2000), num(3000)), "shares", List.of(num(100), num(200), num(300)));
        var current = Map.of("cusip", List.of("AAA", "CCC", "DDD"), "issuer", List.of("Alpha", "Gamma", "Delta"),
                "value", List.of(num(1500), num(3000), num(4000)), "shares", List.of(num(150), num(300), num(400)));
        var synthetic = Ownership.delta(prior, current);
        GbPrint.print(out, "== synthetic delta ==");
        for (int k = 0; k < synthetic.get("cusip").size(); k++) {
            GbPrint.print(out, cell(synthetic, "cusip", k) + " " + cell(synthetic, "status", k)
                    + " prior_sh=" + cell(synthetic, "prior_shares", k) + " sh=" + cell(synthetic, "shares", k)
                    + " dsh=" + cell(synthetic, "delta_shares", k) + " dval=" + cell(synthetic, "delta_value", k));
        }
    }

    static int ownershipIndex(List<?> values, Object sought) {
        return values.indexOf(sought);
    }

    private static Map<String, List<Object>> report13f(Path root, String source, String filed) throws IOException {
        try {
            return Ownership.report13f(root.resolve(source), filed);
        } catch (FileSystemException failure) {
            throw new IOException("runtime error at examples/../stdlib/ownership.bas:59:9: xml.reader: "
                    + "could not open '" + source + "' as XML", failure);
        }
    }

    private static void report(PrintStream out, String name, Map<String, List<Object>> frame, IntConsumer warnings) {
        GbNumber total = num(0);
        for (Object value : frame.get("value")) {
            total = total.calculate(GbNumber.Operator.ADD, (GbNumber) value, warnings);
        }
        GbPrint.print(out, name + " count=" + frame.get("cusip").size() + " total_value=" + GbPrint.format(total));
        GbPrint.print(out, name + " row0: " + cell(frame, "issuer", 0) + " | " + cell(frame, "cusip", 0)
                + " | " + cell(frame, "value", 0) + " | " + cell(frame, "shares", 0));
    }

    private static String cell(Map<String, List<Object>> frame, String column, int index) {
        return GbPrint.format(frame.get(column).get(index));
    }

    private static IntConsumer warningsAt(int line) {
        return code -> GbPrint.print(System.err, "Warning at examples/ownership_13f_test.bas:" + line
                + ": [" + code + "] exact arithmetic overflowed; result is inexact");
    }
}
