package org.gbasic.migration.examples;

import org.gbasic.migration.runtime.GbFiles;
import org.gbasic.migration.runtime.GbPrint;

import java.io.PrintStream;
import java.nio.file.Path;

public final class FileTest {
    private FileTest() {}

    public static void main(String[] args) {
        GbFiles.launch(FileTest::run);
    }

    public static void run(Path root, PrintStream out) throws GbFiles.Failure {
        GbFiles fs = new GbFiles(root, "examples/file_test.gb", 1);
        String f = "examples/tmp_file_test.txt";
        fs.write(f, "line one\nline two\n", 3);
        GbPrint.print(out, fs.exists(f));
        GbPrint.print(out, fs.fileSize(f, 5));
        GbPrint.print(out, fs.lineCount(f, 6));
        fs.printFile(out, f, 7);

        fs.append(f, "line three\n", 9);
        GbPrint.print(out, fs.lineCount(f, 10));
    }
}
