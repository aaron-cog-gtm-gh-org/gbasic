package org.gbasic.migration.examples.finio_cookbook;

import java.io.IOException;
import java.nio.file.AccessDeniedException;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.gbasic.migration.runtime.GbOps;
import org.gbasic.migration.runtime.GbPrint;
import org.gbasic.migration.runtime.GbRuntimeException;
import org.gbasic.migration.runtime.GbText;
import org.gbasic.migration.stdlib.Finio;
import org.gbasic.migration.stdlib.FinioAll;
import org.gbasic.migration.stdlib.FinioNacha;

public final class Example07WhatWasNotClaimed {
    private static final String SOURCE = "examples/finio_cookbook/07_what_was_not_claimed.bas";
    private static final String PAYROLL = "tests/finio/nacha/payroll.ach";

    private Example07WhatWasNotClaimed() {}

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
        GbPrint.print("-- coverage: does each layout account for all 94 bytes?");
        for (String kind : List.of("file_header", "entry_detail", "batch_control")) {
            var coverage = Finio.coverage(FinioNacha.layoutFor(kind), 94);
            GbPrint.print("  " + kind + ": complete " + GbPrint.format(coverage.complete())
                    + ", gaps " + GbOps.count(coverage.gaps(), site(31, 36))
                    + ", overlaps " + GbOps.count(coverage.overlaps(), site(32, 40)));
        }
        GbPrint.print("");

        GbPrint.print("-- and a layout with a field removed reports the hole it left");
        var fields = new ArrayList<Finio.Field>();
        for (var spec : FinioNacha.layoutFor("entry_detail")) {
            if (GbOps.condition(GbOps.compare(GbOps.Comparison.NE, spec.concept(), "individual_name",
                    site(40, 25)), site(40, 9))) {
                fields.add(spec);
            }
        }
        var coverage = Finio.coverage(Finio.layout(fields), 94);
        GbPrint.print("  complete " + GbPrint.format(coverage.complete()) + ", gaps "
                + GbOps.count(coverage.gaps(), site(45, 65)));
        for (var gap : coverage.gaps()) {
            GbPrint.print("  gap at byte " + gap.offset() + " for " + gap.length() + " bytes");
        }
        GbPrint.print("");

        byte[] bytes;
        try {
            bytes = Files.readAllBytes(Path.of(PAYROLL));
        } catch (IOException error) {
            String reason = error instanceof NoSuchFileException ? "No such file or directory"
                    : error instanceof AccessDeniedException ? "Permission denied" : error.getMessage();
            throw site(55, 5).error(1004, "could not read file: " + PAYROLL + " (" + reason + ")");
        }
        String text = GbText.decodeUtf8(bytes);
        var odd = new Finio.Raw(GbText.encodeUtf8(text.replace("705PAYROLL", "405PAYROLL")));
        var doc = Finio.readText(registry, odd, Map.of());
        GbPrint.print("-- a record type the adapter does not interpret");
        GbPrint.print("  records read: " + GbOps.count(doc.records(), site(60, 40)) + "   (nothing was dropped)");
        GbPrint.print("  loss notes:   " + GbOps.count(doc.loss(), site(61, 40)));
        for (var loss : GbOps.iterable(doc.loss(), site(62, 5))) {
            GbPrint.print("    " + field(loss, "kind", 63, 25) + ", record "
                    + GbPrint.format(field(loss, "record", 63, 56))
                    + ", bytes " + GbPrint.format(field(loss, "byte_offset", 64, 39))
                    + " + " + GbPrint.format(field(loss, "byte_length", 64, 71)));
            GbPrint.print("    " + field(loss, "why", 65, 25));
        }
    }

    private static GbOps.Site site(int line, int column) {
        return new GbOps.Site(SOURCE, line, column);
    }

    private static Object field(Object value, String key, int line, int column) {
        return GbOps.field(value, key, site(line, column));
    }
}
