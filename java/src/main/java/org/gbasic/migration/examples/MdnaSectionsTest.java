package org.gbasic.migration.examples;

import java.io.IOException;
import java.io.PrintStream;
import java.nio.file.AccessDeniedException;
import java.nio.file.FileSystemException;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import org.gbasic.migration.runtime.GbError;
import org.gbasic.migration.runtime.GbFs;
import org.gbasic.migration.runtime.GbPrint;
import org.gbasic.migration.runtime.GbXmlException;
import org.gbasic.migration.stdlib.Mdna;

import static org.gbasic.migration.runtime.GbPrint.Missing.UNKNOWN;

public final class MdnaSectionsTest {
    private static final String SOURCE = "examples/mdna_sections_test.bas";
    private static final String FIXTURES = "examples/fixtures/edgar/";
    private static final List<String> FILINGS = List.of("tenk_crox_2025_sample.htm", "tenk_crox_2024_sample.htm");

    private MdnaSectionsTest() {}

    public static void main(String[] args) {
        int status = run(GbFs.defaultBase(), System.out, System.err);
        if (status != 0) System.exit(status);
    }

    static int run(Path cwd, PrintStream out, PrintStream err) {
        try {
            for (String name : FILINGS) {
                var sections = sections(readHtml(cwd, FIXTURES + name, err));
                GbPrint.print(out, "== " + name + " ==");
                report(out, "mdna", sections.get("mdna"), 16, 24);
                report(out, "risk", sections.get("risk_factors"), 17, 24);
            }

            String bad = "<html><body><p>Quarterly musings with no Item headings whatsoever.</p></body></html>";
            var sections = Mdna.sections(bad);
            GbPrint.print(out, "== headerless synthetic ==");
            GbPrint.print(out, "mdna unknown? " + (sections.get("mdna") == UNKNOWN));
            GbPrint.print(out, "risk unknown? " + (sections.get("risk_factors") == UNKNOWN));
            GbPrint.print(out, "whole-doc fallback text len=" + length(Mdna.text(bad)));
            return 0;
        } catch (GbError error) {
            GbPrint.print(err, "runtime error at " + error.source() + ":" + error.line() + ":" + error.column()
                    + ": " + error.getMessage());
            return 1;
        }
    }

    private static Map<String, Object> sections(String html) {
        try {
            return Mdna.sections(html);
        } catch (GbXmlException error) {
            throw new GbError(error.getMessage(), 2000, "examples/../stdlib/mdna.bas", 33, 9);
        }
    }

    private static String readHtml(Path cwd, String file, PrintStream err) {
        try {
            String text = new GbFs(cwd).read(new GbFs.FileRef(file));
            if (text.startsWith("\ufeff")) {
                GbPrint.print(err, "warning: read_lines: the text begins with a UTF-8 byte-order mark "
                        + "(EF BB BF, written by Windows tools before the first character); it was skipped at "
                        + SOURCE + ":13:9 [2132]");
                text = text.substring(1);
            }
            if (text.endsWith("\n")) text = text.substring(0, text.length() - 1);
            return text.replaceAll("\r(?=\n|\\z)", "");
        } catch (IOException error) {
            String reason;
            if (error instanceof NoSuchFileException) {
                reason = "No such file or directory";
            } else if (error instanceof AccessDeniedException) {
                reason = "Permission denied";
            } else if (error instanceof FileSystemException filesystem && filesystem.getReason() != null) {
                reason = filesystem.getReason();
            } else if (Files.isDirectory(cwd.resolve(file))) {
                reason = "Is a directory";
            } else {
                reason = error.getMessage();
            }
            throw new GbError("could not read file: " + file + " (" + reason + ")", 1004, SOURCE, 13, 9);
        }
    }

    private static void report(PrintStream out, String label, Object section, int line, int column) {
        if (!(section instanceof String text)) {
            throw new GbError("len expects string or array", 1003, SOURCE, line, column);
        }
        GbPrint.print(out, label + " [" + length(text) + " chars]: " + firstWords(text, 12));
    }

    private static int length(String text) {
        return text.codePointCount(0, text.length());
    }

    static String firstWords(String text, int limit) {
        StringBuilder excerpt = new StringBuilder();
        int words = 0;
        for (String part : text.replace('\n', ' ').split(" ", -1)) {
            if (words >= limit) break;
            if (!part.isEmpty()) {
                if (!excerpt.isEmpty()) excerpt.append(' ');
                excerpt.append(part);
                words++;
            }
        }
        return excerpt.toString();
    }
}
