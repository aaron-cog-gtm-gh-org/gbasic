package org.gbasic.migration.examples;

import org.gbasic.migration.runtime.GbFiles;
import org.gbasic.migration.runtime.GbPrint;

import java.io.PrintStream;
import java.nio.file.Path;

public final class FileCountsTest {
    private FileCountsTest() {}

    public static void main(String[] args) {
        GbFiles.launch(FileCountsTest::run);
    }

    public static void run(Path root, PrintStream out) throws GbFiles.Failure {
        GbFiles fs = new GbFiles(root, "examples/file_counts_test.bas", 5);
        String f = "examples/tmp_file_counts.txt";
        fs.write(f, "héllo world\n", 36);
        check(out, "bytes counts bytes     ", fs.fileSize(f, 38), 13);
        check(out, "chars counts codepoints", fs.charCount(f, 39), 12);
        check(out, "lines counts lines     ", fs.lineCount(f, 40), 1);
        check(out, "the two verbs differ   ", fs.charCount(f, 46) != fs.fileSize(f, 46), true);

        byte[] text = fs.read(f, 51);
        check(out, "chars agrees with len  ", fs.charCount(f, 52), GbFiles.codepointCount(text));
        check(out, "bytes agrees with count", fs.fileSize(f, 53), text.length);

        String g = "examples/tmp_file_counts_ascii.txt";
        fs.write(g, "abc\n", 59);
        check(out, "ASCII: bytes = 4       ", fs.fileSize(g, 60), 4);
        check(out, "ASCII: chars = 4 too   ", fs.charCount(g, 61), 4);
        check(out, "ASCII: the two agree   ", fs.charCount(g, 62) == fs.fileSize(g, 62), true);

        String e = "examples/tmp_file_counts_empty.txt";
        fs.write(e, "", 66);
        check(out, "empty: bytes = 0       ", fs.fileSize(e, 67), 0);
        check(out, "empty: chars = 0       ", fs.charCount(e, 68), 0);
        check(out, "empty: lines = 0       ", fs.lineCount(e, 69), 0);

        fs.delete(f, 71);
        fs.delete(g, 72);
        fs.delete(e, 73);
    }

    static void check(PrintStream out, String label, Object got, Object want) {
        String actual = GbPrint.format(got);
        String expected = GbPrint.format(want);
        if (actual.equals(expected)) {
            GbPrint.print(out, "ok   " + label);
        } else {
            GbPrint.print(out, "MISMATCH " + label + ": got " + actual + ", want " + expected);
        }
    }
}
