package org.gbasic.migration.examples;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.PosixFilePermissions;

import org.gbasic.migration.runtime.GoldenTestSupport;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.api.Assumptions.assumeFalse;

class PersistTestTest {
    private static final String GOLDEN = "loaded status=loaded theme=dark recent=10\nabsent status=missing\n"
            + "corrupt status=corrupt reported=true\ntext roundtrip=true\n";

    @TempDir
    Path tmp;

    // PT-V01: examples/persist_test.bas:7-34 against /tmp/gbasic_persist_example
    @Test
    void ptV01_matchesGolden() throws IOException {
        GoldenTestSupport.assertStdout("examples/persist_test.bas", PersistTest::main);
    }

    // PT-V02 (PT-R01..R09): a fresh home is created, every file written and the run is quiet on stderr.
    @Test
    void ptV02_freshHomeWritesEveryFile() throws IOException {
        Path home = tmp.resolve("a/b");
        WaveOwnershipStreams run = WaveOwnershipStreams.capture((o, e) -> PersistTest.run(home.toString(), o, e));
        assertEquals(GOLDEN, run.out());
        assertEquals("", run.err());
        assertEquals(0, run.status());
        assertEquals("{\"schema_version\":1,\"theme\":\"dark\",\"recent\":10}",
                Files.readString(home.resolve("settings.json")));
        assertEquals("{ this is not json ]", Files.readString(home.resolve("broken.json")));
        assertEquals("line one\n", Files.readString(home.resolve("notes.txt")));
        assertFalse(Files.exists(home.resolve("absent.json")));
        assertFalse(Files.exists(home.resolve("settings.json.tmp")));
        assertFalse(Files.exists(home.resolve("notes.txt.tmp")));
    }

    // PT-V03 (PT-R02, PT-R10): rerun over leftovers overwrites in place, same output.
    @Test
    void ptV03_rerunOverwrites() throws IOException {
        Path home = Files.createDirectories(tmp.resolve("home"));
        Files.writeString(home.resolve("settings.json"), "stale");
        Files.writeString(home.resolve("broken.json"), "{\"ok\": true}");
        WaveOwnershipStreams run = WaveOwnershipStreams.capture((o, e) -> PersistTest.run(home.toString(), o, e));
        assertEquals(GOLDEN, run.out());
        assertEquals(0, run.status());
    }

    // PT-V04 (PT-E01): the home is a regular file.
    @Test
    void ptV04_homeIsAFile() throws IOException {
        Path home = Files.writeString(tmp.resolve("afile"), "");
        assertFailure(home, "", "runtime error at examples/../stdlib/persist.bas:44:9: could not create directory: "
                + home + " exists and is not a directory\n");
    }

    // PT-V05 (PT-E01): the parent directory refuses writes.
    @Test
    void ptV05_homeParentNotWritable() throws IOException {
        assumeFalse("root".equals(System.getProperty("user.name")), "root ignores directory permissions");
        Path ro = Files.createDirectory(tmp.resolve("ro"));
        Files.setPosixFilePermissions(ro, PosixFilePermissions.fromString("r-xr-xr-x"));
        try {
            Path home = ro.resolve("sub");
            assertFailure(home, "", "runtime error at examples/../stdlib/persist.bas:44:9: could not create directory: "
                    + home + " (Permission denied)\n");
        } finally {
            Files.setPosixFilePermissions(ro, PosixFilePermissions.fromString("rwxr-xr-x"));
        }
    }

    // PT-V06 (PT-E02): settings.json is a directory, so the rename at stdlib/persist.bas:61 fails.
    @Test
    void ptV06_settingsIsDirectory() throws IOException {
        Path home = Files.createDirectories(tmp.resolve("h/settings.json")).getParent();
        assertFailure(home, "", "runtime error at examples/../stdlib/persist.bas:61:9: could not atomically replace"
                + " file: " + home + "/settings.json.tmp -> " + home + "/settings.json (Is a directory)\n");
    }

    // PT-V07 (PT-E03): broken.json is a directory, so the plain write at examples/persist_test.bas:23 fails.
    @Test
    void ptV07_brokenIsDirectory() throws IOException {
        Path home = Files.createDirectories(tmp.resolve("h/broken.json")).getParent();
        assertFailure(home, "loaded status=loaded theme=dark recent=10\nabsent status=missing\n",
                "runtime error at examples/persist_test.bas:23:3: could not write file: " + home
                        + "/broken.json (Is a directory)\n");
    }

    // PT-V08 (PT-E04): notes.txt.tmp is a directory, so the scratch write at stdlib/persist.bas:73 fails.
    @Test
    void ptV08_notesScratchIsDirectory() throws IOException {
        Path home = Files.createDirectories(tmp.resolve("h/notes.txt.tmp")).getParent();
        assertFailure(home, "loaded status=loaded theme=dark recent=10\nabsent status=missing\n"
                + "corrupt status=corrupt reported=true\n",
                "runtime error at examples/../stdlib/persist.bas:73:9: could not write file: " + home
                        + "/notes.txt.tmp (Is a directory)\n");
    }

    // PT-V09 (PT-R04): absent.json present as a directory reads as corrupt, not missing; exit 0.
    @Test
    void ptV09_absentAsDirectoryIsCorruptButQuiet() throws IOException {
        Path home = Files.createDirectories(tmp.resolve("h/absent.json")).getParent();
        WaveOwnershipStreams run = WaveOwnershipStreams.capture((o, e) -> PersistTest.run(home.toString(), o, e));
        assertTrue(run.out().contains("absent status=corrupt\n"), run.out());
        assertEquals(0, run.status());
    }

    private static void assertFailure(Path home, String stdout, String stderr) {
        WaveOwnershipStreams run = WaveOwnershipStreams.capture((o, e) -> PersistTest.run(home.toString(), o, e));
        assertEquals(stdout, run.out());
        assertEquals(stderr, run.err());
        assertEquals(1, run.status());
    }
}
