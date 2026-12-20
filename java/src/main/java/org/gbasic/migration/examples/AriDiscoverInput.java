package org.gbasic.migration.examples;

import java.io.IOException;
import java.nio.file.AccessDeniedException;
import java.nio.file.FileSystemException;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import org.gbasic.migration.runtime.GbError;
import org.gbasic.migration.runtime.GbFs;
import org.gbasic.migration.runtime.GbPrint;

final class AriDiscoverInput {
    static final Path CWD = Path.of(".");

    private AriDiscoverInput() {}

    static String read(Path cwd, String path, String source, int line, int column) {
        try {
            return fileSystem(cwd, path).readLenient(new GbFs.FileRef(path));
        } catch (IOException error) {
            throw fileError(path, source, line, column, error);
        }
    }

    static byte[] readBytes(Path cwd, String path, String source, int line, int column) {
        try {
            return fileSystem(cwd, path).readBytes(new GbFs.FileRef(path));
        } catch (IOException error) {
            throw fileError(path, source, line, column, error);
        }
    }

    private static GbFs fileSystem(Path cwd, String path) throws IOException {
        GbFs fs = new GbFs(cwd);
        Path resolved = fs.resolvePath(path);
        if (cwd.equals(CWD) && !Files.exists(resolved)) {
            fs = new GbFs(GbFs.defaultBase());
            resolved = fs.resolvePath(path);
        }
        if (path.endsWith("/") && Files.exists(resolved) && !Files.isDirectory(resolved)) {
            throw new FileSystemException(path, null, "Not a directory");
        }
        return fs;
    }

    private static GbError fileError(String path, String source, int line, int column, IOException error) {
        String reason;
        if (error instanceof NoSuchFileException) {
            reason = "No such file or directory";
        } else if (error instanceof AccessDeniedException) {
            reason = "Permission denied";
        } else if (error instanceof FileSystemException fs && fs.getReason() != null) {
            reason = fs.getReason();
        } else {
            reason = error.getMessage();
        }
        return new GbError("could not read file: " + path + " (" + reason + ")", 1004, source, line, column);
    }

    static void fail(GbError error, String... frames) {
        GbPrint.print(System.err, "runtime error at " + error.source() + ":" + error.line() + ":" + error.column()
                + ": " + error.getMessage());
        for (String frame : frames) {
            GbPrint.print(System.err, "  in " + frame);
        }
        System.exit(1);
    }
}
