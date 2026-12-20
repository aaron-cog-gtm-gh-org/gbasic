package org.gbasic.migration.runtime;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.io.PrintStream;
import java.net.URI;
import java.nio.ByteBuffer;
import java.nio.channels.FileChannel;
import java.nio.channels.OverlappingFileLockException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.FileVisitResult;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.nio.file.SimpleFileVisitor;
import java.nio.file.attribute.BasicFileAttributes;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.HexFormat;
import java.util.List;
import java.util.Set;

import static java.nio.file.StandardCopyOption.ATOMIC_MOVE;
import static java.nio.file.StandardCopyOption.REPLACE_EXISTING;
import static java.nio.file.StandardOpenOption.APPEND;
import static java.nio.file.StandardOpenOption.CREATE;
import static java.nio.file.StandardOpenOption.WRITE;
import static org.gbasic.migration.runtime.GbPrint.Missing.UNKNOWN;

public final class GbFs {
    private static final String BOM_WARNING = "read_lines: the text begins with a UTF-8 byte-order mark "
            + "(EF BB BF, written by Windows tools before the first character); it was skipped";

    public record FileRef(String path) {}
    public record DirRef(String path) {}
    public record Entry(String name, String path, String type, Object size, Object modified, String relative) {}
    public record ReadSite(String source, int line, int column) {}

    /** Create one scope per program execution and share it across located text reads. */
    public static final class ReadWarnings {
        private final PrintStream err;
        private final Set<ReadSite> warned = new HashSet<>();

        public ReadWarnings(PrintStream err) {
            this.err = err;
        }

        private void skippedBom(ReadSite site) {
            if (warned.add(site)) {
                GbPrint.print(err, "warning: " + BOM_WARNING + " at "
                        + site.source() + ":" + site.line() + ":" + site.column() + " [2132]");
            }
        }
    }

    private final Path base;

    public GbFs(Path base) {
        this.base = base;
    }

    public static Path defaultBase() {
        return Path.of(System.getProperty("gbasic.repo.root", "."));
    }

    public boolean exists(Object reference) {
        String name = pathText(reference, "exists");
        return !name.isEmpty() && Files.exists(base.resolve(name));
    }

    public boolean write(FileRef file, String text) throws IOException {
        Files.writeString(resolve(file.path()), text, StandardCharsets.UTF_8);
        return true;
    }

    public boolean append(FileRef file, String text) throws IOException {
        Files.writeString(resolve(file.path()), text, StandardCharsets.UTF_8, CREATE, APPEND);
        return true;
    }

    public String read(FileRef file) throws IOException {
        return Files.readString(resolve(file.path()), StandardCharsets.UTF_8);
    }

    public byte[] readBytes(FileRef file) throws IOException {
        return Files.readAllBytes(resolve(file.path()));
    }

    public String readLenient(FileRef file) throws IOException {
        return GbText.decodeUtf8(readBytes(file));
    }

    public List<String> readLines(FileRef file) throws IOException {
        byte[] bytes = readBytes(file);
        int skip = bomLength(bytes);
        var decoder = StandardCharsets.UTF_8.newDecoder();
        List<String> lines = new ArrayList<>();
        for (int start = skip; start < bytes.length; ) {
            int end = lineEnd(bytes, start);
            lines.add(decoder.decode(ByteBuffer.wrap(bytes, start, lineLength(bytes, start, end))).toString());
            if (end == bytes.length) break;
            start = end + 1;
        }
        if (skip != 0) {
            GbPrint.print(System.err, BOM_WARNING + " [2132]");
        }
        return List.copyOf(lines);
    }

    /**
     * Implements `join(read_lines(file), "\\n")` without decoding individual lines.
     * The result preserves malformed bytes for downstream parsers.
     */
    public byte[] readJoinedLines(FileRef file, ReadSite site, ReadWarnings warnings) throws IOException {
        byte[] bytes = readBytes(file);
        int skip = bomLength(bytes);
        if (skip != 0) warnings.skippedBom(site);
        var joined = new ByteArrayOutputStream(bytes.length - skip);
        for (int start = skip; start < bytes.length; ) {
            if (start != skip) joined.write('\n');
            int end = lineEnd(bytes, start);
            joined.write(bytes, start, lineLength(bytes, start, end));
            if (end == bytes.length) break;
            start = end + 1;
        }
        return joined.toByteArray();
    }

    private static int bomLength(byte[] bytes) {
        return bytes.length >= 3 && bytes[0] == (byte) 0xef && bytes[1] == (byte) 0xbb && bytes[2] == (byte) 0xbf
                ? 3 : 0;
    }

