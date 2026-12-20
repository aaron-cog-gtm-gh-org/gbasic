package org.gbasic.migration.examples;

import java.io.PrintStream;
import java.nio.file.Path;
import java.util.List;
import org.gbasic.migration.runtime.GbPrint;
import org.gbasic.migration.runtime.GbValues;
import org.gbasic.migration.stdlib.Forensics;

import static org.gbasic.migration.examples.ForensicsDistressTest.Fixtures;
import static org.gbasic.migration.examples.ForensicsDistressTest.launch;
import static org.gbasic.migration.runtime.GbText.concat;

public final class ForensicsEventsTest {
    private static final String SOURCE = "examples/forensics_events_test.bas";

    private ForensicsEventsTest() {}

    public static void main(String[] args) {
        launch(ForensicsEventsTest::run);
    }

    private static void run(Path root, PrintStream out) {
        var subs = new Fixtures(root, SOURCE).submissions("flags_synthetic_subs.json", 10);
        var events = Forensics.events(subs);
        GbPrint.print(out, "== events(subs) — submissions-side only, no companyfacts ==");
        for (int i = 0; i < events.get("kind").size(); i++) {
            GbPrint.print(out, concat(events.get("kind").get(i), " | ", events.get("date").get(i),
                    " | acc=", events.get("accession").get(i), " | ", events.get("detail").get(i)));
        }
        GbPrint.print(out, "rows: " + events.get("kind").size());

        var tenDays = Forensics.eventsWindow(subs, 10);
        GbPrint.print(out, "== events_window(subs, 10) ==");
        GbPrint.print(out, "rows: " + tenDays.get("kind").size() + " (cluster dissolved)");

        var incoming = GbValues.record("form", List.of("8-K"), "filed", List.of("2026-07-04"),
                "accession", List.of("0000000000-26-000042"), "period", List.of(""), "items", List.of("4.02,9.01"));
        var hit = Forensics.events(incoming);
        GbPrint.print(out, "== monitor: classify one incoming 8-K (the fire alarm) ==");
        GbPrint.print(out, concat("kind: ", hit.get("kind").get(0), " | detail: ", hit.get("detail").get(0)));
    }
}
