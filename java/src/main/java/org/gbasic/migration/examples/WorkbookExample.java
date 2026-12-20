package org.gbasic.migration.examples;

import org.gbasic.migration.runtime.GbPrint;
import org.gbasic.migration.runtime.XlsxWorkbook;

import java.io.IOException;
import java.io.PrintStream;
import java.io.UncheckedIOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

final class WorkbookExample {
    static final Path DEFAULT_FIXTURES = Path.of(System.getProperty("gbasic.repo.root", "."))
            .resolve("examples/fixtures/xlsx");
    private static final String VENDOR = "xl/customData/vendor.xml";

    @FunctionalInterface
    interface WorkbookRun {
        void run() throws IOException;
    }

    static void requireIo(WorkbookRun action) {
        try {
            action.run();
        } catch (IOException error) {
            throw new UncheckedIOException(error.getMessage(), error);
        }
    }

    static void print(PrintStream out, String line) {
        GbPrint.print(out, line);
    }

    static String show(Object value) {
        return GbPrint.format(value == null ? GbPrint.Missing.UNKNOWN : value);
    }

    static String value(XlsxWorkbook wb, String sheet, String ref) {
        return show(wb.cell(sheet, ref).value());
    }

    static List<String> partDiff(XlsxWorkbook a, XlsxWorkbook b) throws IOException {
        var changed = new ArrayList<String>();
        for (String name : a.parts()) {
            if (!Arrays.equals(a.part(name), b.part(name))) changed.add(name);
        }
        return changed;
    }

    static boolean sameVendor(XlsxWorkbook a, XlsxWorkbook b) throws IOException {
        return Arrays.equals(a.part(VENDOR), b.part(VENDOR));
    }

    private WorkbookExample() {}
}
