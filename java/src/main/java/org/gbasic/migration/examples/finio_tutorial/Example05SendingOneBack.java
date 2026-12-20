package org.gbasic.migration.examples.finio_tutorial;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import org.gbasic.migration.runtime.GbError;
import org.gbasic.migration.runtime.GbErrorState;
import org.gbasic.migration.runtime.GbPrint;
import org.gbasic.migration.stdlib.Finio;
import org.gbasic.migration.stdlib.FinioAll;
import org.gbasic.migration.stdlib.FinioNacha;

/** Converted from examples/finio_tutorial/05_sending_one_back.bas. */
public final class Example05SendingOneBack {
    static final String DEFAULT_PATH = "tests/finio/nacha/payroll.ach";

    private Example05SendingOneBack() {}

    public static void main(String[] args) {
        Path root = Path.of(System.getProperty("gbasic.repo.root", ""));
        try {
            run(root.resolve(DEFAULT_PATH));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    @SuppressWarnings("unchecked")
    static void run(Path path) throws IOException {
        Finio.Registry reg = FinioAll.registry();
        Finio.Raw original = new Finio.Raw(Files.readAllBytes(path));

        Finio.Document doc = Finio.readFile(reg, path, Map.of());

        Map<String, Object> same = FinioNacha.writeDoc(doc);
        Finio.Raw sameText = (Finio.Raw) same.get("text");
        GbPrint.print("read and re-emitted unchanged: byte-identical to the file that arrived: "
                + GbPrint.format(sameText.equals(original)));
        GbPrint.print("");

        List<Map<String, Object>> docRecords = (List<Map<String, Object>>) doc.records();
        Map<String, Object> before =
                ((Map<String, Map<String, Object>>) docRecords.get(2).get("fields")).get("individual_name");
        GbPrint.print("record 2 individual_name before: [" + before.get("raw") + "]");

        Finio.Document fixed = FinioNacha.setField(doc, 2, "individual_name", "ALICE MERCER-OKONJO   ");
        List<Map<String, Object>> fixedRecords = (List<Map<String, Object>>) fixed.records();
        Map<String, Object> after =
                ((Map<String, Map<String, Object>>) fixedRecords.get(2).get("fields")).get("individual_name");
        GbPrint.print("record 2 individual_name after:  [" + after.get("raw") + "]");
        GbPrint.print("                         value:  " + GbPrint.format(after.get("value")));
        GbPrint.print("");

        Map<String, Object> out = FinioNacha.writeDoc(fixed);
        Finio.Raw outText = (Finio.Raw) out.get("text");
        GbPrint.print("the emitted file is the same length: "
                + GbPrint.format(outText.bytes().length == original.bytes().length));
        GbPrint.print("and differs from the original:       "
                + GbPrint.format(!outText.equals(original)));

        int changed = 0;
        int i = 0;
        while (i < docRecords.size()) {
            if (!docRecords.get(i).get("raw").equals(fixedRecords.get(i).get("raw"))) {
                changed++;
            }
            i++;
        }
        GbPrint.print("records that changed:                " + GbPrint.format(changed));
        GbPrint.print("");

        GbErrorState err = new GbErrorState();
        try {
            FinioNacha.setField(doc, 2, "individual_name", "ALICE MERCER");
        } catch (RuntimeException e) {
            err.caught(new GbError(e.getMessage()));
        }
        if (err.check()) {
            GbPrint.print("a 12-byte value for a 22-byte field:");
            GbPrint.print("  " + err.message());
            err.clear();
        }
    }
}
