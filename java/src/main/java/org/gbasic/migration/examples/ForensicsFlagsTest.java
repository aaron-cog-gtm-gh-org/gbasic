package org.gbasic.migration.examples;

import java.io.PrintStream;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import org.gbasic.migration.runtime.GbError;
import org.gbasic.migration.runtime.GbPrint;
import org.gbasic.migration.runtime.GbText;
import org.gbasic.migration.runtime.GbValues;
import org.gbasic.migration.stdlib.Forensics;

import static org.gbasic.migration.examples.ForensicsDistressTest.APPLE;
import static org.gbasic.migration.examples.ForensicsDistressTest.Fixtures;
import static org.gbasic.migration.examples.ForensicsDistressTest.launch;
import static org.gbasic.migration.examples.ForensicsDistressTest.member;
import static org.gbasic.migration.examples.ForensicsDistressTest.model;
import static org.gbasic.migration.runtime.GbPrint.Missing.UNKNOWN;
import static org.gbasic.migration.runtime.GbText.concat;

public final class ForensicsFlagsTest {
    private static final String SOURCE = "examples/forensics_flags_test.bas";
    private static final List<String> KINDS = List.of("nt_filing", "amendment", "auditor_change", "non_reliance",
            "officer_exodus", "rising_accruals", "mscore_flag", "positive_ni_negative_fcf");

    private ForensicsFlagsTest() {}

    public static void main(String[] args) {
        launch(ForensicsFlagsTest::run);
    }

    private static void run(Path root, PrintStream out) {
        var fixtures = new Fixtures(root, SOURCE);
        Object facts = fixtures.decode("flags_synthetic_facts.json", 16, 0);
        var subs = fixtures.submissions("flags_synthetic_subs.json", 17);
        var syntheticFacts = flagFacts(fixtures, facts, subs, 19);
        var flags = model(SOURCE, 19, () -> Forensics.flags(syntheticFacts, subs));
        GbPrint.print(out, "== synthetic red-flag dossier (default 90-day cluster window) ==");
        for (int i = 0; i < flags.get("kind").size(); i++) {
            Object accession = flags.get("accession").get(i);
            GbPrint.print(out, concat(flags.get("kind").get(i), " | ", flags.get("date").get(i),
                    " | acc=", accession == UNKNOWN ? "-" : accession, " | period=", flags.get("period").get(i),
                    " | ", flags.get("detail").get(i)));
        }
        GbPrint.print(out, "rows: " + flags.get("kind").size());

        var tenDays = model(SOURCE, 33, () -> Forensics.flagsWindow(syntheticFacts, subs, 10));
        GbPrint.print(out, "== 10-day window ==");
        GbPrint.print(out, "officer_exodus rows: " + count(tenDays.get("kind"), "officer_exodus"));

        Object aapl = fixtures.decode(APPLE, 46, 0);
        Object raw = fixtures.decode("submissions_CIK0000320193.json", 47, 0);
        var filings = member(raw, "filings", SOURCE, 48, 12);
        var recent = member(filings, "recent", SOURCE, 48, 20);
        var appleSubs = GbValues.record("form", member(recent, "form", SOURCE, 50, 22),
                "filed", member(recent, "filingDate", SOURCE, 51, 23),
                "accession", member(recent, "accessionNumber", SOURCE, 52, 27),
                "period", member(recent, "reportDate", SOURCE, 53, 24),
                "items", member(recent, "items", SOURCE, 54, 23));
        var appleFacts = flagFacts(fixtures, aapl, appleSubs, 56);
        var appleFlags = model(SOURCE, 56, () -> Forensics.flags(appleFacts, appleSubs));
        GbPrint.print(out, "== real filer (AAPL) over real submissions ==");
        Object forms = appleSubs.get("form");
        int rows = forms instanceof List<?> list ? list.size()
                : forms instanceof Map<?, ?> map ? map.size() : GbText.byteCount((String) forms);
        GbPrint.print(out, "submissions rows scanned: " + rows);
        GbPrint.print(out, "total flag rows: " + appleFlags.get("kind").size());
        for (String kind : KINDS) {
            GbPrint.print(out, "  " + kind + ": " + count(appleFlags.get("kind"), kind));
        }
    }

    private static long count(List<?> column, String kind) {
        return column.stream().filter(kind::equals).count();
    }

    private static Map<String, ?> flagFacts(Fixtures fixtures, Object value, Map<String, ?> subs, int line) {
        try {
            return fixtures.factsRecord(value, line);
        } catch (GbError invalidFacts) {
            // stdlib/forensics.bas:834–845 classifies filings before reading facts.
            Forensics.events(subs);
            throw invalidFacts;
        }
    }
}