    private static int lineEnd(byte[] bytes, int start) {
        int end = start;
        while (end < bytes.length && bytes[end] != '\n') end++;
        return end;
    }

    private static int lineLength(byte[] bytes, int start, int end) {
        return end - start - (end > start && bytes[end - 1] == '\r' ? 1 : 0);
    }

    public boolean delete(Object reference) throws IOException {
        Files.delete(resolve(pathText(reference, "delete")));
        return true;
    }

    public boolean deleteTree(Object reference) throws IOException {
        String name = pathText(reference, "delete_tree");
        Path root = resolve(name);
        if (Files.isSymbolicLink(root)) {
            throw new IOException("delete_tree: " + name + " is a symlink, not a tree");
        }
        if (!Files.readAttributes(root, BasicFileAttributes.class).isDirectory()) {
            throw new IOException("delete_tree: " + name + " is not a folder; delete removes a file");
        }
        Files.walkFileTree(root, new SimpleFileVisitor<>() {
            @Override
            public FileVisitResult visitFile(Path file, BasicFileAttributes attributes) throws IOException {
                Files.delete(file);
                return FileVisitResult.CONTINUE;
            }

            @Override
            public FileVisitResult postVisitDirectory(Path directory, IOException error) throws IOException {
                if (error != null) {
                    throw error;
                }
                Files.delete(directory);
                return FileVisitResult.CONTINUE;
            }
        });
        return true;
    }

    public boolean makeDir(Object reference) throws IOException {
        Files.createDirectory(resolve(pathText(reference, "make_dir")));
        return true;
    }

    public long fileSize(FileRef file) throws IOException {
        BasicFileAttributes attributes = Files.readAttributes(resolve(file.path()), BasicFileAttributes.class);
        if (attributes.isDirectory()) {
            throw new IOException("file_size: not a regular file: " + file.path());
        }
        return attributes.size();
    }

    public GbDateTime fileModified(FileRef file) throws IOException {
        return seconds(Files.getLastModifiedTime(resolve(file.path())).toInstant());
    }

    public boolean atomicReplace(FileRef source, FileRef target) throws IOException {
        try {
            Files.move(resolve(source.path()), resolve(target.path()), ATOMIC_MOVE, REPLACE_EXISTING);
            return true;
        } catch (AtomicMoveNotSupportedException e) {
            throw new IOException("atomic_replace requires source and destination on the same filesystem: "
                    + source.path() + " -> " + target.path(), e);
        }
    }

    public Lock lock(FileRef file) throws IOException {
        FileChannel channel = FileChannel.open(resolve(file.path()), CREATE, WRITE);
        try {
            channel.lock();
            return new Lock(channel);
        } catch (IOException | OverlappingFileLockException e) {
            try {
                channel.close();
            } catch (IOException closeError) {
                e.addSuppressed(closeError);
            }
            throw new IOException("could not lock " + file.path() + ": " + e.getMessage(), e);
        }
    }

    public static final class Lock implements AutoCloseable {
        private final FileChannel channel;

        private Lock(FileChannel channel) {
            this.channel = channel;
        }

        public void write(String text) throws IOException {
            channel.truncate(0);
            channel.position(0);
            writeBytes(text);
        }

        public void append(String text) throws IOException {
            channel.position(channel.size());
            writeBytes(text);
        }

        private void writeBytes(String text) throws IOException {
            ByteBuffer bytes = StandardCharsets.UTF_8.encode(text);
            while (bytes.hasRemaining()) {
                channel.write(bytes);
            }
        }

        @Override
        public void close() throws IOException {
            channel.close();
        }
    }

    public Object realPath(Object reference) {
        String name = pathText(reference, "real_path");
        try {
            String real = resolve(name).toRealPath().toString();
            return File.separatorChar == '/' ? real : real.replace(File.separatorChar, '/');
        } catch (IOException e) {
            return UNKNOWN;
        }
    }

    public Object fileType(Object reference) {
        String name = pathText(reference, "file_type");
        try {
            return type(Files.readAttributes(resolve(name), BasicFileAttributes.class));
        } catch (IOException e) {
            return UNKNOWN;
        }
    }

    public List<Entry> list(Object directory) throws IOException {
        return listing(directory, "list");
    }

    public List<Entry> files(Object directory) throws IOException {
        return listing(directory, "files").stream().filter(e -> !e.type().equals("folder")).toList();
    }

    public List<Entry> folders(Object directory) throws IOException {
        return listing(directory, "folders").stream().filter(e -> e.type().equals("folder")).toList();
    }

