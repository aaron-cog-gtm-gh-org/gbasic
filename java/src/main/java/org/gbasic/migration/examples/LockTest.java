package org.gbasic.migration.examples;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Path;

import org.gbasic.migration.runtime.GbFs;
import org.gbasic.migration.runtime.GbFs.FileRef;

import static org.gbasic.migration.runtime.GbPrint.print;

public final class LockTest {
    private LockTest() {}

    public static void main(String[] args) {
        try {
            run(GbFs.defaultBase());
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    public static void run(Path base) throws IOException {
        GbFs fs = new GbFs(base);
        FileRef file = new FileRef("examples/tmp_lock_test.txt");
        GbFs.Lock lock;
        try {
            lock = fs.lock(file);
        } catch (IOException e) {
            print(System.err, e.getMessage());
            lock = null;
        }
        try (GbFs.Lock held = lock) {
            if (held != null) {
                held.write("locked write\n");
                held.append("still locked\n");
            }
        }
        print(fs.read(file));
    }
}
