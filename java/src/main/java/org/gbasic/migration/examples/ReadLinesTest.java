package org.gbasic.migration.examples;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Path;
import java.util.List;

import org.gbasic.migration.runtime.GbFs;
import org.gbasic.migration.runtime.GbFs.FileRef;

import static org.gbasic.migration.runtime.GbPrint.print;

public final class ReadLinesTest {
    private ReadLinesTest() {}

    public static void main(String[] args) {
        try {
            run(GbFs.defaultBase());
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    public static void run(Path base) throws IOException {
        GbFs fs = new GbFs(base);
        FileRef normal = new FileRef("examples/tmp_read_lines_normal.txt");
        FileRef empty = new FileRef("examples/tmp_read_lines_empty.txt");
        FileRef blank = new FileRef("examples/tmp_read_lines_blank.txt");
        FileRef last = new FileRef("examples/tmp_read_lines_final.txt");
        List<FileRef> files = List.of(normal, empty, blank, last);
        for (FileRef file : files) {
            if (fs.exists(file)) {
                fs.delete(file);
            }
        }

        fs.write(normal, "hello\nworld\n");
        fs.write(empty, "");
        fs.write(blank, "hello\n\n  world  \n");
        fs.write(last, "last line without newline");

        printLines(fs, "normal", normal);
        print("empty: " + fs.readLines(empty).size());
        printLines(fs, "blank", blank);
        printLines(fs, "final", last);

        for (FileRef file : files) {
            fs.delete(file);
        }
    }

    private static void printLines(GbFs fs, String heading, FileRef file) throws IOException {
        print(heading);
        for (String line : fs.readLines(file)) {
            print("[" + line + "]");
        }
    }
}
