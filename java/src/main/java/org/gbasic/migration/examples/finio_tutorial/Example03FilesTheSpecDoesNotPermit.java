package org.gbasic.migration.examples.finio_tutorial;

import java.io.UncheckedIOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.gbasic.migration.runtime.GbPrint;
import org.gbasic.migration.stdlib.Finio;
import org.gbasic.migration.stdlib.FinioAll;

/** Converted from examples/finio_tutorial/03_files_the_spec_does_not_permit.bas. */
public final class Example03FilesTheSpecDoesNotPermit {
    static final String DEFAULT_DIR = "tests/finio/foreign/";
    static final String DEFAULT_CLOSEUP = "tests/finio/foreign/ppd-debit.ach";

    private Example03FilesTheSpecDoesNotPermit() {}

    public static void main(String[] args) {
        Path root = Path.of(System.getProperty("gbasic.repo.root", ""));
        try {
            run(root.resolve(DEFAULT_DIR), root.resolve(DEFAULT_CLOSEUP));
        } catch (Finio.FileException e) {
            throw new UncheckedIOException(e);
        }
    }

    @SuppressWarnings("unchecked")
    static void run(Path directory, Path closeupFile) throws Finio.FileException {
        Finio.Registry reg = FinioAll.registry();
        Finio.Scan found = Finio.scan(reg, directory);

        GbPrint.print("record lengths actually seen:");
        for (Path path : found.files()) {
            if (found.unknown().contains(path)) {
                continue;
            }
            Finio.Document doc = Finio.readFile(reg, path, Map.of());
            Map<String, Integer> lens = new LinkedHashMap<>();
            for (Map<String, Object> rec : (List<Map<String, Object>>) doc.records()) {
                String k = GbPrint.format(rec.get("byte_length"));
                lens.merge(k, 1, Integer::sum);
            }
            List<String> shape = new ArrayList<>(lens.size());
            for (Map.Entry<String, Integer> entry : lens.entrySet()) {
                shape.add(entry.getKey() + " x" + GbPrint.format(entry.getValue()));
            }
            String flag = lens.size() > 1 ? "-> " : "   ";
            GbPrint.print(flag + path.getFileName().toString() + "   " + String.join(", ", shape));
        }
        GbPrint.print("");

        Finio.Document doc = Finio.readFile(reg, closeupFile, Map.of());
        for (Map<String, Object> rec : (List<Map<String, Object>>) doc.records()) {
            if ("file_control".equals(rec.get("kind"))) {
                GbPrint.print("ppd-debit.ach, the " + rec.get("kind") + " record: "
                        + GbPrint.format(rec.get("byte_length")) + " bytes where the format says 94");
                Map<String, Map<String, Object>> fields = (Map<String, Map<String, Object>>) rec.get("fields");
                for (Map.Entry<String, Map<String, Object>> entry : fields.entrySet()) {
                    Map<String, Object> fld = entry.getValue();
                    String shown = fld.get("status") + "  " + GbPrint.format(fld.get("value"));
                    if (fld.containsKey("why")) {
                        shown = shown + "  (" + fld.get("why") + ")";
                    }
                    GbPrint.print("  " + entry.getKey() + ": " + shown);
                }
            }
        }
        GbPrint.print("");
        GbPrint.print("The fields the record actually carries read correctly. The ones past");
        GbPrint.print("its end are `unknown` — the source said nothing — rather than blank");
        GbPrint.print("or zero, which are claims the file never made.");
    }
}
