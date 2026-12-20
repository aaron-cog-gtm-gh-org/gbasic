package org.gbasic.migration.examples.finio_cookbook;

import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import org.gbasic.migration.runtime.GbOps;
import org.gbasic.migration.runtime.GbPrint;
import org.gbasic.migration.runtime.GbRuntimeException;
import org.gbasic.migration.stdlib.Finio;
import org.gbasic.migration.stdlib.FinioAll;
import org.gbasic.migration.stdlib.FinioPain001;

public final class Example08WritingAndRefusing {
    private static final String SOURCE = "examples/finio_cookbook/08_writing_and_refusing.bas";

    private Example08WritingAndRefusing() {}

    public static void main(String[] args) {
        try {
            run();
        } catch (GbRuntimeException error) {
            GbPrint.print(System.err, error.diagnostic());
            System.exit(1);
        }
    }

    static void run() {
        var registry = FinioAll.registry();
        GbPrint.print("the scheme's limits: " + GbPrint.format(FinioPain001.schemeLimits()));
        GbPrint.print("");

        for (String name : List.of("payments.xml", "long_name.xml", "mixed_currency.xml")) {
            var doc = read(registry, name, site(34, 9));
            var classification = GbOps.libraryCall("finio", "classify_write", site(35, 9),
                    () -> Finio.classifyWrite(registry, doc));
            GbPrint.print(name + "  ->  " + field(classification, "classification", 36, 37));
            GbPrint.print("  " + GbPrint.format(field(classification, "why", 37, 31)));

            Finio.Written written = null;
            try {
                written = Finio.writeText(registry, doc);
            } catch (GbRuntimeException error) {
                GbPrint.print("  refused: " + error.getMessage());
            }
            if (written != null) {
                GbPrint.print("  written: " + written.text().bytes().length + " bytes, "
                        + "byte fidelity " + GbPrint.format(written.byteFidelity()));
            }
            GbPrint.print("");
        }

        var longName = read(registry, "long_name.xml", site(54, 5));
        var lossy = Finio.writeText(registry, longName, true);
        GbPrint.print("long_name.xml written with allow_lossy: " + lossy.text().bytes().length + " bytes");
        GbPrint.print("  classification stays " + lossy.classification()
                + ", loss notes " + GbOps.count(lossy.loss(), site(59, 42)));

        var mixed = read(registry, "mixed_currency.xml", site(62, 5));
        try {
            Finio.writeText(registry, mixed, true);
        } catch (GbRuntimeException error) {
            GbPrint.print("mixed_currency.xml with allow_lossy: still refused");
            return;
        }
        GbPrint.print("mixed_currency.xml with allow_lossy: WROTE IT (this would be a bug)");
    }

    private static Finio.Document read(Finio.Registry registry, String name, GbOps.Site caller) {
        try {
            return Finio.readFile(registry, Path.of("tests/finio/pain", name), Map.of());
        } catch (Finio.ReadException error) {
            throw new GbRuntimeException(error.code(), error.getMessage(), error.source(), error.line(), error.column());
        } catch (GbRuntimeException error) {
            throw error.addCallerFrame(new GbRuntimeException.Frame("main", null,
                    caller.source(), caller.line(), caller.column()));
        }
    }

    private static GbOps.Site site(int line, int column) {
        return new GbOps.Site(SOURCE, line, column);
    }

    private static Object field(Object value, String key, int line, int column) {
        return GbOps.field(value, key, site(line, column));
    }
}
