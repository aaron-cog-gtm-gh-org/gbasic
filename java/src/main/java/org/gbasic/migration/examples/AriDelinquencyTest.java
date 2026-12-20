package org.gbasic.migration.examples;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import org.gbasic.migration.runtime.GbFiles;
import org.gbasic.migration.runtime.GbKinds;
import org.gbasic.migration.runtime.GbPrint;
import org.gbasic.migration.stdlib.Ari;

import static org.gbasic.migration.examples.AriTellerTest.column;
import static org.gbasic.migration.examples.AriTellerTest.fixture;
import static org.gbasic.migration.examples.AriTellerTest.fixtureRoot;
import static org.gbasic.migration.examples.AriTellerTest.lines;
import static org.gbasic.migration.examples.AriTellerTest.records;
import static org.gbasic.migration.examples.AriTellerTest.show;
import static org.gbasic.migration.examples.AriTellerTest.trimmed;
import static org.gbasic.migration.runtime.GbPrint.Missing.UNKNOWN;

public final class AriDelinquencyTest {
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
            %s            field branch_no: right of "BRANCH" as integer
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
            """.stripTrailing();

    private AriDelinquencyTest() {}

    static String spec(String dateDirective) {
        return SPEC.formatted(dateDirective.isEmpty() ? "" : "            " + dateDirective + "\n");
    }

    public static void main(String[] args) {
        try {
            run(fixtureRoot());
        } catch (IOException failure) {
            GbPrint.print(System.err, failure.getMessage());
            System.exit(1);
        }
    }

    private static void run(Path root) throws IOException {
        String file = "delinquency.rpt";
        var files = new GbFiles(root, "examples/ari_delinquency_test.bas", 3);
        String report = String.join("\n", lines(files, file, 90));
        String spec = spec("");
        GbPrint.print("== undeclared dates: the ambiguous minority is refused, not guessed ==");
        var undeclared = Ari.parse(report, spec);
        var regions = records(undeclared.value(), "regions");
        GbPrint.print("ok        = " + undeclared.ok());
        GbPrint.print("regions   = " + regions.size());
        for (var region : regions) {
            GbPrint.print("-- region " + trimmed(region.get("region")) + " (" + trimmed(region.get("region_code")) + ")");
            for (var branch : records(region, "branches")) {
                GbPrint.print("   branch " + branch.get("branch_no"));
                GbPrint.print("     officer   = " + trimmed(branch.get("officer")));
                GbPrint.print("     total     = " + show(branch.get("branch_total")));
                GbPrint.print("     notes     = " + trimmed(branch.get("notes")));
                GbPrint.print("     remarks   = " + trimmed(branch.get("remarks")));
                var tables = records(branch, "loans");
                GbPrint.print("     tables    = " + tables.size());
                for (int table = 0; table < tables.size(); table++) {
                    var rows = (Map<?, ?>) tables.get(table).get("rows");
                    var accounts = column(rows, "account");
                    GbPrint.print("     table " + table + " rows=" + accounts.size());
                    for (int i = 0; i < accounts.size(); i++) {
                        Object collateral = column(rows, "collateral").get(i);
                        GbPrint.print("       " + trimmed(accounts.get(i)) + " " + trimmed(column(rows, "member").get(i))
                                + " opened=" + show(column(rows, "opened").get(i)) + " bal=" + show(column(rows, "balance").get(i))
                                + " coll=" + (collateral == UNKNOWN ? "-" : trimmed(collateral)));
                    }
                }
            }
        }
        GbPrint.print("");
        GbPrint.print("diagnostics = " + undeclared.diagnostics().size());
        for (var diagnostic : undeclared.diagnostics()) {
            GbPrint.print("  " + diagnostic.reason() + " at " + diagnostic.path() + " (line " + diagnostic.line() + ")");
        }
        GbPrint.print("");
        GbPrint.print("== inspect: what the author should declare ==");
        for (var finding : Ari.inspect(report, spec).findings()) {
            GbPrint.print("  " + finding.count() + "x  " + finding.what()
                    + (finding.hint().isEmpty() ? "" : "  -> " + finding.hint()));
        }

        GbPrint.print("");
        GbPrint.print("== ari.import: read the file itself, same answer as ari.parse ==");
        var imported = Ari.importReport(root.resolve(fixture(file)), spec);
        GbPrint.print("ok            = " + imported.ok());
        GbPrint.print("same lines    = " + (imported.lines() == undeclared.lines()));
        GbPrint.print("same regions  = " + (records(imported.value(), "regions").size() == regions.size()));
        GbPrint.print("same diags    = " + (imported.diagnostics().size() == undeclared.diagnostics().size()));
        GbPrint.print("same 1st total= " + firstBranch(imported).get("branch_total").equals(firstBranch(undeclared).get("branch_total")));

        GbPrint.print("");
        GbPrint.print("== declared `using date: euro_date`: every date settles ==");
        var declared = Ari.parse(report, spec("using date: euro_date"));
        GbPrint.print("ambiguous remaining = " + declared.diagnostics().stream()
                .filter(d -> d.reason().equals("ambiguous-date")).count());
        for (var region : records(declared.value(), "regions")) {
            for (var branch : records(region, "branches")) {
                for (var loan : records(branch, "loans")) {
                    var rows = (Map<?, ?>) loan.get("rows");
                    var dates = column(rows, "opened");
                    for (int i = 0; i < dates.size(); i++) {
                        GbPrint.print("  " + trimmed(column(rows, "account").get(i)) + " opened=" + show(dates.get(i)));
                    }
                }
            }
        }

        GbPrint.print("");
        GbPrint.print("== regex-with-transform reaches the same answer as the dialect ==");
        var rewritten = Ari.parse(report, spec("using date: rewritten_date"));
        var explicitRegions = records(declared.value(), "regions");
        var rewrittenRegions = records(rewritten.value(), "regions");
        boolean same = true;
        for (int region = 0; region < explicitRegions.size(); region++) {
            var explicitBranches = records(explicitRegions.get(region), "branches");
            var rewrittenBranches = records(rewrittenRegions.get(region), "branches");
            for (int branch = 0; branch < explicitBranches.size(); branch++) {
                var explicitLoans = records(explicitBranches.get(branch), "loans");
                var rewrittenLoans = records(rewrittenBranches.get(branch), "loans");
                for (int loan = 0; loan < explicitLoans.size(); loan++) {
                    var explicitDates = dates(explicitLoans.get(loan));
                    var rewrittenDates = dates(rewrittenLoans.get(loan));
                    for (int i = 0; i < explicitDates.size(); i++) {
                        same &= show(explicitDates.get(i)).equals(show(rewrittenDates.get(i)));
                    }
                }
            }
        }
        Object firstDate = dates(records(firstBranch(rewritten), "loans").get(0)).get(0);
        GbPrint.print("transform agrees with dialect = " + same);
        GbPrint.print("sample = " + show(firstDate));
        GbPrint.print("date kind  = " + GbKinds.type(firstDate));
        GbPrint.print("money kind = " + GbKinds.type(firstBranch(declared).get("branch_total")));
    }

    private static Map<?, ?> firstBranch(Ari.Result result) {
        return records(records(result.value(), "regions").get(0), "branches").get(0);
    }

    private static List<?> dates(Map<?, ?> loan) {
        return column((Map<?, ?>) loan.get("rows"), "opened");
    }
}
