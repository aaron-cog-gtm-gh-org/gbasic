package org.gbasic.migration.examples;

import java.util.List;
import java.util.function.Consumer;
import java.util.function.IntConsumer;
import org.gbasic.migration.runtime.GbPrint;

public final class WhileTest {
    private WhileTest() {}

    public static void main(String[] args) {
        count(0, 3, GbPrint::print);

        int i = 5;
        while (i < 3) {
            GbPrint.print("bad");
        }
        GbPrint.print("done");

        printItems(List.of("a", "b", "c"), GbPrint::print);
    }

    static void count(int i, int limit, IntConsumer print) {
        while (i < limit) {
            print.accept(i);
            i++;
        }
    }

    static void printItems(List<String> items, Consumer<String> print) {
        int i = 0;
        while (i < items.size()) {
            print.accept(items.get(i));
            i++;
        }
    }
}
