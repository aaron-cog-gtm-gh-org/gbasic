package org.gbasic.migration.runtime;

import java.io.IOException;
import java.io.PrintStream;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.nio.file.AccessDeniedException;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.DirectoryIteratorException;
import java.nio.file.DirectoryNotEmptyException;
import java.nio.file.FileAlreadyExistsException;
import java.nio.file.FileSystemException;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.NoSuchFileException;
import java.nio.file.NotDirectoryException;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.nio.file.attribute.BasicFileAttributes;
import java.nio.file.attribute.PosixFileAttributeView;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public final class GbFiles {
    public record Entry(String name, String path, String type) {}

    @FunctionalInterface
    public interface Program {
        void run(Path root, PrintStream out) throws Failure;
    }

    public static final class Failure extends IOException {
        private Failure(String message, Throwable cause) {
            super(message, cause);
        }
    }

    private final Path root;
    private final String source;
    private final int column;

    public GbFiles(Path root, String source, int column) {
        this.root = root;
        this.source = source;
        this.column = column;
    }

    public static void launch(Program program) {
        try {
            program.run(Path.of("."), System.out);
        } catch (Failure failure) {
            GbPrint.print(System.err, failure.getMessage());
            System.exit(1);
        }
    }

    public boolean exists(String path) {
        return Files.exists(root.resolve(path));
    }

    public boolean makeDir(String path, int line) throws Failure {
        try {
            Files.createDirectory(root.resolve(path));
            return true;
        } catch (IOException ex) {
            throw failure(line, "could not create directory: " + path, ex);
        }
    }

    public boolean delete(String path, int line) throws Failure {
        return delete(path, line, column);
    }

    public boolean delete(String path, int line, int atColumn) throws Failure {
        return delete(path, line, atColumn, false);
    }

    public boolean deleteDirectory(String path, int line) throws Failure {
        return delete(path, line, column, true);
    }

    private boolean delete(String path, int line, int atColumn, boolean directoryReference) throws Failure {
        Path target = root.resolve(path);
        boolean directory = Files.isDirectory(target, LinkOption.NOFOLLOW_LINKS);
        if (directoryReference && !directory) {
            String reason = Files.exists(target, LinkOption.NOFOLLOW_LINKS) ? "not a folder" : "No such file or directory";
            throw failure(line, atColumn, "could not delete folder: " + path + " (" + reason + ")", null);
        }
        try {
            Files.delete(target);
            return true;
        } catch (DirectoryNotEmptyException ex) {
            throw failure(line, atColumn, "delete: " + path + " is a folder with something in it; delete_tree("
                    + path + ") removes it and everything inside", ex);
        } catch (IOException ex) {
            throw failure(line, atColumn, (directory ? "could not delete folder: " : "could not delete ") + path
                    + " (" + reason(ex) + ")", ex);
        }
    }

    public void write(String path, String text, int line) throws Failure {
        write(path, text, line, StandardOpenOption.TRUNCATE_EXISTING);
    }

    public void append(String path, String text, int line) throws Failure {
        write(path, text, line, StandardOpenOption.APPEND);
    }

    private void write(String path, String text, int line, StandardOpenOption mode) throws Failure {
        try {
            Files.write(root.resolve(path), utf8(text), StandardOpenOption.CREATE, StandardOpenOption.WRITE, mode);
        } catch (IOException ex) {
            throw failure(line, "could not write file: " + path + " (" + reason(ex) + ")", ex);
        }
    }

    public byte[] read(String path, int line) throws Failure {
        try {
            return Files.readAllBytes(root.resolve(path));
        } catch (IOException ex) {
            throw failure(line, "could not read file: " + path + " (" + reason(ex) + ")", ex);
        }
    }

    public void printFile(PrintStream out, String path, int line) throws Failure {
        out.writeBytes(read(path, line));
        out.write('\n');
    }

    public long fileSize(String path, int line) throws Failure {
        BasicFileAttributes attrs;
        try {
            attrs = Files.readAttributes(root.resolve(path), BasicFileAttributes.class);
        } catch (IOException ex) {
            throw failure(line, "file_size could not read file metadata: " + path + " (" + reason(ex) + ")", ex);
        }
        if (attrs.isDirectory()) {
            throw failure(line, "file_size: not a regular file: " + path, null);
        }
        return attrs.size();
    }

    public long lineCount(String path, int line) throws Failure {
        byte[] text = read(path, line);
        long lines = text.length != 0 && text[text.length - 1] != '\n' ? 1 : 0;
        for (byte b : text) {
            if (b == '\n') {
                lines++;
            }
        }
        return lines;
    }

    public int charCount(String path, int line) throws Failure {
        return codepointCount(read(path, line));
    }

    public static int codepointCount(byte[] text) {
        int count = 0;
        for (int i = 0; i < text.length; count++) {
            int first = text[i++] & 0xff;
            int tails = first >= 0xc0 && first < 0xf8
                    ? (first < 0xe0 ? 1 : first < 0xf0 ? 2 : 3) : 0;
            if (tails <= text.length - i) {
                int seen = 0;
                while (seen < tails && (text[i + seen] & 0xc0) == 0x80) {
                    seen++;
                }
                if (seen == tails) {
                    i += tails;
                }
            }
        }
        return count;
    }

    public boolean overwrite(String path, String text, long offset, int line) throws Failure {
        if (offset < 0) {
            throw failure(line, "overwrite position must be non-negative", null);
        }
        try (var file = Files.newByteChannel(root.resolve(path), StandardOpenOption.READ, StandardOpenOption.WRITE)) {
            if (offset > file.size()) {
                throw failure(line, "overwrite position is beyond end of file", null);
            }
            file.position(offset);
            ByteBuffer data = ByteBuffer.wrap(utf8(text));
            while (data.hasRemaining()) {
                file.write(data);
            }
            return true;
        } catch (Failure ex) {
            throw ex;
        } catch (IOException ex) {
            throw failure(line, "could not overwrite file: " + path + " (" + reason(ex) + ")", ex);
        }
    }

    public boolean copy(String sourcePath, String targetPath, int line) throws Failure {
        Path from = root.resolve(sourcePath);
        Path to = root.resolve(targetPath);
        String message = "could not copy file: " + sourcePath + " -> " + targetPath;
        if (sourcePath.equals(targetPath)) {
            throw failure(line, message, null);
        }
        boolean openedTarget = false;
        try (var input = Files.newInputStream(from)) {
            try (var output = Files.newOutputStream(to)) {
                openedTarget = true;
                input.transferTo(output);
            }
            var permissions = Files.getFileAttributeView(from, PosixFileAttributeView.class);
            if (permissions != null) {
                Files.setPosixFilePermissions(to, permissions.readAttributes().permissions());
            }
            return true;
        } catch (IOException ex) {
            if (openedTarget) {
                try {
                    Files.deleteIfExists(to);
                } catch (IOException cleanup) {
                    ex.addSuppressed(cleanup);
                }
            }
            throw failure(line, message, ex);
        }
    }

    public boolean move(String sourcePath, String targetPath, int line) throws Failure {
        Path from = root.resolve(sourcePath);
        Path to = root.resolve(targetPath);
        try {
            try {
                Files.move(from, to, StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException ex) {
                Files.move(from, to, StandardCopyOption.REPLACE_EXISTING);
            }
            return true;
        } catch (IOException ex) {
            throw failure(line, "could not move file: " + sourcePath + " -> " + targetPath, ex);
        }
    }

    public List<Entry> list(String directory, boolean filesOnly, int line) throws Failure {
        List<Entry> items = new ArrayList<>();
        try (var paths = Files.newDirectoryStream(root.resolve(directory))) {
            for (Path path : paths) {
                String type = type(path);
                if (!filesOnly || !type.equals("folder")) {
                    String name = path.getFileName().toString();
                    items.add(new Entry(name, directory + "/" + name, type));
                }
            }
        } catch (DirectoryIteratorException ex) {
            throw listFailure(directory, filesOnly, line, ex.getCause());
        } catch (IOException ex) {
            throw listFailure(directory, filesOnly, line, ex);
        }
        items.sort((left, right) -> Arrays.compareUnsigned(utf8(left.path()), utf8(right.path())));
        return items;
    }

    private static String type(Path path) {
        try {
            var attrs = Files.readAttributes(path, BasicFileAttributes.class);
            return attrs.isDirectory() ? "folder" : attrs.isRegularFile() ? "file" : "other";
        } catch (IOException ex) {
            return "unknown";
        }
    }

    private Failure listFailure(String directory, boolean filesOnly, int line, IOException ex) {
        return failure(line, (filesOnly ? "files" : "list") + " could not read directory: " + directory
                + " (" + reason(ex) + ")", ex);
    }

    private Failure failure(int line, String message, Throwable cause) {
        return failure(line, column, message, cause);
    }

    private Failure failure(int line, int atColumn, String message, Throwable cause) {
        return new Failure("runtime error at " + source + ":" + line + ":" + atColumn + ": " + message, cause);
    }

    private static String reason(IOException ex) {
        if (ex instanceof NoSuchFileException) {
            return "No such file or directory";
        }
        if (ex instanceof AccessDeniedException) {
            return "Permission denied";
        }
        if (ex instanceof NotDirectoryException) {
            return "Not a directory";
        }
        if (ex instanceof FileAlreadyExistsException) {
            return "File exists";
        }
        if (ex instanceof FileSystemException fs && fs.getReason() != null) {
            return fs.getReason();
        }
        return ex.getClass().getSimpleName();
    }

    private static byte[] utf8(String text) {
        return text.getBytes(StandardCharsets.UTF_8);
    }
}
