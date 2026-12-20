package org.gbasic.migration.stdlib;

import static org.gbasic.migration.runtime.GbPrint.Missing.NOTHING;
import static org.gbasic.migration.runtime.GbPrint.Missing.UNKNOWN;
import static org.gbasic.migration.runtime.GoldenTestSupport.assertStdout;
import static org.junit.jupiter.api.Assertions.*;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.regex.PatternSyntaxException;
import org.gbasic.migration.runtime.GbDateTime;
import org.gbasic.migration.runtime.GbPrint;
import org.gbasic.migration.runtime.Money;
import org.junit.jupiter.api.Test;

class AriTest {
    @Test
    void onlyNumericDatePatternNeedsAnExplicitDialect() {
        assertEquals(List.of("numeric"),
                Ari.datePatterns().stream().filter(Ari.DatePattern::needsDialect).map(Ari.DatePattern::kind).toList());
    }

    private static final Path ROOT = Path.of(System.getProperty("gbasic.repo.root"));
    private static final Path DELINQUENCY = ROOT.resolve("examples/fixtures/ari/delinquency.rpt");
    private static final String SPEC = """
            page:
                break: formfeed
                drop: 3
            type euro_date:
                /[0-9]{2}\\/[0-9]{2}\\/[0-9]{4}/ -> dmy
                output: date
            type rewritten_date:
                /([0-9]{2})\\/([0-9]{2})\\/([0-9]{4})/$3-$2-$1/ -> as date
                output: date
            section report:
                section regions repeats starts(/^REGION: /):
                    field region: between "REGION:" and "REGION CODE:"
                    field region_code: right of "REGION CODE:"
                    section branches repeats starts(/^  BRANCH /):
            %s
                        field branch_no: right of "BRANCH" as integer
                        field officer: down 1 of "OFFICER"
                        field branch_total: up 2 of "BRANCH TOTAL" as money
                        field notes: right flush of /\\.\\.\\.\\. /
                        field remarks: down 1-3 of "REMARKS:"
                        section loans repeats starts(/^    ACCOUNT/) ends(/^[ ]*$|^    -+$/):
                            rows continue(/^[ ]+COLLATERAL/):
                                field account: columns 4-18
                                field member: columns 19-45
                                field opened: columns 46-56 as date
                                field balance: last money
                                field collateral: right of "COLLATERAL:"
            """;

    @Test
    void v03_delinquencyGolden() throws IOException {
        assertStdout("examples/ari_delinquency_test.bas", args -> {
            try {
                delinquency();
            } catch (IOException e) {
                throw new UncheckedIOException(e);
            }
        });
    }

    private static void delinquency() throws IOException {
        String report = String.join("\n", Files.readAllLines(DELINQUENCY));
        String spec = SPEC.formatted("");
        Ari.Result r = Ari.parse(report, spec);
        System.out.println("== undeclared dates: the ambiguous minority is refused, not guessed ==");
        System.out.println("ok        = " + r.ok());
        List<Map<?, ?>> regions = records(r.value(), "regions");
        System.out.println("regions   = " + regions.size());
        for (Map<?, ?> rg : regions) {
            System.out.println("-- region " + rg.get("region") + " (" + rg.get("region_code") + ")");
            for (Map<?, ?> b : records(rg, "branches")) {
                System.out.println("   branch " + amt(b.get("branch_no")));
                System.out.println("     officer   = " + amt(b.get("officer")));
                System.out.println("     total     = " + amt(b.get("branch_total")));
                System.out.println("     notes     = " + amt(b.get("notes")));
                System.out.println("     remarks   = " + amt(b.get("remarks")));
                List<Map<?, ?>> loans = records(b, "loans");
                System.out.println("     tables    = " + loans.size());
                for (int i = 0; i < loans.size(); i++) {
                    Map<?, ?> rows = (Map<?, ?>) loans.get(i).get("rows");
                    System.out.println("     table " + i + " rows=" + column(rows, "account").size());
                    for (int j = 0; j < column(rows, "account").size(); j++) {
                        Object collateral = column(rows, "collateral").get(j);
                        System.out.println("       " + column(rows, "account").get(j) + " " + column(rows, "member").get(j)
                                + " opened=" + amt(column(rows, "opened").get(j))
                                + " bal=" + amt(column(rows, "balance").get(j))
                                + " coll=" + (collateral == UNKNOWN ? "-" : collateral));
                    }
                }
            }
        }

        System.out.println("\ndiagnostics = " + r.diagnostics().size());
        r.diagnostics().forEach(d -> System.out.println("  " + d.reason() + " at " + d.path() + " (line " + d.line() + ")"));
        System.out.println("\n== inspect: what the author should declare ==");
        Ari.inspect(report, spec).findings().forEach(f -> System.out.println("  " + f.count() + "x  " + f.what()
                + (f.hint().isEmpty() ? "" : "  -> " + f.hint())));

        System.out.println("\n== ari.import: read the file itself, same answer as ari.parse ==");
        Ari.Result imported = Ari.importReport(DELINQUENCY, spec);
        System.out.println("ok            = " + imported.ok());
        System.out.println("same lines    = " + (imported.lines() == r.lines()));
        System.out.println("same regions  = " + (records(imported.value(), "regions").size() == regions.size()));
        System.out.println("same diags    = " + (imported.diagnostics().size() == r.diagnostics().size()));
        System.out.println("same 1st total= " + firstBranch(imported).get("branch_total").equals(firstBranch(r).get("branch_total")));

        System.out.println("\n== declared `using date: euro_date`: every date settles ==");
        Ari.Result r2 = Ari.parse(report, SPEC.formatted("            using date: euro_date"));
        System.out.println("ambiguous remaining = " + r2.diagnostics().stream().filter(d -> d.reason().equals("ambiguous-date")).count());
        List<String> dates = dates(r2);
        dates.forEach(System.out::println);
        System.out.println("\n== regex-with-transform reaches the same answer as the dialect ==");
        Ari.Result r3 = Ari.parse(report, SPEC.formatted("            using date: rewritten_date"));
        System.out.println("transform agrees with dialect = " + dates.equals(dates(r3)));
        Map<?, ?> firstRows = (Map<?, ?>) records(firstBranch(r3), "loans").get(0).get("rows");
        Object firstDate = column(firstRows, "opened").get(0);
        System.out.println("sample = " + amt(firstDate));
        System.out.println("date kind  = " + (firstDate instanceof GbDateTime ? "datetime" : "?"));
        System.out.println("money kind = " + (firstBranch(r2).get("branch_total") instanceof Money ? "money" : "?"));
    }

