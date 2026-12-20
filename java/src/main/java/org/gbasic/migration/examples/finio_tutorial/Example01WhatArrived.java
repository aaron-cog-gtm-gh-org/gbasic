package org.gbasic.migration.examples.finio_tutorial;

import java.io.UncheckedIOException;
import java.nio.file.Path;
import java.util.Map;
import org.gbasic.migration.runtime.GbPrint;
import org.gbasic.migration.stdlib.Finio;
import org.gbasic.migration.stdlib.FinioAll;

/** Converted from examples/finio_tutorial/01_what_arrived.bas. */
public final class Example01WhatArrived {
    static final String DEFAULT_DIR = "tests/finio/foreign/";

    private Example01WhatArrived() {}

    public static void main(String[] args) {
        Path root = Path.of(System.getProperty("gbasic.repo.root", ""));
        try {
            run(root.resolve(DEFAULT_DIR));
        } catch (Finio.FileException e) {
            throw new UncheckedIOException(e);
        }
    }

    static void run(Path directory) throws Finio.FileException {
        Finio.Registry reg = FinioAll.registry();
        Finio.Scan found = Finio.scan(reg, directory);

        GbPrint.print("files examined: " + GbPrint.format(found.examined()));
        GbPrint.print("");

        GbPrint.print("recognised:");
        for (Map.Entry<String, Integer> entry : found.counts().entrySet()) {
            GbPrint.print("  " + entry.getKey() + "   " + GbPrint.format(entry.getValue()) + " files");
        }
        GbPrint.print("");

        GbPrint.print("not recognised as anything in the registry:");
        for (Path p : found.unknown()) {
            GbPrint.print("  " + p.getFileName().toString());
        }
        GbPrint.print("");

        GbPrint.print("ambiguous (two adapters both claim it): " + GbPrint.format(found.ambiguous().size()));
        GbPrint.print("unreadable:                             " + GbPrint.format(found.unreadable().size()));
        GbPrint.print("");
        GbPrint.print("The two unknowns are a licence and a provenance manifest. That is the");
        GbPrint.print("right answer: they are not payment files, and a scan that had found a");
        GbPrint.print("format for them would be telling you something false.");
    }
}
