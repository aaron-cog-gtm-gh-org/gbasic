package org.gbasic.migration.runtime;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class GbFilesTest {
    @TempDir Path root;

    @Test
    void countsUnterminatedLinesAndUsesTheLenientByteWalker() throws IOException {
        // src/eval.c:2664–2692,14590–14639
        var fs = new GbFiles(root, "fixture", 1);
        byte[] bytes = {10, 0, (byte) 0xc3, (byte) 0xa9, (byte) 0xe2, (byte) 0x82};
        Files.write(root.resolve("text"), bytes);
        assertEquals(2, fs.lineCount("text", 1));
        assertEquals(5, fs.charCount("text", 1));
        assertArrayEquals(bytes, fs.read("text", 1));
    }

    @Test
    void overwriteRefusesOffsetsOutsideTheFileWithoutMutatingIt() throws IOException {
        // src/eval.c:15761–15818
        var fs = new GbFiles(root, "fixture", 1);
        fs.write("text", "é", 1);
        assertEquals("runtime error at fixture:2:1: overwrite position must be non-negative",
                assertThrows(GbFiles.Failure.class, () -> fs.overwrite("text", "x", -1, 2)).getMessage());
        assertEquals("runtime error at fixture:3:1: overwrite position is beyond end of file",
                assertThrows(GbFiles.Failure.class, () -> fs.overwrite("text", "x", 3, 3)).getMessage());
        assertEquals("é", Files.readString(root.resolve("text")));
    }

    @Test
    void readAndSizeRejectMissingFilesAndSizeRejectsDirectories() {
        // src/eval.c:14571–14588,14746–14776
        var fs = new GbFiles(root, "fixture", 1);
        assertEquals("runtime error at fixture:1:1: could not read file: missing (No such file or directory)",
                assertThrows(GbFiles.Failure.class, () -> fs.read("missing", 1)).getMessage());
        assertEquals("runtime error at fixture:2:1: file_size could not read file metadata: missing"
                        + " (No such file or directory)",
                assertThrows(GbFiles.Failure.class, () -> fs.fileSize("missing", 2)).getMessage());
        assertEquals("runtime error at fixture:3:1: file_size: not a regular file: .",
                assertThrows(GbFiles.Failure.class, () -> fs.fileSize(".", 3)).getMessage());
    }
}
