package org.gbasic.migration.examples.bag;

import org.gbasic.migration.runtime.GbNumber;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static java.nio.charset.StandardCharsets.UTF_8;
import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BagTest {
    @TempDir Path directory;

    @Test
    void generatedDemoMatchesSourceTranscript() {
        assertEquals("""
                The Lantern Room

                Cellar
                A cold stone cellar.
                A brass key lies here.
                >You cannot take that.
                >The key is old but sturdy.
                >You are not carrying that.
                >Taken.
                >Nothing happens.
                >Garden
                A walled garden with a locked gate.
                >You cannot go that way.
                >The key turns. The gate opens.
                >Tunnel
                A low tunnel beyond the gate.
                >You are carrying: brass key
                >Dropped.
                >You are not carrying that.
                >Goodbye.
                """, play(GeneratedAdventure.demo(), "take key\nexamine brass key\nuse brass key\ntake brass key\n"
                + "use brass key\nnorth\nnorth\nuse brass key extra\nnorth\ninventory\ndrop brass key\ndrop brass key\nquit\n"));
    }

    @Test
    void triggerOrderDeterminesExitEvenWhenActionHasAnUnrecognizedName() {
        var demo = GeneratedAdventure.demo();
        var original = demo.triggers().get(0);
        var closes = new GeneratedAdventure.Trigger(original.itemId(), original.areaId(), "ignored",
                original.fromArea(), original.direction(), GbNumber.integer(0), "Shut.");
        var project = new GeneratedAdventure.Project(demo.title(), demo.areas(), demo.items(), List.of(original, closes));
        String output = play(project, "take brass key\nnorth\nuse brass key\nnorth\nquit\n");
        assertTrue(output.endsWith(">The key turns. The gate opens.\nShut.\n>You cannot go that way.\n>Goodbye.\n"), output);
    }

    @Test
    void addAndListRecordsFromEmptyProject() {
        String stdout = run("n\n2\n4\n6\nother\n1\n Den \nWarm\n0\n0\n0\n0\n0\n0\n2\n"
                + "3\nrock\na grey rock\n1\nN\nplain\n\n4\n5\n1\n1\n OPEN \n1\n NORTH \n0\nGate clicks\n6\n8\n");
        for (String expected : List.of("No areas yet.", "No items yet.", "No triggers yet.", "Unknown choice.",
                "[1] Den\n    Warm\n    exits n/s/e/w/u/d: 0/0/0/0/0/0", "[1] rock in area 1\n    a grey rock",
                "[1] use item 1 in area 1 to open north from 1 to 0\n    Gate clicks", "Choice: Goodbye.")) {
            assertTrue(stdout.contains(expected + "\n"), stdout);
        }
    }

    @Test
    void nativeDemoGenerationMatchesTheTrackedArtifact() throws Exception {
        Path target = Path.of("examples", "bag", "generated_adventure.bas");
        Files.createDirectories(directory.resolve(target).getParent());
        String stdout = run(" YES \n7\n8\n");
        assertTrue(stdout.contains("Choice: Generated examples/bag/generated_adventure.bas\nProject: The Lantern Room\n"));
        assertArrayEquals(Files.readAllBytes(repo().resolve(target)), Files.readAllBytes(directory.resolve(target)));
    }

    @Test
    void sampleRoundTripUsesNativeEncodingAndFailedLoadKeepsProject() throws Exception {
        Path sample = repo().resolve("examples/bag/sample.bag");
        Files.copy(sample, directory.resolve("sample.bag"));
        String stdout = run("n\n10\nsample.bag\n9\nsaved.bag\n9\n\n10\n\n10\nmissing.bag\n8\n");
        assertEquals(Files.readString(sample).stripTrailing(), Files.readString(directory.resolve("saved.bag")));
        assertTrue(stdout.contains("Loaded project from sample.bag\nProject: Sample BAG Project\n"));
        assertTrue(stdout.contains("Saved project to saved.bag\n"));
        assertTrue(stdout.contains("Save cancelled.\n"));
        assertTrue(stdout.contains("Load cancelled.\n"));
        assertTrue(stdout.contains("Could not load project: could not read file: missing.bag (No such file or directory)\n"
                + "\nBAG: BASIC Adventure Generator\nProject: Sample BAG Project\n"));
    }

    @Test
    void emptyProjectReportsNativeDecodeErrorAndReturnsToMenu() throws Exception {
        Files.createFile(directory.resolve("empty.bag"));
        String stdout = run("n\n10\nempty.bag\n8\n");
        assertTrue(stdout.contains("Could not load project: decode error: expected value at byte 0\n"), stdout);
        assertTrue(stdout.endsWith("Choice: Goodbye.\n"), stdout);
    }

    @Test
    void invalidNumericAreaAnswerStops() {
        assertEquals("number modifier expects a valid number string",
                assertThrows(IllegalArgumentException.class, () -> run("n\n1\nDen\nWarm\ninvalid\n")).getMessage());
    }

    private static Path repo() {
        return Path.of(System.getProperty("gbasic.repo.root"));
    }

    private static ByteArrayInputStream input(String text) {
        return new ByteArrayInputStream(text.getBytes(UTF_8));
    }

    private String run(String text) {
        var bytes = new ByteArrayOutputStream();
        Bag.run(input(text), new PrintStream(bytes, true, UTF_8), directory);
        return bytes.toString(UTF_8);
    }

    private static String play(GeneratedAdventure.Project project, String text) {
        var bytes = new ByteArrayOutputStream();
        GeneratedAdventure.play(project, input(text), new PrintStream(bytes, true, UTF_8));
        return bytes.toString(UTF_8);
    }
}
