package org.gbasic.migration.examples;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.regex.Pattern;

import org.gbasic.migration.runtime.GbFs;
import org.gbasic.migration.runtime.GbFs.DirRef;
import org.gbasic.migration.runtime.GbFs.FileRef;
import org.gbasic.migration.runtime.GbPrint;

import static org.gbasic.migration.runtime.GbFs.fileName;
import static org.gbasic.migration.runtime.GbPrint.Missing.UNKNOWN;
import static org.gbasic.migration.runtime.GbPrint.print;

public final class PathBuiltinsTest {
    private static final Pattern DRIVE_ROOT = Pattern.compile("^[A-Za-z]:/");

    private PathBuiltinsTest() {}

    public static void main(String[] args) {
        try {
            run(GbFs.defaultBase());
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    public static void run(Path base) throws IOException {
        GbFs fs = new GbFs(base);
        List<Boolean> results = new ArrayList<>();
        String probePath = "examples/tmp_pathprobe";
        DirRef home = new DirRef(probePath);
        if ("folder".equals(fs.fileType(probePath))) {
            fs.deleteTree(home);
        }
        fs.makeDir(home);
        DirRef inner = new DirRef(probePath + "/sub");
        fs.makeDir(inner);
        FileRef note = new FileRef(probePath + "/note.txt");
        fs.write(note, "hi");

        results.add(check("a regular file is a file", "file", fs.fileType(note)));
        results.add(check("a directory is a folder", "folder", fs.fileType(inner)));
        results.add(check("a missing path is unknown", true, fs.fileType(probePath + "/nope") == UNKNOWN));
        results.add(check("and a device is neither", "other", deviceType(fs, "/dev/null", "NUL")));

        Object direct = fs.realPath(note);
        Object roundabout = fs.realPath(probePath + "/sub/../note.txt");
        results.add(check("a .. in the middle resolves away", direct, roundabout));
        Object dotted = fs.realPath("examples/./tmp_pathprobe/./note.txt");
        results.add(check("and so does a .", direct, dotted));
        String directPath = GbPrint.format(direct);
        results.add(check("the answer is absolute", true,
                directPath.startsWith("/") || DRIVE_ROOT.matcher(directPath).find()));
        results.add(check("it ends at the file it names", "note.txt", fileName(direct)));
        results.add(check("a missing path is unknown", true, fs.realPath(probePath + "/nope") == UNKNOWN));
        results.add(check("and so is a path under a missing directory", true,
                fs.realPath(probePath + "/nope/deeper.txt") == UNKNOWN));
        Object loopBack = fs.realPath(probePath + "/sub/../sub");
        results.add(check("out and back is where you started", fs.realPath(inner), loopBack));

        fs.delete(note);
        fs.delete(inner);
        fs.delete(home);
        results.add(check("the probe cleaned up after itself", true, fs.fileType(home) == UNKNOWN));

        String probe = "examples/money_cookbook";
        DirRef pd = new DirRef(probe);
        results.add(check("list takes a string", fs.list(pd), fs.list(probe)));
        results.add(check("files takes a string", fs.files(pd), fs.files(probe)));
        results.add(check("folders takes a string", fs.folders(pd), fs.folders(probe)));
        results.add(check("and the probe actually listed something", true, !fs.list(probe).isEmpty()));

        String expected = "list expects a string or directory reference";
        results.add(check("a number is still refused", expected, listError(fs, 42)));
        FileRef fref = new FileRef("examples/path_builtins_test.bas");
        results.add(check("a file reference is still refused", expected, listError(fs, fref)));

        int bad = 0;
        for (boolean verdict : results) {
            if (!verdict) {
                bad++;
            }
        }
        print("");
        print("checks: " + results.size());
        print("mismatches: " + bad);
    }

    static Object deviceType(GbFs fs, String primary, String fallback) {
        Object type = fs.fileType(primary);
        return type == UNKNOWN ? fs.fileType(fallback) : type;
    }

    private static String listError(GbFs fs, Object argument) throws IOException {
        try {
            fs.list(argument);
            return "";
        } catch (IllegalArgumentException e) {
            return e.getMessage();
        }
    }

    private static boolean check(String label, Object expected, Object actual) {
        if (Objects.equals(expected, actual)) {
            print("ok   " + label);
            return true;
        }
        print("MISMATCH " + label + ": expected '" + GbPrint.format(expected)
                + "', got '" + GbPrint.format(actual) + "'");
        return false;
    }
}
