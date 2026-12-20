package org.gbasic.migration.examples.finio_cookbook;

import java.io.IOException;
import java.nio.file.AccessDeniedException;
import java.nio.file.FileSystemException;
import java.nio.file.NoSuchFileException;
import java.nio.file.NotDirectoryException;
import java.nio.file.Path;
import java.util.Map;

import org.gbasic.migration.runtime.GbFs;
import org.gbasic.migration.runtime.GbOps;
import org.gbasic.migration.runtime.GbPrint;
import org.gbasic.migration.runtime.GbRuntimeException;
import org.gbasic.migration.runtime.GbText;
import org.gbasic.migration.stdlib.Finio;
import org.gbasic.migration.stdlib.FinioAll;

/** Port of examples/finio_cookbook/01_reading_a_file.bas. */
public final class Example01ReadingAFile {
    private Example01ReadingAFile() {}

    private static final String SOURCE = "examples/finio_cookbook/01_reading_a_file.bas";
    static final String NACHA = "tests/finio/nacha/";
    static final String PAYROLL = NACHA + "payroll.ach";

    public static void main(String[] args) {
        launch(() -> run(Path.of("")));
    }

    static void run(Path cwd) {
        var registry = FinioAll.registry();
        GbPrint.print(add("registered: ", GbText.join(FinioAll.ids(), ", "), at(18, 27)));
        GbPrint.print("");

        var raw = readRaw(cwd, PAYROLL, at(22, 5));
        var identification = Finio.identify(registry, raw);
        var id = Map.of("classification", identification.classification(), "candidates",
                identification.candidates().stream()
                        .map(c -> Map.of("adapter", c.adapter(), "reasons", c.reasons())).toList());
        GbPrint.print(add("classification: ", GbOps.field(id, "classification", at(27, 35)), at(27, 31)));
        for (Object candidate : GbOps.iterable(GbOps.field(id, "candidates", at(28, 21)), at(28, 5))) {
            GbPrint.print(add("  ", GbOps.field(candidate, "adapter", at(29, 24)), at(29, 21)));
            for (Object reason : GbOps.iterable(GbOps.field(candidate, "reasons", at(30, 26)), at(30, 9))) {
                GbPrint.print(add("    - ", reason, at(31, 29)));
            }
        }
        GbPrint.print("");

        var doc = fields(readFile(registry, cwd, PAYROLL));
        Object heading = add("read as ", GbOps.field(doc, "adapter", at(38, 28)), at(38, 23));
        heading = add(heading, ", ", at(38, 37));
        heading = add(heading, GbPrint.format(GbOps.count(GbOps.field(doc, "records", at(38, 62)), at(38, 53))),
                at(38, 44));
        GbPrint.print(add(heading, " records", at(38, 73)));
        GbPrint.print("the document says WHY it read it that way:");
        for (Object reason : GbOps.iterable(GbOps.field(doc, "reasons", at(40, 24)), at(40, 5))) {
            GbPrint.print(add("  - ", reason, at(41, 23)));
        }
        GbPrint.print("");

        GbRuntimeException caught = null;
        try {
            readFile(registry, cwd, NACHA + "not_ach.txt");
        } catch (GbRuntimeException error) {
            caught = error;
        }
        if (GbOps.condition(caught != null, at(50, 5))) {
            GbPrint.print("not_ach.txt:");
            var error = Map.of("message", caught.getMessage());
            GbPrint.print(add("  ", GbOps.field(error, "message", at(52, 28)), at(52, 21)));
        } else {
            GbPrint.print("not_ach.txt was read as something (this would be a bug)");
        }
    }

    private static GbOps.Site at(int line, int column) {
        return new GbOps.Site(SOURCE, line, column);
    }

    static void launch(Runnable recipe) {
        try {
            recipe.run();
        } catch (GbRuntimeException error) {
            GbPrint.print(System.err, error.diagnostic());
            System.exit(1);
        }
    }

    static Object add(Object left, Object right, GbOps.Site site) {
        return GbOps.arithmetic(GbOps.Arithmetic.ADD, left, right, site);
    }

    static Map<String, Object> fields(Finio.Document doc) {
        return Map.of("adapter", doc.adapter(), "revision", doc.revision(),
                "classification", doc.classification(), "reasons", doc.reasons(),
                "source", Map.of("framing", doc.source().framing()), "records", doc.records(),
                "entities", doc.entities(), "byte_fidelity", doc.byteFidelity());
    }

    static Finio.Document readFile(Finio.Registry registry, Path cwd, String name) {
        try {
            return Finio.readFile(registry, cwd.resolve(name), Map.of());
        } catch (Finio.ReadException error) {
            throw new GbRuntimeException(error.code(), error.getMessage(), error.source(),
                    error.line(), error.column());
        }
    }

    static Finio.Raw readRaw(Path cwd, String name, GbOps.Site site) {
        try {
            return new Finio.Raw(new GbFs(cwd).readBytes(new GbFs.FileRef(name)));
        } catch (IOException error) {
            throw site.error(1004, "could not read file: " + name + " (" + fileReason(error) + ")");
        }
    }

    private static String fileReason(IOException error) {
        if (error instanceof NoSuchFileException) return "No such file or directory";
        if (error instanceof AccessDeniedException) return "Permission denied";
        if (error instanceof NotDirectoryException) return "Not a directory";
        if (error instanceof FileSystemException fs && fs.getReason() != null) {
            if (fs.getReason().equals("Too many levels of symbolic links or unable to access attributes of symbolic link")) {
                return "Too many levels of symbolic links";
            }
            return fs.getReason();
        }
        return error.getMessage();
    }
}
