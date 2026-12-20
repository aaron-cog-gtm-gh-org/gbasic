package org.gbasic.migration.stdlib;

import org.gbasic.migration.runtime.GoldenTestSupport;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FiletreeTest {
    @Test
    void flattenAndDumpAnEmptyTree() {
        assertEquals(List.of(), Filetree.flatten(List.of()));
        assertEquals("", Filetree.dump(List.of()));
    }

    @TempDir Path root;

    @Test
    void exampleStdout() throws IOException {
        Files.createDirectories(root.resolve("src/inner"));
        Files.writeString(root.resolve("a.txt"), "a");
        Files.writeString(root.resolve("src/b.txt"), "b");
        Files.writeString(root.resolve("src/inner/c.txt"), "c");
        GoldenTestSupport.assertStdout("examples/filetree_test.bas", args -> {
            String path = args[0];
            var collapsed = Filetree.scan(path, Set.of());
            System.out.println("-- collapsed: directories present, contents not scanned");
            printRows(collapsed);
            System.out.println("-- src expanded");
            printRows(Filetree.scan(path, Set.of(path + "/src")));
            System.out.println("visible rows collapsed=" + Filetree.visibleCount(collapsed));
        }, root.toString());
    }

    private static void printRows(List<Filetree.Node> nodes) {
        for (var row : Filetree.flatten(nodes)) {
            System.out.println("  " + "  ".repeat(row.depth()) + row.kind() + " " + row.name());
        }
    }

    @Test
    void fA_sortingExpansionAndDump() throws IOException {
        Files.createDirectory(root.resolve("Z"));
        Files.createDirectories(root.resolve("a/k"));
        Files.writeString(root.resolve("a/k/leaf"), "");
        Files.writeString(root.resolve("A.txt"), "");
        Files.writeString(root.resolve("z.txt"), "");
        var collapsed = Filetree.scan(root.toString(), Set.of(root + "/a/k", root + "/A.txt"));
        assertEquals("> Z\n> a\n  A.txt\n  z.txt", Filetree.dump(collapsed));
        assertEquals(4, Filetree.visibleCount(collapsed));
        assertFalse(collapsed.get(2).expanded());
        var expanded = Filetree.scan(root.toString(), Set.of(root + "/a", root + "/a/k"));
        assertEquals("> Z\nv a\n  v k\n      leaf\n  A.txt\n  z.txt", Filetree.dump(expanded));
        assertEquals(new Filetree.Row("leaf", root + "/a/k/leaf", "file", 2, false),
                Filetree.flatten(expanded).get(3));
        assertTrue(expanded.get(1).expanded());
    }

    @Test
    void fB_emptyAndUnavailableRoot() throws IOException {
        assertEquals("dir modifier: a path cannot contain an interior NUL byte",
                assertThrows(IllegalArgumentException.class, () -> Filetree.scan("dir\0tail", Set.of())).getMessage());
        Path file = Files.writeString(root.resolveSibling(root.getFileName() + "-file"), "");
        try {
            for (String path : List.of(root.toString(), root + "/absent", file.toString(), "")) {
                var empty = Filetree.scan(path, Set.of());
                assertEquals(List.of(), empty);
                assertEquals(List.of(), Filetree.flatten(empty));
                assertEquals(0, Filetree.visibleCount(empty));
                assertEquals("", Filetree.dump(empty));
            }
        } finally {
            Files.delete(file);
        }
    }

    @Test
    void fC_linksLiteralPathAndRefresh() throws IOException {
        Files.createDirectory(root.resolve("dir"));
        Files.createSymbolicLink(root.resolve("link"), Path.of("dir"));
        Files.createSymbolicLink(root.resolve("broken"), Path.of("missing"));
        String path = root + "/";
        var old = Filetree.scan(path, Set.of(path + "/link"));
        assertEquals(List.of(new Filetree.Node("dir", path + "/dir", "dir", false, List.of()),
                new Filetree.Node("link", path + "/link", "dir", true, List.of()),
                new Filetree.Node("broken", path + "/broken", "file", false, List.of())), old);
        Files.delete(root.resolve("broken"));
        Files.writeString(root.resolve("dir/.new"), "");
        assertEquals("> dir\nv link\n  broken", Filetree.dump(old));
        assertEquals("> dir\nv link\n    .new", Filetree.dump(Filetree.scan(path, Set.of(path + "/link"))));
    }
}
