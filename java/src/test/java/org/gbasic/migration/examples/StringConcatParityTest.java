package org.gbasic.migration.examples;

import java.io.IOException;

import org.gbasic.migration.runtime.GbNumber;
import org.gbasic.migration.runtime.GbPrint;
import org.junit.jupiter.api.Test;

import static org.gbasic.migration.runtime.GoldenTestSupport.assertStdout;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;

class StringConcatParityTest {
    @Test
    void golden() throws IOException {
        assertStdout("examples/string_concat_test.bas", StringConcatTest::main);
    }

    @Test
    void additionTypesR01R02R06() {
        // examples/string_concat_test.bas:1-6,18
        GbNumber one = GbNumber.integer(1);
        assertEquals("age 1", StringConcatTest.add("age ", one));
        assertEquals("1 year", StringConcatTest.add(one, " year"));
        assertEquals("value nothing", StringConcatTest.add("value ", GbPrint.Missing.NOTHING));
        assertEquals("value unknown", StringConcatTest.add("value ", GbPrint.Missing.UNKNOWN));
        GbNumber sum = assertInstanceOf(GbNumber.class, StringConcatTest.add(one, GbNumber.integer(2)));
        assertEquals(GbNumber.Kind.INTEGER, sum.kind());
        assertEquals("3", sum.toString());
    }
}