    private List<Entry> listing(Object directory, String verb) throws IOException {
        String root;
        if (directory instanceof DirRef dir) {
            root = dir.path();
        } else if (directory instanceof String text) {
            root = text;
        } else {
            throw new IllegalArgumentException(verb + " expects a string or directory reference");
        }
        List<Entry> entries = new ArrayList<>();
        try (var children = Files.newDirectoryStream(resolve(root))) {
            for (Path child : children) {
                String name = child.getFileName().toString();
                String path = root.endsWith("/") ? root + name : root + "/" + name;
                try {
                    BasicFileAttributes attributes = Files.readAttributes(child, BasicFileAttributes.class);
                    entries.add(new Entry(name, path, type(attributes),
                            attributes.isDirectory() ? UNKNOWN : attributes.size(),
                            seconds(attributes.lastModifiedTime().toInstant()), name));
                } catch (IOException e) {
                    entries.add(new Entry(name, path, "unknown", UNKNOWN, UNKNOWN, name));
                }
            }
        }
        entries.sort((left, right) -> Arrays.compareUnsigned(left.path().getBytes(StandardCharsets.UTF_8),
                right.path().getBytes(StandardCharsets.UTF_8)));
        return List.copyOf(entries);
    }

    public static String joinPath(Object left, Object right) {
        String a = withoutTrailingSeparators(pathText(left, "join_path"));
        String b = pathText(right, "join_path");
        if (a.isEmpty()) {
            return b;
        }
        int start = 0;
        while (start < b.length() && isSeparator(b.charAt(start))) {
            start++;
        }
        if (start == b.length()) {
            return a;
        }
        return a + (isSeparator(a.charAt(a.length() - 1)) ? "" : "/") + b.substring(start);
    }

    public static String fileName(Object reference) {
        return basename(pathText(reference, "file_name"));
    }

    public static String directoryName(Object reference) {
        String name = withoutTrailingSeparators(pathText(reference, "directory_name"));
        int sep = lastSeparator(name);
        if (sep < 0) {
            return ".";
        }
        return sep == 0 ? "/" : name.substring(0, sep);
    }

    public static String extension(Object reference) {
        String name = basename(pathText(reference, "extension"));
        int dot = name.lastIndexOf('.');
        return dot <= 0 ? "" : name.substring(dot + 1);
    }

    private Path resolve(String name) throws IOException {
        if (name.isEmpty()) {
            throw new NoSuchFileException(name);
        }
        return resolvePath(name);
    }

    public Path resolvePath(String name) {
        checkPath(name, "file operation");
        if (!GbText.hasEscapedBytes(name)) return base.resolve(name);
        String absolute = name.startsWith("/") ? name : base.toAbsolutePath() + "/" + name;
        StringBuilder uri = new StringBuilder("file://");
        if (absolute.startsWith("//")) uri.append('/');
        for (byte b : GbText.encodeUtf8(absolute)) {
            if (b == '/') uri.append('/');
            else uri.append('%').append(HexFormat.of().toHexDigits(b));
        }
        return Path.of(URI.create(uri.toString()));
    }

    private static String type(BasicFileAttributes attributes) {
        return attributes.isRegularFile() ? "file" : attributes.isDirectory() ? "folder" : "other";
    }

    private static GbDateTime seconds(Instant instant) {
        return GbDateTime.utc(Instant.ofEpochSecond(instant.getEpochSecond()));
    }

    private static String pathText(Object reference, String verb) {
        if (reference instanceof String path) {
            return checkPath(path, verb);
        }
        if (reference instanceof FileRef file) {
            return checkPath(file.path(), verb);
        }
        if (reference instanceof DirRef dir) {
            return checkPath(dir.path(), verb);
        }
        throw new IllegalArgumentException(verb + " expects a string, file reference, or directory reference");
    }

    private static String checkPath(String path, String verb) {
        if (path.indexOf('\0') >= 0) {
            throw new IllegalArgumentException(verb + ": a path cannot contain an interior NUL byte");
        }
        return path;
    }

    private static String basename(String path) {
        String name = withoutTrailingSeparators(path);
        return name.substring(lastSeparator(name) + 1);
    }

    private static String withoutTrailingSeparators(String path) {
        int end = path.length();
        while (end > 1 && isSeparator(path.charAt(end - 1))) {
            end--;
        }
        return path.substring(0, end);
    }

    private static int lastSeparator(String path) {
        for (int i = path.length() - 1; i >= 0; i--) {
            if (isSeparator(path.charAt(i))) {
                return i;
            }
        }
        return -1;
    }

    private static boolean isSeparator(char c) {
        return c == '/' || c == File.separatorChar;
    }
}
