package org.gbasic.migration.examples;

import java.io.IOException;
import java.util.List;

import org.gbasic.migration.runtime.GbText;
import org.junit.jupiter.api.Test;

import static org.gbasic.migration.runtime.GoldenTestSupport.assertStdout;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class SplitJoinParityTest {
    @Test
    void golden() throws IOException {
        assertStdout("examples/split_join_test.bas", SplitJoinTest::main);
    }

    @Test
    void whitespaceR01R02() {
        // examples/split_join_test.bas:1-7
        assertEquals("apple\t \nbanana", GbText.trim("\r apple\t \nbanana\f "));
        assertEquals(List.of("apple", "banana"), GbText.split("\r apple\t \nbanana\f "));
        assertEquals(List.of(), GbText.split(" \r\t"));
    }

    @Test
    void separatorsR03R04() {
        // examples/split_join_test.bas:9-15
        List<String> fields = GbText.split(",apple,,", ",");
        assertEquals(List.of("", "apple", "", ""), fields);
        assertEquals("|apple||", GbText.join(fields, "|"));
        assertThrows(IllegalArgumentException.class, () -> GbText.split("apple", ""));
    }
}
