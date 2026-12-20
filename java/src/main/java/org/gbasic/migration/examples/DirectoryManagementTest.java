package org.gbasic.migration.examples;

import org.gbasic.migration.runtime.GbFiles;
import org.gbasic.migration.runtime.GbPrint;

import java.io.PrintStream;
import java.nio.file.Path;

public final class DirectoryManagementTest {
    private DirectoryManagementTest() {}

    public static void main(String[] args) {
        GbFiles.launch(DirectoryManagementTest::run);
    }

    public static void run(Path root, PrintStream out) throws GbFiles.Failure {
        GbFiles fs = new GbFiles(root, "examples/directory_management_test.gb", 1);
        String path = "examples/phase2_directory_management_test";
        GbPrint.print(out, fs.makeDir(path, 4));
        GbPrint.print(out, fs.deleteDirectory(path, 5));
        GbPrint.print(out, fs.makeDir(path, 6));
        GbPrint.print(out, fs.delete(path, 7));
    }
}