    @Test
    void v01_numericBoundariesSensesAndOverflow() {
        String rows = """
                section report starts("HDR"):
                    using money: statement
                    rows:
                        field value: last money within columns 0-22
                        field count: right of "Q" as integer
                        field ratio: right of " D " as decimal
                """;
        Ari.Result r = Ari.parse("""
                HDR
                6 1,384.82-             Q 1.234 D 1.234,567
                1,234.56 CR             Q -25 D 3
                1,234.56 DR             Q 1,234.567 D -1.5
                1,234.567               Q 6 D n/a
                1.00 ####               Q 1 D 0
                """, rows);
        Map<?, ?> frame = (Map<?, ?>) ((Map<?, ?>) r.value()).get("rows");
        assertEquals(List.of("-1384.82", "1234.56", "-1234.56", "unknown", "unknown"),
                column(frame, "value").stream().map(AriTest::amt).toList());
        assertEquals(List.of("1234", "-25", "unknown", "6", "1"),
                column(frame, "count").stream().map(AriTest::amt).toList());
        assertEquals(List.of("1234.567", "3", "-1.5", "unknown", "0"),
                column(frame, "ratio").stream().map(AriTest::amt).toList());
        assertTrue(r.diagnostics().contains(new Ari.Diagnostic("report.rows[4].value", "overflow-after-money", 6)));
        assertEquals(10, Ari.moneyPatterns().size());
        assertEquals(List.of("iso", "dmy_name", "mdy_name", "numeric"),
                Ari.datePatterns().stream().map(Ari.DatePattern::kind).toList());
        assertEquals(List.of("date", "money", "integer", "decimal", "text"), Ari.builtinTypes());
    }

    @Test
    void v02_datesAndOrderedCustomRules() {
        String rows = """
                type special:
                    /B(12\\.345\\.678)/ -> negate
                    /B([0-9]+)/ -> as integer
                    output: integer
                section report starts("HDR"):
                    using date: dmy
                    using century: 20
                    using no date: NONE
                    rows:
                        field date: left of "|" as date
                        field custom: right of "|" as special
                """;
        Ari.Result r = Ari.parse("HDR\n29/02/24|B12.345.678\n16-XYZ-2026|n/a\n29/02/2023|B12\nNONE|B3", rows);
        Map<?, ?> frame = (Map<?, ?>) ((Map<?, ?>) r.value()).get("rows");
        assertEquals(List.of("2024-02-29", "unknown", "unknown", "nothing"),
                column(frame, "date").stream().map(AriTest::amt).toList());
        assertSame(NOTHING, column(frame, "date").get(3));
        assertEquals(List.of("12", "unknown", "12", "3"),
                column(frame, "custom").stream().map(AriTest::amt).toList());
        assertEquals(List.of("unknown-month-name", "no-rule-matched", "invalid-date"),
                r.diagnostics().stream().map(Ari.Diagnostic::reason).toList());
        Ari.Inspection missing = Ari.inspect("16/10/26", "section r:\n  field d: first date");
        assertEquals("r.d :: two-digit-year", missing.findings().get(0).what());
    }

