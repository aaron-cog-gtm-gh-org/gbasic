package org.gbasic.migration.examples;

import org.gbasic.migration.runtime.GbFiles;
import org.gbasic.migration.runtime.GoldenTestSupport;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class FileExamplesParityTest {
    @TempDir Path root;

    @Test
    void dirV01ListsFixtureInSourceOrder() throws IOException {
        Path examples = Files.createDirectory(root.resolve("examples"));
        Files.createFile(examples.resolve("z.txt"));
        Files.createDirectory(examples.resolve("a-folder"));
        Files.createFile(examples.resolve("a-folder/child"));
        Files.createFile(examples.resolve(".hidden"));
        Files.createFile(examples.resolve("😀"));
        Files.createFile(examples.resolve("\uE000"));
        assertEquals(".hidden\na-folder\nz.txt\n\uE000\n😀\n", stdout(DirTest::run));
        assertTrue(Files.exists(examples.resolve("a-folder/child")));
    }

    @Test
    void dirV02ListsEmptyDirectory() throws IOException {
        Files.createDirectory(root.resolve("examples"));
        assertEquals("", stdout(DirTest::run));
    }

    @Test
    void dirV03MissingDirectoryIsNotEmpty() {
        refusal(DirTest::run, "dir_test.gb:3:1: list could not read directory: examples (No such file or directory)");
    }

    @Test
    void dmV01CreatesAndDeletesBothWays() throws IOException {
        Path examples = Files.createDirectory(root.resolve("examples"));
        golden("directory_management_test.gb", DirectoryManagementTest::run);
        assertFalse(Files.exists(examples.resolve("phase2_directory_management_test")));
    }

    @Test
    void dmV02ExistingDirectoryIsNotSuccess() throws IOException {
        Path child = Files.createDirectories(root.resolve("examples/phase2_directory_management_test"));
        Path sentinel = Files.writeString(child.resolve("sentinel"), "keep");
        refusal(DirectoryManagementTest::run, "directory_management_test.gb:4:1: could not create directory: "
                + "examples/phase2_directory_management_test");
        assertEquals("keep", Files.readString(sentinel));
    }

    @Test
    void dmV03MissingParentIsNotCreated() {
        refusal(DirectoryManagementTest::run, "directory_management_test.gb:4:1: could not create directory: "
                + "examples/phase2_directory_management_test");
        assertFalse(Files.exists(root.resolve("examples")));
    }

    @Test
    void fcV01CountsUtf8AsciiAndEmptyFiles() throws IOException {
        Path examples = Files.createDirectory(root.resolve("examples"));
        for (String name : new String[] {"tmp_file_counts.txt", "tmp_file_counts_ascii.txt", "tmp_file_counts_empty.txt"}) {
            Files.writeString(examples.resolve(name), "stale stale stale");
        }
        golden("file_counts_test.bas", FileCountsTest::run);
        try (var remaining = Files.list(examples)) {
            assertEquals(0L, remaining.count());
        }
    }

    @Test
    void fcV02CheckUsesRenderedEqualityAndPrintsMismatch() {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (PrintStream out = new PrintStream(bytes, true, StandardCharsets.UTF_8)) {
            FileCountsTest.check(out, "fixture ", 12, "12");
            FileCountsTest.check(out, "fixture ", 12, 13);
        }
        assertEquals("ok   fixture \nMISMATCH fixture : got 12, want 13\n",
                bytes.toString(StandardCharsets.UTF_8));
    }

    @Test
    void fcV03MissingParentFailsOnFirstWrite() {
        refusal(FileCountsTest::run, "file_counts_test.bas:36:5: could not write file: "
                + "examples/tmp_file_counts.txt (No such file or directory)");
        assertFalse(Files.exists(root.resolve("examples")));
    }

    @Test
    void fmV01CopiesMovesListsAndCleansUp() throws IOException {
        Path fixture = Files.createDirectories(root.resolve("examples/file_management_fixture"));
        Files.writeString(fixture.resolve("README.md"), "fixture");
        golden("file_management_test.gb", FileManagementTest::run);
        try (var remaining = Files.list(fixture)) {
            assertEquals(java.util.List.of(fixture.resolve("README.md")), remaining.toList());
        }
    }

    @Test
    void fmV02DeletesStaleFilesAndFiltersEntries() throws IOException {
        Path fixture = Files.createDirectories(root.resolve("examples/file_management_fixture"));
        for (String suffix : new String[] {"source", "copied", "moved", "extra"}) {
            Files.writeString(fixture.resolve("phase1_" + suffix + ".txt"), "stale");
        }
        Path folder = Files.createDirectory(fixture.resolve("phase1_folder"));
        Path unrelated = Files.writeString(fixture.resolve("other.txt"), "keep");
        Path dangling = Files.createSymbolicLink(fixture.resolve("phase1_dangling"), Path.of("missing"));

        assertEquals("""
                true
                phase one

                true
                false
                phase one

                unknown: examples/file_management_fixture/phase1_dangling
                file: examples/file_management_fixture/phase1_extra.txt
                file: examples/file_management_fixture/phase1_moved.txt
                file: examples/file_management_fixture/phase1_source.txt
                true
                true
                false
                false
                """, stdout(FileManagementTest::run));
        for (String suffix : new String[] {"source", "copied", "moved"}) {
            assertFalse(Files.exists(fixture.resolve("phase1_" + suffix + ".txt")));
        }
        assertEquals("stale", Files.readString(fixture.resolve("phase1_extra.txt")));
        assertEquals("keep", Files.readString(unrelated));
        assertTrue(Files.isDirectory(folder));
        assertTrue(Files.isSymbolicLink(dangling));
    }

    @Test
    void fmV03MissingFixtureFailsOnFirstWrite() {
        refusal(FileManagementTest::run, "file_management_test.gb:17:1: could not write file: "
                + "examples/file_management_fixture/phase1_source.txt (No such file or directory)");
        assertFalse(Files.exists(root.resolve("examples")));
    }

    @Test
    void fmV04DoesNotDeleteNonemptyDirectoryAtSourcePath() throws IOException {
        nonemptyDirectory(FileManagementTest::run, "file_management_test.gb:8:5",
                "examples/file_management_fixture/phase1_source.txt");
    }

    @Test
    void foV01OverwritesWithoutTruncatingAndExtendsAtEof() throws IOException {
        Files.createDirectory(root.resolve("examples"));
        golden("file_overwrite_test.gb", FileOverwriteTest::run);
        assertFalse(Files.exists(root.resolve("examples/tmp_file_overwrite_test.txt")));
    }

    @Test
    void foV02DeletesStaleFile() throws IOException {
        Files.createDirectory(root.resolve("examples"));
        Path target = Files.writeString(root.resolve("examples/tmp_file_overwrite_test.txt"), "stale stale stale");
        golden("file_overwrite_test.gb", FileOverwriteTest::run);
        assertFalse(Files.exists(target));
    }

    @Test
    void foV03MissingParentFailsOnWrite() {
        refusal(FileOverwriteTest::run, "file_overwrite_test.gb:7:1: could not write file: "
                + "examples/tmp_file_overwrite_test.txt (No such file or directory)");
        assertFalse(Files.exists(root.resolve("examples")));
    }

    @Test
    void foV04DoesNotDeleteNonemptyDirectoryAtFilePath() throws IOException {
        nonemptyDirectory(FileOverwriteTest::run, "file_overwrite_test.gb:4:5",
                "examples/tmp_file_overwrite_test.txt");
    }

    @Test
    void ftV01WritesAppendsAndLeavesFile() throws IOException {
        Files.createDirectory(root.resolve("examples"));
        golden("file_test.gb", FileTest::run);
        assertEquals("line one\nline two\nline three\n", Files.readString(root.resolve("examples/tmp_file_test.txt")));
    }

    @Test
    void ftV02TruncatesExistingFileBeforeAppending() throws IOException {
        Files.createDirectory(root.resolve("examples"));
        Path target = Files.writeString(root.resolve("examples/tmp_file_test.txt"), "1234567890".repeat(5));
        golden("file_test.gb", FileTest::run);
        assertEquals("line one\nline two\nline three\n", Files.readString(target));
    }

    @Test
    void ftV03MissingParentFailsOnWrite() {
        refusal(FileTest::run, "file_test.gb:3:1: could not write file: "
                + "examples/tmp_file_test.txt (No such file or directory)");
        assertFalse(Files.exists(root.resolve("examples")));
    }

    private void golden(String source, GbFiles.Program program) throws IOException {
        GoldenTestSupport.assertStdout("examples/" + source, args -> {
            try {
                program.run(root, System.out);
            } catch (GbFiles.Failure failure) {
                fail(failure);
            }
        });
    }

    private String stdout(GbFiles.Program program) throws GbFiles.Failure {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (PrintStream out = new PrintStream(bytes, true, StandardCharsets.UTF_8)) {
            program.run(root, out);
        }
        return bytes.toString(StandardCharsets.UTF_8);
    }

    private void refusal(GbFiles.Program program, String diagnostic) {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (PrintStream out = new PrintStream(bytes, true, StandardCharsets.UTF_8)) {
            GbFiles.Failure failure = assertThrows(GbFiles.Failure.class, () -> program.run(root, out));
            assertEquals("runtime error at examples/" + diagnostic, failure.getMessage());
        }
        assertEquals(0, bytes.size());
    }

    private void nonemptyDirectory(GbFiles.Program program, String site, String target) throws IOException {
        Path directory = Files.createDirectories(root.resolve(target));
        Path sentinel = Files.writeString(directory.resolve("sentinel"), "keep");
        refusal(program, site + ": delete: " + target + " is a folder with something in it; delete_tree("
                + target + ") removes it and everything inside");
        assertEquals("keep", Files.readString(sentinel));
    }
}
