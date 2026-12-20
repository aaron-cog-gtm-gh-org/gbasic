package org.gbasic.migration.examples;

import java.io.IOException;
import java.io.PrintStream;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.gbasic.migration.runtime.GbNumber;
import org.gbasic.migration.runtime.GbPrint;
import org.gbasic.migration.stdlib.Ownership;

public final class OwnershipStakesTest {
    static final String G_FIXTURE = "examples/fixtures/edgar/sc13g_trinity_novus_sample.xml";
    static final String D_FIXTURE = "examples/fixtures/edgar/sc13d_trinity_perceptive_sample.xml";
    private static final String LIBRARY = "examples/../stdlib/ownership.bas";

    private OwnershipStakesTest() {}

    public static void main(String[] args) {
        int status = run(Path.of(System.getProperty("gbasic.repo.root", "")), System.out, System.err);
        if (status != 0) {
            System.exit(status);
        }
    }

    /** Fixture paths are relative to the working directory, as in examples/ownership_stakes_test.bas:15-16. */
    static int run(Path cwd, PrintStream out, PrintStream err) {
        Map<String, Object> g;
        Map<String, Object> d;
        try {
            g = stake(cwd, G_FIXTURE, "2026-03-06");
            d = stake(cwd, D_FIXTURE, "2026-05-04");
        } catch (StakeFailure failure) {
            GbPrint.print(err, failure.getMessage());
            return 1;
        }

        GbPrint.print(out, "== real 13G field-check (Novus / Trinity Biotech) ==");
        printFieldCheck(out, g);
        GbPrint.print(out, "== real 13D field-check (Perceptive / Trinity Biotech) ==");
        printFieldCheck(out, d);

        Map<String, List<Object>> ev = Ownership.stakes(List.of(g, d));
        GbPrint.print(out, "== events frame (same subject, two holders) ==");
        GbPrint.print(out, "rows=" + ev.get("form").size() + " forms=" + ev.get("form").get(0) + ","
                + ev.get("form").get(1));
        GbPrint.print(out, "filers=" + ev.get("filer").get(0) + " | " + ev.get("filer").get(1));
        GbPrint.print(out, "percents=" + GbPrint.format(ev.get("percent").get(0)) + " | "
                + GbPrint.format(ev.get("percent").get(1)));

        Map<String, List<Object>> flip = Ownership.stakes(List.of(syntheticPassive(), syntheticActivist()));
        GbPrint.print(out, "== synthetic flip (same filer) ==");
        for (int i = 0; i < flip.get("form").size(); i++) {
            GbPrint.print(out, flip.get("filed").get(i) + " " + flip.get("form").get(i) + " "
                    + GbPrint.format(flip.get("percent").get(i)) + "% " + flip.get("filer").get(i));
        }
        boolean visible = "13G".equals(flip.get("form").get(0)) && "13D".equals(flip.get("form").get(1));
        GbPrint.print(out, "flip visible: 13G->13D ? " + visible);
        return 0;
    }

    // examples/ownership_stakes_test.bas:19-21,24-26
    private static void printFieldCheck(PrintStream out, Map<String, Object> row) {
        GbPrint.print(out, "form=" + row.get("form") + " filer=" + row.get("filer") + " percent="
                + GbPrint.format(row.get("percent")) + " amended=" + GbPrint.format(row.get("amended")));
        GbPrint.print(out, "issuer_name=" + row.get("issuer_name") + " issuer_cik=" + row.get("issuer_cik")
                + " cusip=" + row.get("cusip"));
        GbPrint.print(out, "event_date=" + row.get("event_date") + " filed=" + row.get("filed"));
    }

    // examples/ownership_stakes_test.bas:36-40
    static Map<String, Object> syntheticPassive() {
        return synthetic("13G", "6.5", "2026-01-15", "01/10/2026");
    }

    // examples/ownership_stakes_test.bas:41-45
    static Map<String, Object> syntheticActivist() {
        return synthetic("13D", "8.2", "2026-04-02", "03/28/2026");
    }

    private static Map<String, Object> synthetic(String form, String percent, String filed, String eventDate) {
        Map<String, Object> row = new LinkedHashMap<>();
        row.put("form", form);
        row.put("filer", "Rivendell Capital LP");
        row.put("percent", GbNumber.parse(percent));
        row.put("filed", filed);
        row.put("amended", false);
        row.put("issuer_cik", "0001234567");
        row.put("issuer_name", "Acme Robotics Inc.");
        row.put("cusip", "000000AA1");
        row.put("event_date", eventDate);
        return row;
    }

    /** Maps ownership.stake refusals to the native "runtime error at" line (stdlib/ownership.bas:226-236). */
    static Map<String, Object> stake(Path cwd, String source, String filed) throws StakeFailure {
        try {
            return Ownership.stake(cwd.resolve(source), filed);
        } catch (NoSuchFileException e) {
            throw new StakeFailure(LIBRARY + ":227:9: xml: failed to load external entity \"" + source + "\"");
        } catch (IOException e) {
            // Native wording here comes from libxml2; the Java parser's diagnostic differs (spec OST-R12).
            throw new StakeFailure(LIBRARY + ":227:9: " + e.getMessage());
        } catch (IllegalArgumentException e) {
            int line = e.getMessage().startsWith("ownership.stake: not a structured") ? 230 : 235;
            throw new StakeFailure(LIBRARY + ":" + line + ":13: " + e.getMessage());
        }
    }

    static final class StakeFailure extends Exception {
        private static final long serialVersionUID = 1L;

        StakeFailure(String location) {
            super("runtime error at " + location);
        }
    }
}
