package org.gbasic.migration.examples;

import java.io.PrintStream;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.gbasic.migration.runtime.GbNumber;
import org.gbasic.migration.runtime.GbPrint;
import org.gbasic.migration.runtime.GbValues;
import org.gbasic.migration.stdlib.Forensics;

import static org.gbasic.migration.examples.ForensicsDistressTest.Fixtures;
import static org.gbasic.migration.examples.ForensicsDistressTest.at;
import static org.gbasic.migration.examples.ForensicsDistressTest.launch;
import static org.gbasic.migration.examples.ForensicsDistressTest.member;
import static org.gbasic.migration.examples.ForensicsDistressTest.model;
import static org.gbasic.migration.examples.ForensicsDistressTest.record;
import static org.gbasic.migration.examples.ForensicsDistressTest.round;
import static org.gbasic.migration.runtime.GbPrint.Missing.UNKNOWN;
import static org.gbasic.migration.runtime.GbText.concat;

public final class ForensicsBeneishTest {
    private static final String SOURCE = "examples/forensics_beneish_test.bas";
    private static final String BOEING = "beneish_boeing_fixture.json";

    private ForensicsBeneishTest() {}

    public static void main(String[] args) {
        launch(ForensicsBeneishTest::run);
    }

    private static void run(Path root, PrintStream out) {
        var fixtures = new Fixtures(root, SOURCE);
        var facts = fixtures.facts(BOEING, 11, 0, 12);
        var frame = model(SOURCE, 12, () -> Forensics.beneish(facts));
        GbPrint.print(out, "== Boeing FY2023 (published reference) ==");
        GbPrint.print(out, concat("period ", at(frame, "prior_end", 0, SOURCE, 14, 37), " -> ", frame.get("end").get(0)));
        GbPrint.print(out, "DSRI=" + rounded(frame, "dsri", 3, 15, 19)
                + " GMI=" + rounded(frame, "gmi", 3, 15, 62) + " AQI=" + rounded(frame, "aqi", 3, 15, 104)
                + " SGI=" + rounded(frame, "sgi", 3, 15, 146));
        GbPrint.print(out, "DEPI=" + rounded(frame, "depi", 3, 16, 19)
                + " SGAI=" + rounded(frame, "sgai", 3, 16, 63) + " LVGI=" + rounded(frame, "lvgi", 3, 16, 107)
                + " TATA=" + rounded(frame, "tata", 3, 16, 151));
        GbPrint.print(out, concat("MSCORE=", rounded(frame, "mscore", 2, 17, 21),
                " flag(manipulator)=", frame.get("flag").get(0)));

        var wsm = GbValues.record("dsri", GbNumber.parse("0.814"), "gmi", GbNumber.parse("1.556"),
                "aqi", GbNumber.parse("0.608"), "sgi", GbNumber.parse("0.755"),
                "depi", GbNumber.parse("0.801"), "sgai", GbNumber.parse("1.110"),
                "lvgi", GbNumber.parse("0.878"), "tata", GbNumber.parse("0.044"));
        GbPrint.print(out, "== WallStreetMojo composite cross-check ==");
        GbPrint.print(out, "MSCORE=" + round(Forensics.mscore(wsm), 2, SOURCE, 22, 21));

        var facts2 = new LinkedHashMap<String, Object>(fixtures.facts(BOEING, 25, 0, 27));
        var taxonomy = new LinkedHashMap<String, Object>(record(member(facts2, "facts", SOURCE, 26, 11)));
        var gaap = new LinkedHashMap<>(record(taxonomy.get("us-gaap")));
        gaap.remove("PropertyPlantAndEquipmentNet");
        taxonomy.put("us-gaap", gaap);
        facts2.put("facts", taxonomy);
        var withoutPpe = model(SOURCE, 27, () -> Forensics.beneish(facts2));
        GbPrint.print(out, "== unknown propagation (no PP&E) ==");
        GbPrint.print(out, "DSRI known? " + !unknown(withoutPpe, "dsri", 29, 60) + " (PPE-free index still computes)");
        GbPrint.print(out, "AQI unknown? " + unknown(withoutPpe, "aqi", 30, 56)
                + " DEPI unknown? " + unknown(withoutPpe, "depi", 30, 112));
        GbPrint.print(out, "MSCORE unknown? " + unknown(withoutPpe, "mscore", 31, 62)
                + " flag unknown? " + unknown(withoutPpe, "flag", 31, 118));
        var one = GbNumber.integer(1);
        var missingIndex = GbValues.record("dsri", one, "gmi", one, "aqi", UNKNOWN, "sgi", one,
                "depi", one, "sgai", one, "lvgi", one, "tata", one);
        GbPrint.print(out, "mscore(one unknown index) unknown? " + (Forensics.mscore(missingIndex) == UNKNOWN));
    }

    private static String rounded(Map<String, List<Object>> frame, String column, int places,
                                  int line, int sourceColumn) {
        return round(frame.get(column).get(0), places, SOURCE, line, sourceColumn);
    }

    private static boolean unknown(Map<String, List<Object>> frame, String column,
                                   int line, int sourceColumn) {
        return at(frame, column, 0, SOURCE, line, sourceColumn) == UNKNOWN;
    }
}
