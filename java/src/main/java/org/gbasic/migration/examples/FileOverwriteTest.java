package org.gbasic.migration.examples;

import org.gbasic.migration.runtime.GbFiles;
import org.gbasic.migration.runtime.GbPrint;

import java.io.PrintStream;
import java.nio.file.Path;

public final class FileOverwriteTest {
    private FileOverwriteTest() {}

    public static void main(String[] args) {
        GbFiles.launch(FileOverwriteTest::run);
    }

    public static void run(Path root, PrintStream out) throws GbFiles.Failure {
        GbFiles fs = new GbFiles(root, "examples/file_overwrite_test.gb", 1);
        String f = "examples/tmp_file_overwrite_test.txt";
        if (fs.exists(f)) {
            fs.delete(f, 4, 5);
        }

        fs.write(f, "ABCDEFGHIJ", 7);
        GbPrint.print(out, fs.overwrite(f, "xyz", 3, 8));
        fs.printFile(out, f, 9);

        GbPrint.print(out, fs.overwrite(f, "", 0, 11));
        fs.printFile(out, f, 12);

        GbPrint.print(out, fs.overwrite(f, "KLM", fs.fileSize(f, 14), 14));
        fs.printFile(out, f, 15);

        GbPrint.print(out, fs.delete(f, 17));
        GbPrint.print(out, fs.exists(f));
    }
}
