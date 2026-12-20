package org.gbasic.migration.examples;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import org.gbasic.migration.stdlib.Persist;

final class PersistExampleIo {
    private static final String LIBRARY = "runtime error at examples/../stdlib/persist.bas:";

    private PersistExampleIo() {}

    static void ensureDir(String path) throws IOException {
        try {
            Persist.ensureDir(path);
        } catch (IOException | IllegalArgumentException e) {
            throw new IOException(LIBRARY + "44:9: " + e.getMessage(), e);
        }
    }

    static void writeAtomic(String path, Object value) throws IOException {
        try {
            Persist.writeAtomic(path, value);
        } catch (IOException e) {
            throw locatedWrite(path, e, 59, 61);
        }
    }

    static void writeTextAtomic(String path, String text) throws IOException {
        try {
            Persist.writeTextAtomic(path, text);
        } catch (IOException e) {
            throw locatedWrite(path, e, 73, 75);
        }
    }

    private static IOException locatedWrite(String path, IOException e, int writeLine, int replaceLine) {
        String message = e.getMessage();
        boolean write = message.startsWith("could not write file: ");
        if (!write && Files.isDirectory(Path.of(path))) {
            message = "could not atomically replace file: " + path + ".tmp -> " + path + " (Is a directory)";
        }
        return new IOException(LIBRARY + (write ? writeLine : replaceLine) + ":9: " + message, e);
    }
}
