package org.gbasic.migration.examples;

import java.io.IOException;
import java.io.PrintStream;
import java.util.List;

import org.gbasic.migration.runtime.GbPrint;
import org.gbasic.migration.stdlib.Filetree;

public final class FiletreeTest {
    private FiletreeTest() {}

    public static void main(String[] args) {
        int status = run("/tmp/gbasic_filetree_example", System.out, System.err);
        if (status != 0) {
            System.exit(status);
        }
    }

    static int run(String root, PrintStream out, PrintStream err) {
        try {
            PersistExampleIo.ensureDir(root + "/src/inner");
            PersistExampleIo.writeTextAtomic(root + "/a.txt", "a");
            PersistExampleIo.writeTextAtomic(root + "/src/b.txt", "b");
            PersistExampleIo.writeTextAtomic(root + "/src/inner/c.txt", "c");

            GbPrint.print(out, "-- collapsed: directories present, contents not scanned");
            list(root, List.of(), out);
            GbPrint.print(out, "-- src expanded");
            list(root, List.of(root + "/src"), out);
            GbPrint.print(out, "visible rows collapsed=" + Filetree.visibleCount(Filetree.scan(root, List.of())));
            return 0;
        } catch (IOException e) {
            GbPrint.print(err, e.getMessage());
            return 1;
        }
    }

    private static void list(String root, List<String> expanded, PrintStream out) {
        for (Filetree.Row row : Filetree.flatten(Filetree.scan(root, expanded))) {
            GbPrint.print(out, "  " + "  ".repeat(row.depth()) + row.kind() + " " + row.name());
        }
    }
}
