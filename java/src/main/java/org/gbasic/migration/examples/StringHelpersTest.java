package org.gbasic.migration.examples;

import java.io.PrintStream;

import static org.gbasic.migration.runtime.GbPrint.print;

public final class StringHelpersTest {
    private StringHelpersTest() {}

    public static void main(String[] args) {
        print(replaceLiteral("hello", "l", "x"));
        print(replaceLiteral("hello world", "o", "0"));
        print(replaceLiteral("abc", "x", "y"));
        printAffixes(System.out);
        printRepeats(System.out);
    }

    static String replaceLiteral(String text, String needle, String replacement) {
        if (needle.isEmpty()) {
            throw new IllegalArgumentException("replace: search string cannot be empty");
        }
        return text.replace(needle, replacement);
    }

    static void printAffixes(PrintStream out) {
        print(out, "hello".startsWith("he"));
        print(out, "hello".startsWith("lo"));
        print(out, "hello".startsWith(""));
        print(out, "hello".endsWith("lo"));
        print(out, "hello".endsWith("he"));
        print(out, "hello".endsWith(""));
    }

    static void printRepeats(PrintStream out) {
        print(out, "ha".repeat(3));
        print(out, "x".repeat(1));
        print(out, "test".repeat(0));
    }
}
