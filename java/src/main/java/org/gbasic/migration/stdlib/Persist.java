package org.gbasic.migration.stdlib;

import org.gbasic.migration.runtime.GbPrint;

import java.io.IOException;
import java.nio.file.AccessDeniedException;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.FileAlreadyExistsException;
import java.nio.file.FileSystemException;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.NotDirectoryException;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.function.IntConsumer;

import static org.gbasic.migration.runtime.GbPrint.Missing.NOTHING;

public final class Persist {
    private Persist() {}

    public record ReadStatus(String status, Object value, String message) {}

    public static GbPrint.Missing ensureDir(String path) throws IOException {
        checkPath(path, "make_dir");
        if (path.isEmpty()) {
            throw new IOException("make_dir: the path is empty");
        }
        Path directory = Path.of(path);
        Path current = directory.getRoot();
        for (Path part : directory) {
            current = current == null ? part : current.resolve(part);
            try {
                Files.createDirectory(current);
            } catch (FileAlreadyExistsException e) {
                if (!Files.isDirectory(current)) {
                    throw new IOException("could not create directory: " + current
                            + " exists and is not a directory", e);
                }
            } catch (IOException e) {
                throw new IOException("could not create directory: " + current + " (" + reason(e) + ")", e);
            }
        }
        return NOTHING;
    }

    public static GbPrint.Missing writeAtomic(String path, Object value) throws IOException {
        String text;
        try {
            text = PersistJson.encode(value);
        } catch (PersistJson.Unencodable e) {
            throw new IllegalArgumentException("persist: value is not JSON-encodable for " + path);
        }
        return writeTextAtomic(path, text);
    }

    public static GbPrint.Missing writeTextAtomic(String path, String text) throws IOException {
        checkPath(path, "file modifier");
        String scratch = path + ".tmp";
        try {
            Files.writeString(Path.of(scratch), text);
        } catch (IOException e) {
            throw new IOException("could not write file: " + scratch + " (" + reason(e) + ")", e);
        }
        try {
            Files.move(Path.of(scratch), Path.of(path),
                    StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
        } catch (AtomicMoveNotSupportedException e) {
            String prefix = "Invalid cross-device link".equals(e.getReason())
                    ? "atomic_replace requires source and destination on the same filesystem: "
                    : "could not atomically replace file: ";
            throw replaceError(prefix, scratch, path, e);
        } catch (IOException e) {
            throw replaceError("could not atomically replace file: ", scratch, path, e);
        }
        return NOTHING;
    }

    private static IOException replaceError(String prefix, String scratch, String path, IOException e) {
        return new IOException(prefix + scratch + " -> " + path + " (" + reason(e) + ")", e);
    }

    public static ReadStatus readStatus(String path) {
        return readStatus(path, code -> System.err.println("warning: try_decode: the text begins with a UTF-8"
                + " byte-order mark (EF BB BF, written by Windows tools before the first character);"
                + " it was skipped at stdlib/persist.bas:129 [" + code + "]"));
    }

    public static ReadStatus readStatus(String path, IntConsumer warning) {
        checkPath(path, "file modifier");
        if (path.isEmpty() || !Files.exists(Path.of(path))) {
            return new ReadStatus("missing", NOTHING, "");
        }
        byte[] bytes;
        try {
            bytes = Files.readAllBytes(Path.of(path));
        } catch (IOException e) {
            return new ReadStatus("corrupt", NOTHING, "could not read file: " + path + " (" + reason(e) + ")");
        }
        if (bytes.length >= 3 && bytes[0] == (byte) 0xef && bytes[1] == (byte) 0xbb && bytes[2] == (byte) 0xbf) {
            warning.accept(2132);
        }
        try {
            return new ReadStatus("loaded", PersistJson.decode(bytes), "");
        } catch (PersistJson.Malformed e) {
            return new ReadStatus("corrupt", NOTHING, e.getMessage());
        }
    }

    private static void checkPath(String path, String operation) {
        if (path.indexOf('\0') >= 0) {
            throw new IllegalArgumentException(operation + ": a path cannot contain an interior NUL byte");
        }
    }

    private static String reason(IOException e) {
        if (e instanceof NoSuchFileException) return "No such file or directory";
        if (e instanceof AccessDeniedException) return "Permission denied";
        if (e instanceof NotDirectoryException) return "Not a directory";
        if (e instanceof FileSystemException f && f.getReason() != null) return f.getReason();
        return e.getMessage();
    }
}
