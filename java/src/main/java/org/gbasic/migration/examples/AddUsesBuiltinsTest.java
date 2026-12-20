package org.gbasic.migration.examples;

import org.gbasic.migration.runtime.GbNumber;
import org.gbasic.migration.runtime.GbPrint;

import java.util.Locale;
import java.util.stream.IntStream;

public final class AddUsesBuiltinsTest {
    private AddUsesBuiltinsTest() {}

    public static void main(String[] args) {
        int[] scores = {1, 2, 3};
        GbPrint.print(GbNumber.inexact(IntStream.of(scores).average().orElseThrow()));
        GbPrint.print("ada".toUpperCase(Locale.ROOT));
    }
}