    @Test
    void v04_traceCoverageCollisionsAndUnicodeColumns() {
        String spec = """
                page:
                    break: /^PAGE/
                    drop: 2
                section report starts("HEAD"):
                    field x: down 1- of "HEAD" columns 1-2
                    field y: down -1 of "HEAD" right of "😀"
                    field z: down flush of "HEAD" right of "absent"
                    field missing: up 1 of "HEAD"
                """;
        Ari.Trace trace = Ari.trace("PAGE\nFURNITURE\nHEAD\n😀ab", spec);
        assertEquals(2, trace.result().lines());
        assertEquals(7, trace.contentChars());
        assertEquals(7, trace.claimedChars());
        assertEquals("1", amt(trace.contentCoverage()));
        assertTrue(trace.unclaimed().isEmpty());
        assertTrue(trace.collisions().stream().anyMatch(c -> c.line() == 4 && c.start() == 1
                && c.length() == 2 && c.text().equals("ab") && c.paths().equals(List.of("report.x", "report.y"))));
        assertEquals(3, trace.collisionsInvolved());
        assertEquals(List.of(new Ari.Diagnostic("report.missing", "anchor-not-found", 3)), trace.result().diagnostics());
        assertEquals(trace.result(), Ari.parse("PAGE\nFURNITURE\nHEAD\n😀ab", spec));
        Ari.Trace empty = Ari.trace("ABC", "section r:\n  field x: right of Z");
        assertEquals(List.of(new Ari.Unclaimed(1, 0, 3, "ABC", 3, 3)), empty.unclaimed());
        assertSame(UNKNOWN, empty.collisionRate());
    }

    @Test
    void v05_invalidSpecsAndEndsOnlyWrapping() {
        String bad = """
                using date: dmy
                section root:
                    using century: xx
                    using no date:
                    using boolean: custom
                    using money: nope
                    field amount: first integer as number
                """;
        String message = Ari.parse("unused", bad).message();
        assertTrue(message.startsWith("`using date: dmy` is outside"));
        for (String expected : List.of("century is two digits", "names no token", "not a built-in type",
                "no type named `nope`", "which is not a type")) {
            assertTrue(message.contains(expected), message);
        }
        assertEquals("spec has no root section", Ari.parse("unused", "page:").message());
        assertEquals(List.of("some"), Ari.cleanGrid("PAGE\nsome", "page:\n  break: /^PAGE/"));
        Ari.Trace missing = Ari.trace("page\nsome", "section root starts(never):");
        assertEquals("root section not found in report", missing.result().message());
        assertEquals(2, missing.result().lines());
        assertSame(UNKNOWN, missing.contentCoverage());
        assertThrows(PatternSyntaxException.class, () -> Ari.parse("a", "section root starts(/a\\K/):"));

        Ari.Result wrapped = Ari.parse("HEAD\nFIRST-STOP\nA:one\nA:two\nSTOP\nA:tail", """
                section root starts("HEAD"):
                    section count repeats ends(/^STOP$/):
                        field text: right of "A:" wraps
                    section missing starts("NEVER"):
                """);
        List<Map<?, ?>> sections = records(wrapped.value(), "count");
        assertEquals(List.of("one two", "tail"), sections.stream().map(r -> r.get("text")).toList());
        assertEquals(List.of(new Ari.Diagnostic("root.missing", "section-not-found", 1)), wrapped.diagnostics());
    }

    private static List<String> dates(Ari.Result r) {
        return records(r.value(), "regions").stream().flatMap(region -> records(region, "branches").stream())
                .flatMap(branch -> records(branch, "loans").stream()).flatMap(loan -> {
                    Map<?, ?> rows = (Map<?, ?>) loan.get("rows");
                    List<?> accounts = column(rows, "account");
                    List<?> opened = column(rows, "opened");
                    return java.util.stream.IntStream.range(0, accounts.size())
                            .mapToObj(i -> "  " + accounts.get(i) + " opened=" + amt(opened.get(i)));
                }).toList();
    }

    private static Map<?, ?> firstBranch(Ari.Result r) {
        return records(records(r.value(), "regions").get(0), "branches").get(0);
    }

    private static List<Map<?, ?>> records(Object record, String key) {
        List<?> rows = (List<?>) ((Map<?, ?>) record).get(key);
        return rows.stream().<Map<?, ?>>map(row -> (Map<?, ?>) row).toList();
    }

    private static List<?> column(Map<?, ?> row, String key) {
        return (List<?>) row.get(key);
    }

    private static String amt(Object v) {
        return GbPrint.format(v);
    }
}
