package org.gbasic.migration.examples.adventure;

import org.gbasic.migration.runtime.GoldenTestSupport;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AdventureTest {
    @Test
    void goldenReplayOfRunExamplesSession() throws Exception {
        var stdin = System.in;
        try {
            System.setIn(input("help\nnorth\nnorth\nlook\nsouth\nsouth\ntake lamp\ngo north\nnorth\nlook\neast\nlook\n"
                    + "take note\nread note\nwest\nsouth\neast\ntake brass key\nwest\nwest\nnorth\nlook\ninventory\n"
                    + "drop note\ninventory\nquit\n"));
            GoldenTestSupport.assertStdout("examples/adventure/adventure.bas", Adventure::main);
        } finally {
            System.setIn(stdin);
        }
    }

    @Test
    void darkItemAndUnknownCommandRefusals() {
        String stdout = play("  NORTH \r\nnorth\neast\ntake note\nread note\nread lamp\ndrop note\ntake absent\ngo\nquit");
        assertEquals("""
                The Lantern Room

                The cellar is cold and low. Stone steps lead north.
                A brass lamp rests beside a cracked barrel.
                >You are in a narrow hall. The cellar lies south, the library north, the kitchen east, and the garden west.
                >The library is too dark to read. Shelves loom like walls.
                >The study is black. You need a light to search it.
                >It is too dark to find the note.
                >It is too dark to read here.
                >You do not see a lamp here.
                >You are not carrying that.
                >You cannot take that.
                >I do not understand that command.
                >Goodbye.
                """, stdout);
    }

    @Test
    void gateNeedsKeyOnceAndTunnelCannotContinueNorth() {
        assertEquals("""
                >The iron gate is locked.
                >You are in a narrow hall. The cellar lies south, the library north, the kitchen east, and the garden west.
                >The kitchen smells of cold ashes. A back window looks toward the garden.
                A brass key hangs from a nail by the stove.
                >Taken.
                >You are in a narrow hall. The cellar lies south, the library north, the kitchen east, and the garden west.
                >Wet paths cross a moonlit garden. The hall is east.
                A locked iron gate blocks the path north.
                >The brass key turns. The gate opens.
                A brick tunnel runs under the garden. Damp air moves from the north, but the passage has collapsed.
                >The collapsed tunnel blocks the way.
                >Wet paths cross a moonlit garden. The hall is east.
                The iron gate to the north stands open.
                >Goodbye.
                """, play("north\nwest\nnorth\neast\neast\ntake key\nwest\nwest\nnorth\nnorth\nsouth\nquit\n")
                .split("(?=>The iron gate is locked\\.)")[1]);
    }

    @Test
    void eofIsNotABlankCommand() {
        var bytes = new ByteArrayOutputStream();
        assertEquals("trim expects a string", assertThrows(IllegalArgumentException.class,
                () -> Adventure.play(input("\n"), new PrintStream(bytes, true, StandardCharsets.UTF_8))).getMessage());
        assertTrue(bytes.toString(StandardCharsets.UTF_8).endsWith("\n>>"));
    }

    private static String play(String commands) {
        var bytes = new ByteArrayOutputStream();
        Adventure.play(input(commands), new PrintStream(bytes, true, StandardCharsets.UTF_8));
        return bytes.toString(StandardCharsets.UTF_8);
    }

    private static ByteArrayInputStream input(String text) {
        return new ByteArrayInputStream(text.getBytes(StandardCharsets.UTF_8));
    }
}
