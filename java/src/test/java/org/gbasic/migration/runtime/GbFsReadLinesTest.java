package org.gbasic.migration.runtime;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;

class GbFsReadLinesTest {
    @TempDir Path root;

    @Test
    void joinedLinesKeepBytesAndWarnOncePerSiteAndExecution() throws IOException {
        var fs = new GbFs(root);
        var first = new GbFs.FileRef("first");
        var second = new GbFs.FileRef("second");
        var site = new GbFs.ReadSite("example.bas", 13, 9);
        var otherSite = new GbFs.ReadSite("example.bas", 13, 10);
        byte[] input = {(byte) 0xef, (byte) 0xbb, (byte) 0xbf, '\r', '\n',
                'x', (byte) 0xff, 0, '\r', 'y', '\r', '\n', '\r', '\n'};
        byte[] joined = {'\n', 'x', (byte) 0xff, 0, '\r', 'y', '\n'};
        Files.write(root.resolve(first.path()), input);
        Files.write(root.resolve(second.path()), input);
        var stderr = new ByteArrayOutputStream();
        try (var err = new PrintStream(stderr, true, StandardCharsets.UTF_8)) {
            var warnings = new GbFs.ReadWarnings(err);
            assertArrayEquals(joined, fs.readJoinedLines(first, site, warnings));
            assertArrayEquals(joined, fs.readJoinedLines(second, site, warnings));
            assertArrayEquals(joined, fs.readJoinedLines(second, otherSite, warnings));
            assertArrayEquals(joined, fs.readJoinedLines(second, site, new GbFs.ReadWarnings(err)));
        }
        String prefix = "warning: read_lines: the text begins with a UTF-8 byte-order mark "
                + "(EF BB BF, written by Windows tools before the first character); it was skipped at example.bas:13:";
        assertEquals(prefix + "9 [2132]\n" + prefix + "10 [2132]\n" + prefix + "9 [2132]\n",
                stderr.toString(StandardCharsets.UTF_8));
        assertArrayEquals(input, Files.readAllBytes(root.resolve(first.path())));
        assertArrayEquals(input, Files.readAllBytes(root.resolve(second.path())));
    }
}
