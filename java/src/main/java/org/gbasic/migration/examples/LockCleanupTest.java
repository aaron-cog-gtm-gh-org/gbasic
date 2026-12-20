package org.gbasic.migration.examples;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Path;

import org.gbasic.migration.runtime.GbFs;
import org.gbasic.migration.runtime.GbFs.FileRef;

import static org.gbasic.migration.runtime.GbPrint.print;

public final class LockCleanupTest {
    private LockCleanupTest() {}

    public static void main(String[] args) {
        run(GbFs.defaultBase());
    }

    public static void run(Path base) {
        GbFs fs = new GbFs(base);
        FileRef file = new FileRef("examples/tmp_lock_cleanup_test.txt");
        GbFs.Lock lock;
        try {
            lock = fs.lock(file);
        } catch (IOException e) {
            print(System.err, e.getMessage());
            lock = null;
        }
        try (GbFs.Lock held = lock) {
            print("locked");
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
