package org.gbasic.migration.examples;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import org.gbasic.migration.runtime.GbCodec;
import org.gbasic.migration.runtime.GbError;
import org.gbasic.migration.runtime.GbFiles;
import org.gbasic.migration.runtime.GbPrint;
import org.gbasic.migration.stdlib.Fundamentals;

import static org.gbasic.migration.runtime.GbPrint.Missing.UNKNOWN;

public final class FundamentalsSeriesTest {
    private static final String SOURCE = "examples/fundamentals_series_test.bas";

    private FundamentalsSeriesTest() {}

    public static void main(String[] args) {
        try {
            run();
        } catch (GbError failure) {
            GbPrint.print(System.err, failure.getMessage());
            System.exit(1);
        }
    }

    private static void run() {
        var aapl = loadFacts("0000320193", SOURCE, 28, 34);
        var jpm = loadFacts("0000019617", SOURCE, 28, 35);
        var crox = loadFacts("0001334036", SOURCE, 28, 36);
        var names = List.of("AAPL", "JPM", "CROX");
        var filers = List.of(aapl, jpm, crox);
        for (String concept : List.of("revenue", "net_income", "total_assets")) {
            for (int i = 0; i < filers.size(); i++) {
                var s = frame(Fundamentals.series(filers.get(i), concept));
                int latest = latestFy(s);
                GbPrint.print(concept + " " + names.get(i) + " rows=" + s.get("value").size()
                        + " fy_end=" + at(s, "end", latest, "") + " fy_val=" + at(s, "value", latest, UNKNOWN));
            }
        }

        var ni = frame(Fundamentals.series(aapl, "net_income"));
        var asFiled = frame(Fundamentals.seriesAsFiled(aapl, "net_income"));
        GbPrint.print("dedup rows_deduped=" + ni.get("value").size() + " rows_as_filed=" + asFiled.get("value").size());
        int hit = -1;
        for (int i = 0; i < ni.get("end").size(); i++) {
            if (ni.get("end").get(i).equals("2007-09-29") && ni.get("fp").get(i).equals("FY")) {
                hit = i;
            }
        }
        GbPrint.print("dedup fy2007_val=" + ni.get("value").get(hit) + " accn=" + ni.get("accession").get(hit));
        GbPrint.print("jpm operating_income unknown=" + (Fundamentals.series(jpm, "operating_income") == UNKNOWN));
        GbPrint.print("unmapped concept unknown=" + (Fundamentals.series(aapl, "not_a_real_concept") == UNKNOWN));
    }

    static int latestFy(Map<String, ? extends List<?>> frame) {
        String bestEnd = "";
        int best = -1;
        for (int i = 0; i < frame.get("end").size(); i++) {
            String end = (String) frame.get("end").get(i);
            if ("FY".equals(frame.get("fp").get(i)) && end.compareTo(bestEnd) > 0) {
                bestEnd = end;
                best = i;
            }
        }
        return best;
    }

    static Object at(Map<String, ? extends List<?>> frame, String column, int index, Object fallback) {
        return index < 0 ? fallback : frame.get(column).get(index);
    }

    @SuppressWarnings("unchecked")
    static Map<String, List<Object>> frame(Object value) {
        return (Map<String, List<Object>>) value;
    }

    @SuppressWarnings("unchecked")
    static Map<String, ?> loadFacts(String cik, String source, int readLine, int callLine) {
        Path root = Path.of(System.getProperty("gbasic.repo.root", "."));
        String path = "examples/fixtures/edgar/companyfacts_CIK" + cik + ".json";
        var files = new GbFiles(root, source, 5);
        try {
            String text = new String(files.read(path, readLine), StandardCharsets.UTF_8);
            return (Map<String, ?>) GbCodec.decode(String.join("\n", text.lines().toList()));
        } catch (IOException failure) {
            throw new GbError(failure.getMessage() + loadStack(source, readLine, callLine));
        } catch (GbError failure) {
            throw new GbError("runtime error at " + source + ":" + readLine + ":5: " + failure.getMessage()
                    + loadStack(source, readLine, callLine));
        }
    }

    private static String loadStack(String source, int readLine, int callLine) {
        return "\n  in load_facts  " + source + ":" + readLine + ":5\n  in main  " + source + ":" + callLine + ":5";
    }
}
