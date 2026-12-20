package org.gbasic.migration.examples;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;
import org.gbasic.migration.runtime.GbFiles;
import org.gbasic.migration.runtime.GbKinds;
import org.gbasic.migration.runtime.GbPrint;
import org.gbasic.migration.stdlib.Ari;

import static org.gbasic.migration.runtime.GbPrint.Missing.UNKNOWN;

public final class AriTellerTest {
    private static final String SPEC = """
            page:
                break: /^[0-9]{2}\\/[0-9]{2}\\/[0-9]{4} .*Page [0-9]+$/
                drop: 2

            section report starts(/^Branch: /):
                field branch: right of "Branch:" as integer

                section tellers repeats starts(/^Teller: /):
                    field name: between "Teller:" and "Teller #:"
                    field teller_no: right of "Teller #:" as integer
                    field beginning_cash: right of "Beginning Cash" as money
                    field ending_cash: right of "Ending Cash" as money
                    field total_trans: right of "Total Transactions" as money

                    section detail starts(/^GL[ ]+Tran #/) ends(/^[ ]*$/):
                        rows:
                            field gl: columns 0-24
                            field tran_no: columns 25-37
                            field tran_ty: columns 38-43 as integer
                            field amount: last money

                section closing repeats starts(/^Closing Cash in Drawer/):
                    field teller_no: right of "Teller#:" as integer
                    field hundreds: right of "Hundreds" as integer
                    field dollars: right of "Dollars" within columns 26-79 as integer
                    field bait_cash: right of "Bait Cash" as money
            """.stripTrailing();

    private static final String GENERATED_SPEC = """
            page:
                break: formfeed
                drop: 2

            section report:
                section branches repeats starts(/^Branch: /):
                    field branch_no: right of "Branch:" as integer
                    field branch_total: right of /^Branch [0-9]+ Total/ as money

                    section tellers repeats starts(/^Teller: /):
                        field teller_no: right of "Teller #:" as integer
                        field beginning_cash: right of "Beginning Cash" as money
                        field ending_cash: right of "Ending Cash" as money
            """.stripTrailing();

    private static final Pattern PAGE = Pattern.compile("Page [0-9]+$");

    private AriTellerTest() {}

    public static void main(String[] args) {
        Path root = fixtureRoot();
        var files = new GbFiles(root, "examples/ari_teller_test.bas", 3);
        try {
            if (printTellerReport(lines(files, "teller_totals.rpt", 60))) {
                printGeneratedReport(lines(files, "teller_totals_generated.rpt", 145));
            }
        } catch (IOException failure) {
            GbPrint.print(System.err, failure.getMessage());
            System.exit(1);
        }
    }

    static boolean printTellerReport(List<String> lines) {
        String report = String.join("\n", lines);
        GbPrint.print("== page furniture ==");
        var clean = Ari.cleanGrid(report, SPEC);
        GbPrint.print("raw lines   = " + lines.size());
        GbPrint.print("clean lines = " + clean.size());
        GbPrint.print("headers left= " + clean.stream().filter(line -> PAGE.matcher(line).find()).count());

        var result = Ari.parse(report, SPEC);
        GbPrint.print("");
        GbPrint.print("== parse ==");
        GbPrint.print("ok          = " + result.ok());
        if (!result.ok()) {
            GbPrint.print("message     = " + result.message());
            return false;
        }

        var value = (Map<?, ?>) result.value();
        var tellers = records(value, "tellers");
        GbPrint.print("branch      = " + value.get("branch"));
        GbPrint.print("tellers     = " + tellers.size());
        GbPrint.print("money kind  = " + GbKinds.type(tellers.get(0).get("beginning_cash")));
        GbPrint.print("");
        GbPrint.print("== tellers (field ORDER differs between them) ==");
        for (var teller : tellers) {
            GbPrint.print("-- teller " + teller.get("teller_no") + " (" + trimmed(teller.get("name")) + ")");
            GbPrint.print("   beginning = " + show(teller.get("beginning_cash")));
            GbPrint.print("   ending    = " + show(teller.get("ending_cash")));
            GbPrint.print("   total     = " + show(teller.get("total_trans")));
            Object detail = teller.get("detail");
            if (detail == UNKNOWN) {
                GbPrint.print("   detail    = none");
            } else {
                var rows = (Map<?, ?>) ((Map<?, ?>) detail).get("rows");
                var amounts = column(rows, "amount");
                GbPrint.print("   rows      = " + amounts.size());
                for (int i = 0; i < amounts.size(); i++) {
                    GbPrint.print("     " + trimmed(column(rows, "gl").get(i)) + " | "
                            + trimmed(column(rows, "tran_no").get(i)) + " | "
                            + show(column(rows, "tran_ty").get(i)) + " | " + show(amounts.get(i)));
                }
            }
        }
        GbPrint.print("");
        GbPrint.print("== closing drawers ==");
        for (var drawer : records(value, "closing")) {
            GbPrint.print("-- teller " + drawer.get("teller_no") + " hundreds=" + drawer.get("hundreds")
                    + " dollars=" + drawer.get("dollars"));
            GbPrint.print("   bait_cash = " + show(drawer.get("bait_cash")));
        }
        return true;
    }

    private static void printGeneratedReport(List<String> lines) {
        GbPrint.print("");
        GbPrint.print("== generated fixture: form feeds + money union ==");
        String report = String.join("\n", lines);
        var clean = Ari.cleanGrid(report, GENERATED_SPEC);
        GbPrint.print("raw lines   = " + lines.size());
        GbPrint.print("clean lines = " + clean.size());
        GbPrint.print("form feeds left = " + clean.stream().filter(line -> line.indexOf('\f') >= 0).count());
        var result = Ari.parse(report, GENERATED_SPEC);
        GbPrint.print("ok          = " + result.ok());
        if (result.ok()) {
            var branches = records(result.value(), "branches");
            GbPrint.print("branches    = " + branches.size());
            for (var branch : branches) {
                var tellers = records(branch, "tellers");
                GbPrint.print("-- branch " + branch.get("branch_no") + " total=" + show(branch.get("branch_total"))
                        + " tellers=" + tellers.size());
                for (var teller : tellers) {
                    GbPrint.print("   teller " + teller.get("teller_no") + " begin=" + show(teller.get("beginning_cash"))
                            + " end=" + show(teller.get("ending_cash")));
                }
            }
        }
    }

    static Path fixtureRoot() {
        return Path.of(System.getProperty("gbasic.repo.root", "."));
    }

    static String fixture(String file) {
        return "examples/fixtures/ari/" + file;
    }

    static List<String> lines(GbFiles files, String file, int line) throws IOException {
        return new String(files.read(fixture(file), line), StandardCharsets.UTF_8).lines().toList();
    }

    @SuppressWarnings("unchecked")
    static List<Map<?, ?>> records(Object record, String key) {
        return (List<Map<?, ?>>) ((Map<?, ?>) record).get(key);
    }

    static List<?> column(Map<?, ?> record, String key) {
        return (List<?>) record.get(key);
    }

    static String show(Object value) {
        return GbPrint.format(value);
    }

    static String trimmed(Object value) {
        return show(value).strip();
    }
}
