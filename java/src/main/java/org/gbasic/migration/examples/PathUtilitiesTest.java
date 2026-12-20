package org.gbasic.migration.examples;

import org.gbasic.migration.runtime.GbFs.DirRef;
import org.gbasic.migration.runtime.GbFs.FileRef;

import static org.gbasic.migration.runtime.GbFs.directoryName;
import static org.gbasic.migration.runtime.GbFs.extension;
import static org.gbasic.migration.runtime.GbFs.fileName;
import static org.gbasic.migration.runtime.GbFs.joinPath;
import static org.gbasic.migration.runtime.GbPrint.print;

public final class PathUtilitiesTest {
    private PathUtilitiesTest() {}

    public static void main(String[] args) {
        DirRef folder = new DirRef("/home/matt/");
        FileRef file = new FileRef("/home/matt/archive.tar.gz");

        print(joinPath("/home/matt", "test.txt"));
        print(joinPath(folder, "/test.txt"));
        print(joinPath("/", "test.txt"));
        print(joinPath("", "test.txt"));

        print(fileName("/home/matt/test.txt"));
        print(fileName(file));
        print(directoryName("/home/matt/test.txt"));
        print(directoryName(file));

        print(extension("/home/matt/test.txt"));
        print(extension(file));
        print("[" + extension("/home/matt/README") + "]");
        print("[" + extension("/home/matt/.profile") + "]");

        print(fileName("/home/matt/archive/"));
        print(directoryName("bare"));
        print(joinPath("a", "/b"));
    }
}
