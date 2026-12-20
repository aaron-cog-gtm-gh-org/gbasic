package org.gbasic.migration.stdlib;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.DirectoryIteratorException;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.StringJoiner;

public final class Filetree {
    private static final Comparator<String> NAME_ORDER = (a, b) ->
            Arrays.compareUnsigned(a.getBytes(StandardCharsets.UTF_8), b.getBytes(StandardCharsets.UTF_8));

    private Filetree() {}

    public record Node(String name, String path, String kind, boolean expanded, List<Node> children) {
        public Node {
            children = List.copyOf(children);
        }
    }

    public record Row(String name, String path, String kind, int depth, boolean expanded) {}

    public static List<Node> scan(String path, Collection<String> expanded) {
        if (path.indexOf('\0') >= 0) {
            throw new IllegalArgumentException("dir modifier: a path cannot contain an interior NUL byte");
        }
        List<String> dirs = new ArrayList<>();
        List<String> files = new ArrayList<>();
        if (path.isEmpty()) {
            return List.of();
        }
        try (var entries = Files.newDirectoryStream(Path.of(path))) {
            for (Path entry : entries) {
                (Files.isDirectory(entry) ? dirs : files).add(entry.getFileName().toString());
            }
        } catch (IOException | DirectoryIteratorException | InvalidPathException | SecurityException e) {
            return List.of();
        }
        dirs.sort(NAME_ORDER);
        files.sort(NAME_ORDER);
        List<Node> nodes = new ArrayList<>();
        for (String name : dirs) {
            String child = path + "/" + name;
            boolean open = expanded.contains(child);
            nodes.add(new Node(name, child, "dir", open, open ? scan(child, expanded) : List.of()));
        }
        for (String name : files) {
            nodes.add(new Node(name, path + "/" + name, "file", false, List.of()));
        }
        return List.copyOf(nodes);
    }

    public static List<Row> flatten(List<Node> nodes) {
        List<Row> rows = new ArrayList<>();
        flattenInto(nodes, 0, rows);
        return List.copyOf(rows);
    }

    private static void flattenInto(List<Node> nodes, int depth, List<Row> rows) {
        for (Node node : nodes) {
            rows.add(new Row(node.name(), node.path(), node.kind(), depth, node.expanded()));
            if ("dir".equals(node.kind()) && node.expanded()) {
                flattenInto(node.children(), depth + 1, rows);
            }
        }
    }

    public static int visibleCount(List<Node> nodes) {
        return flatten(nodes).size();
    }

    public static String dump(List<Node> nodes) {
        StringJoiner lines = new StringJoiner("\n");
        for (Row row : flatten(nodes)) {
            String marker = "dir".equals(row.kind()) ? (row.expanded() ? "v " : "> ") : "  ";
            lines.add("  ".repeat(row.depth()) + marker + row.name());
        }
        return lines.toString();
    }
}
