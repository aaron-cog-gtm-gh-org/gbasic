package org.gbasic.migration.examples;

import java.util.Locale;

import org.gbasic.migration.runtime.GbText;

import static org.gbasic.migration.runtime.GbPrint.print;

public final class LowerUpperModifierTest {
    private LowerUpperModifierTest() {}

    public static void main(String[] args) {
        String name = "Joe Jones".toLowerCase(Locale.ROOT);
        print(name);

        String label = "abc".toUpperCase(Locale.ROOT);
        print(label);

        String command = normalizeCommand("  LOOK  ");
        print(command);

        String a = "both spellings".toUpperCase(Locale.ROOT);
        print(a);
        String b = "WORK NOW".toLowerCase(Locale.ROOT);
        print(b);
        String c = GbText.trim("  and trim  ");
        print(c);
    }

    static String normalizeCommand(String text) {
        String command = GbText.trim(text);
        return command.toLowerCase(Locale.ROOT);
    }
}
