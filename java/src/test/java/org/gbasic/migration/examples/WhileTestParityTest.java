package org.gbasic.migration.examples;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import org.gbasic.migration.runtime.GoldenTestSupport;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class WhileTestParityTest {
    @Test
    void v01Golden() throws IOException {
        // examples/while_test.bas:1–18
        GoldenTestSupport.assertStdout("examples/while_test.bas", WhileTest::main);
    }

    @Test
    void v02PretestAndZeroBasedArray() {
        // examples/while_test.bas:1–18
        List<Integer> numbers = new ArrayList<>();
        WhileTest.count(0, 3, numbers::add);
        assertEquals(List.of(0, 1, 2), numbers);

        numbers.clear();
        WhileTest.count(2, 3, numbers::add);
        assertEquals(List.of(2), numbers);

        numbers.clear();
        WhileTest.count(3, 3, numbers::add);
        WhileTest.count(5, 3, numbers::add);
        assertEquals(List.of(), numbers);

        List<String> items = new ArrayList<>();
        WhileTest.printItems(List.of("a", "b", "c"), items::add);
        assertEquals(List.of("a", "b", "c"), items);

        items.clear();
        WhileTest.printItems(List.of(), items::add);
        assertEquals(List.of(), items);
    }
}
