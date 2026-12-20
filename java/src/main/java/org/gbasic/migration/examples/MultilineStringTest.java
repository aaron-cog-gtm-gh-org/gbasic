package org.gbasic.migration.examples;

import java.util.List;

import static org.gbasic.migration.runtime.GbPrint.print;

public final class MultilineStringTest {
    private record Room(String name, String description) {}

    private MultilineStringTest() {}

    public static void main(String[] args) {
        String description = "You are in a stone hall.\nWater drips from the ceiling.\nA passage leads north.";
        print(description);

        Room room = new Room("Hall", "A square room.\nThe walls are damp.");
        print(room.description());

        List<String> lines = List.of("first\nsecond", "third");
        print(lines.get(0));
        print(lines.get(1));

        String prefix = "Header:\n";
        print(prefix + "body");

        print(echo("Function line one.\nFunction line two."));

        String escaped = "escape still works:\nquote: \"ok\"\\done";
        print(escaped);
    }

    static String echo(String text) {
        return text;
    }
}
