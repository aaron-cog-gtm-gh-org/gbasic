package org.gbasic.migration.examples;

import org.gbasic.migration.runtime.GbFiles;
import org.gbasic.migration.runtime.GbPrint;

import java.io.PrintStream;
import java.nio.file.Path;

public final class FileManagementTest {
    private FileManagementTest() {}

    public static void main(String[] args) {
        GbFiles.launch(FileManagementTest::run);
    }

    public static void run(Path root, PrintStream out) throws GbFiles.Failure {
        GbFiles fs = new GbFiles(root, "examples/file_management_test.gb", 1);
        String folder = "examples/file_management_fixture";
        String prefix = folder + "/phase1_";
        String source = prefix + "source.txt";
        String copied = prefix + "copied.txt";
        String moved = prefix + "moved.txt";

        if (fs.exists(source)) {
            fs.delete(source, 8, 5);
        }
        if (fs.exists(copied)) {
            fs.delete(copied, 11, 5);
        }
        if (fs.exists(moved)) {
            fs.delete(moved, 14, 5);
        }

        fs.write(source, "phase one\n", 17);
        GbPrint.print(out, fs.copy(source, copied, 19));
        fs.printFile(out, copied, 20);
        GbPrint.print(out, fs.move(copied, moved, 21));
        GbPrint.print(out, fs.exists(copied));
        fs.printFile(out, moved, 23);

        for (var entry : fs.list(folder, true, 25)) {
            if (entry.path().startsWith(prefix)) {
                GbPrint.print(out, entry.type() + ": " + entry.path());
            }
        }

        GbPrint.print(out, fs.delete(source, 33));
        GbPrint.print(out, fs.delete(moved, 34));
        GbPrint.print(out, fs.exists(source));
        GbPrint.print(out, fs.exists(moved));
    }
}
