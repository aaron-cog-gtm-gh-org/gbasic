package org.gbasic.migration.examples;

import java.io.IOException;
import java.io.PrintStream;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import org.gbasic.migration.runtime.GbFiles;
import org.gbasic.migration.runtime.GbNumber;
import org.gbasic.migration.runtime.GbPrint;
import org.gbasic.migration.runtime.GbSerialization;
import org.gbasic.migration.stdlib.Frame;

import static org.gbasic.migration.runtime.GbPrint.Missing.UNKNOWN;
import static org.gbasic.migration.runtime.GbValues.num;

public final class StatsFrameTest {
    private static final String SOURCE = "examples/stats_frame_test.bas";
    private static final String INPUT = "examples/tmp_frame_in.csv";
    private static final String OUTPUT = "examples/tmp_frame_out.csv";

    private StatsFrameTest() {}

    public static void main(String[] args) {
        try {
            run(Path.of(""), System.out, System.err);
        } catch (IOException failure) {
            GbPrint.print(System.err, failure.getMessage());
            System.exit(1);
        }
    }

    static void run(Path root, PrintStream out, PrintStream err) throws IOException {
        var fields = new LinkedHashMap<String, List<?>>();
        fields.put("name", List.of("Ada", "Grace", "Alan", "Ada"));
        fields.put("age", List.of(num(36), num(45), num(17), num(36)));
        fields.put("city", List.of("NYC", "LA", "NYC", "NYC"));
        var people = new Frame(fields);

        line(out, "shape", people.shape());
        line(out, "columns", String.join(",", people.columns()));
        line(out, "dtypes", dtypes(people));
        line(out, "head2", people.head(2).values());
        var rows = people.toRows();
        line(out, "row0", rows.get(0));
        line(out, "roundtrip", GbSerialization.serialize(Frame.fromRows(rows).values())
                .equals(GbSerialization.serialize(people.values())));

        line(out, "select", people.select(List.of("name", "age")).values());
        line(out, "drop", people.drop(List.of("city")).values());
        line(out, "rename", String.join(",", people.rename(Map.of("age", "years")).columns()));
        line(out, "filter", people.filter(StatsFrameTest::adult).values());
        line(out, "with_col", people.withColumn("decade", StatsFrameTest::decade).values().get("decade"));
        line(out, "intact", people.values().containsKey("decade"));

        var missingFields = new LinkedHashMap<String, List<?>>();
        missingFields.put("a", List.of(num(1), UNKNOWN, num(3)));
        missingFields.put("b", List.of("x", "y", UNKNOWN));
        var missing = new Frame(missingFields);
        line(out, "fill", missing.fillMissing("a", num(0)).values().get("a"));
        line(out, "dropna", missing.dropMissing().values());
        line(out, "coerce", new Frame(Map.of("v", List.of("1", "2", "bad")))
                .coerce("v", "number").values().get("v"));

        line(out, "dedupe", people.dedupe().shape());
        line(out, "sorted", people.sortBy("age").values().get("age"));
        var aggregations = new LinkedHashMap<String, Function<Frame, Object>>();
        aggregations.put("n", group -> num(group.values().get("age").size()));
        aggregations.put("max_age", group -> group.values().get("age").stream()
                .map(GbNumber.class::cast)
                .max((a, b) -> switch (a.compare(b)) {
                    case LESS -> -1;
                    case GREATER -> 1;
                    default -> 0;
                }).orElseThrow());
        line(out, "summarize", people.summarize("city", aggregations).values());

        var left = new LinkedHashMap<String, List<?>>();
        left.put("id", List.of(num(1), num(2), num(3)));
        left.put("name", List.of("Ada", "Bob", "Cy"));
        var right = new LinkedHashMap<String, List<?>>();
        right.put("id", List.of(num(2), num(3), num(3)));
        right.put("score", List.of(num(88), num(90), num(91)));
        line(out, "join", new Frame(left).join(new Frame(right), "id").values());

        var files = new GbFiles(root, SOURCE, 5);
        files.write(INPUT, "name,age,zip,score\nAda,36,07030,9.5\nGrace,45,10001,\nAlan,,90210,7.0\n", 71);
        Frame df = Frame.readCsv(root.resolve(INPUT));
        line(out, "csv_dtypes", dtypes(df));
        line(out, "csv_age", df.values().get("age"));
        line(out, "csv_zip", df.values().get("zip"));
        line(out, "csv_score", df.values().get("score"));
        df.writeCsv(root.resolve(OUTPUT));
        discardedResult(err, "write_csv", 79);
        line(out, "csv_roundtrip", equalColumns(Frame.readCsv(root.resolve(OUTPUT)), df));

        GbPrint.print(out, "--- show ---");
        df.select(List.of("name", "age", "score")).show(out);
        discardedResult(err, "show", 88);
        files.delete(INPUT, 93);
        files.delete(OUTPUT, 94);
    }

    private static Map<String, String> dtypes(Frame frame) {
        var types = new LinkedHashMap<>(frame.dtypes());
        types.replaceAll((name, type) -> type.equals("text") ? "string" : type);
        return types;
    }

    private static void discardedResult(PrintStream err, String name, int line) {
        GbPrint.print(err, "warning: the result of '" + name + "' is discarded; a function that updates "
                + "a value it was given changes its own copy and returns it, so dropping the result loses the update"
                + " (assign it, or end a function called for its effects with `return nothing`) at "
                + SOURCE + ":" + line + ":5 [2101]");
    }

    private static boolean adult(Map<String, Object> row) {
        GbNumber.Order order = ((GbNumber) row.get("age")).compare(num(18));
        return order == GbNumber.Order.EQUAL || order == GbNumber.Order.GREATER;
    }

    private static GbNumber decade(Map<String, Object> row) {
        GbNumber perTen = ((GbNumber) row.get("age")).divide(num(10));
        return num((long) Math.floor(perTen.doubleValue()) * 10);
    }

    private static boolean equalColumns(Frame a, Frame b) {
        if (!a.shape().equals(b.shape()) || !a.columns().equals(b.columns())) return false;
        for (String name : a.columns()) {
            var left = a.values().get(name);
            var right = b.values().get(name);
            for (int i = 0; i < left.size(); i++) {
                Object x = left.get(i);
                Object y = right.get(i);
                if (x instanceof GbNumber nx && y instanceof GbNumber ny) {
                    if (nx.compare(ny) != GbNumber.Order.EQUAL) return false;
                } else if (!x.equals(y)) {
                    return false;
                }
            }
        }
        return true;
    }

    private static void line(PrintStream out, String label, Object value) {
        GbPrint.print(out, label + " " + GbPrint.format(value));
    }
}
