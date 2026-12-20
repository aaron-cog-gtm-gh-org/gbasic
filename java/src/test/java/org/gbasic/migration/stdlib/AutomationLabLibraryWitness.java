package org.gbasic.migration.stdlib;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import org.gbasic.migration.examples.edgar.MonitorAlerts;
import org.gbasic.migration.runtime.GbNumber;
import org.gbasic.migration.runtime.GbPrint;
import org.gbasic.migration.runtime.GbRuntimeException;
import org.gbasic.migration.runtime.Money;

import static org.gbasic.migration.runtime.GbPrint.Missing.UNKNOWN;
import static org.gbasic.migration.runtime.GbValues.record;

public final class AutomationLabLibraryWitness {
    private AutomationLabLibraryWitness() {}

    public static void main(String[] args) throws Exception {
        int status = run(args);
        if (status != 0) System.exit(status);
    }

    static int run(String[] args) throws Exception {
        try {
            invoke(args);
            return 0;
        } catch (Finio.ReadException e) {
            return fail(e.source(), e.line(), e.column(), e.getMessage());
        } catch (GbRuntimeException e) {
            System.err.println(e.diagnostic());
            return 1;
        }
    }

    private static int fail(String source, int line, int column, String message) {
        System.err.printf("runtime error at %s:%d:%d: %s%n", source, line, column, message);
        return 1;
    }

    private static void invoke(String[] args) throws Exception {
        switch (args[0]) {
            case "monitor" -> monitor();
            case "pain" -> totals(Path.of(args[1]));
            case "write" -> {
                Finio.Document doc;
                try {
                    doc = read(Path.of(args[1]));
                } catch (GbRuntimeException e) {
                    throw e.addCallerFrame(new GbRuntimeException.Frame("main", null,
                            "java/src/test/resources/wave-2-08-pain-write.bas", 6, 5));
                }
                Finio.writeFile(registry(), doc, Path.of(args[2]));
            }
            case "analytics" -> analytics();
            default -> throw new IllegalArgumentException(args[0]);
        }
    }

    static Finio.Document read(Path path) throws Exception {
        return Finio.readFile(registry(), path, Map.of());
    }

    static Finio.Registry registry() { return Finio.registry(List.of(FinioPain001.adapter())); }

    private static void totals(Path path) throws Exception {
        Finio.Document doc = read(path);
        List<?> blocks = (List<?>) ((Map<?, ?>) doc.entities()).get("blocks");
        Money total = null;
        int count = 0;
        for (int i = 0; i < blocks.size(); i++) {
            @SuppressWarnings("unchecked") var b = (Map<String, ?>) blocks.get(i);
            var result = FinioPain001.blockTotal((List<?>) doc.records(), b);
            Money sum = (Money) result.get("total");
            int n = ((List<?>) b.get("transactions")).size();
            GbPrint.print("B" + i + " " + sum.text(2) + " " + n);
            total = total == null ? sum : total.add(sum);
            count += n;
        }
        GbPrint.print("M" + total.text(2) + " " + count);
    }

    private static void monitor() {
        MonitorAlerts.load();
        var queue = new ArrayList<Map<String, Object>>();
        var alerted = new HashSet<String>();
        int critical = 0, warning = 0;
        GbPrint.print("== EDGAR monitor: synthetic filing stream ==");
        String[][] fixtures = {
            {"10-K", "2024-02-28", "000003", "2023-12-31", ""},
            {"8-K", "2024-04-20", "000007", "", "4.02,9.01"},
            {"NT 10-K", "2024-05-10", "000001", "2024-03-31", ""},
            {"8-K", "2024-05-01", "000011", "", "5.02"},
            {"8-K", "2024-05-20", "000012", "", "5.02,9.01"}
        };
        for (String[] row : fixtures) {
            queue.add(record("form", row[0], "filed", row[1], "accession", "0000000000-24-" + row[2],
                    "period", row[3], "items", row[4]));
            var events = MonitorAlerts.classify(queue);
            for (int i = 0; i < events.get("kind").size(); i++) {
                if (!alerted.add(MonitorAlerts.key(events, i))) continue;
                if ("critical".equals(MonitorAlerts.severity((String) events.get("kind").get(i)))) {
                    GbPrint.print("[CRITICAL] " + MonitorAlerts.line(events, i));
                    critical++;
                } else {
                    GbPrint.print("[WARNING]  " + MonitorAlerts.line(events, i));
                    warning++;
                }
            }
        }
        GbPrint.print("== totals ==");
        GbPrint.print("critical: " + critical + " warning: " + warning);
    }

    static List<Map<String, Object>> decimalBins() {
        return Scoring.binNumeric(List.of(GbNumber.parse("0.99999999999999999"), GbNumber.parse("1.00000000000000001")),
                List.of(1, 0), List.of(1));
    }

    static Map<String, Object> quantity(Object high) {
        Function<GbNumber, Object> model = b -> b.doubleValue() >= -1 ? UNKNOWN
                : Decision.binary(10 * b.doubleValue() / (1 + b.doubleValue()));
        return Decision.quantity(record("parameter", record("estimate", -2, "low", -3, "high", high),
                "map", model, "model", "price"));
    }

    static Frame frame() {
        var rows = new ArrayList<Map<String, Object>>();
        int[] deltas = {-40, 1, 2, 3, 4};
        for (int i = 0; i < deltas.length; i++) {
            rows.add(record("cell", Integer.toString(i), "p", "old", "v", 100, "other", 50));
            rows.add(record("cell", Integer.toString(i), "p", "new", "v", 100 + deltas[i], "other", 50 + deltas[i]));
        }
        return Frame.fromRows(rows);
    }

    static Map<String, Object> insightSpec(String nullKind) {
        return record("measure", "v", "period", "p", "baseline", "old", "current", "new", "dimensions", List.of("cell"),
                "comparison", "period_over_period", "null", nullKind, "associations", List.of("other"));
    }

    private static void analytics() {
        GbPrint.print(Scoring.auc(List.of(Long.MAX_VALUE - 1, Long.MAX_VALUE), List.of(1, 0)));
        GbPrint.print(decimalBins());
        GbPrint.print(Scoring.psi(List.of(2147483648L, 2147483649L), List.of(2147483648L, 2147483649L)));
        GbPrint.print(Scoring.psi(List.of(Long.MAX_VALUE, 1), List.of(Long.MAX_VALUE, 1)));
        GbPrint.print(quantity(GbNumber.parse("-1.5")));
        GbPrint.print(quantity(-1));
        var f = Insight.explainChange(frame(), insightSpec("siblings"));
        for (String key : List.of("observation", "search", "strength", "associations")) GbPrint.print(f.get(key));
        var h1 = Reasoning.hypothesis(record("name", "first", "predicts", record("cell", "0"), "discriminator", "test one"));
        var h2 = Reasoning.hypothesis(record("name", "second", "predicts", record("cell", "0"), "discriminator", "test two"));
        GbPrint.print(Insight.weigh(f, List.of(h1, h2)));
        var spec = insightSpec("siblings_permuted");
        spec.put("max_causes", 2);
        GbPrint.print(Insight.explainChange(frame(), spec).get("strength"));
    }
}
