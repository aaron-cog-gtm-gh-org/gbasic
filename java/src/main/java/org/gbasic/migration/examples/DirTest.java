package org.gbasic.migration.examples;

import org.gbasic.migration.runtime.GbFiles;
import org.gbasic.migration.runtime.GbPrint;

import java.io.PrintStream;
import java.nio.file.Path;

public final class DirTest {
    private DirTest() {}

    public static void main(String[] args) {
        GbFiles.launch(DirTest::run);
    }

    public static void run(Path root, PrintStream out) throws GbFiles.Failure {
        GbFiles fs = new GbFiles(root, "examples/dir_test.gb", 1);
        for (var item : fs.list("examples", false, 3)) {
            GbPrint.print(out, item.name());
        }
    }
}
