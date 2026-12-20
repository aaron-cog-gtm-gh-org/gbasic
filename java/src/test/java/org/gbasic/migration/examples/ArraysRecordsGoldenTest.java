package org.gbasic.migration.examples;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import org.gbasic.migration.runtime.GbArrays;
import org.gbasic.migration.runtime.GbNumber;
import org.junit.jupiter.api.Test;

import static org.gbasic.migration.runtime.GbPrint.Missing.NOTHING;
import static org.gbasic.migration.runtime.GbPrint.Missing.UNKNOWN;
import static org.gbasic.migration.runtime.GoldenTestSupport.assertStdout;
import static org.junit.jupiter.api.Assertions.*;

final class ArraysRecordsGoldenTest {
    @Test
    void arrayAppendPrependTest_v01() throws Exception {
        assertStdout("examples/array_append_prepend_test.bas", ArrayAppendPrependTest::main);
    }

    @Test
    void arrayCowTest_v01() throws Exception {
        var stderr = new ByteArrayOutputStream();
        var previous = System.err;
        try (var capture = new PrintStream(stderr, true, StandardCharsets.UTF_8)) {
            System.setErr(capture);
            assertStdout("examples/array_cow_test.bas", ArrayCowTest::main);
        } finally {
            System.setErr(previous);
        }
        assertEquals("warning: this changes `arr`, a COPY of what the caller passed "
                + "(a function gets its own copy of a record or array), and `mutate_first` never hands "
                + "`arr` back afterwards -- the change is lost when it returns. Return it (`return arr`) "
                + "and assign it at the call (`x = mutate_first(x)`). at examples/array_cow_test.bas:12:5 [2125]\n",
                stderr.toString(StandardCharsets.UTF_8));
    }

    @Test
    void arrayInsertRemoveTest_v01() throws Exception {
        assertStdout("examples/array_insert_remove_test.bas", ArrayInsertRemoveTest::main);
    }

    @Test
    void arrayReverseTest_v01() throws Exception {
        assertStdout("examples/array_reverse_test.bas", ArrayReverseTest::main);
    }

    @Test
    void arraySortTest_v01() throws Exception {
        assertStdout("examples/array_sort_test.bas", ArraySortTest::main);
    }

    @Test
    void arrayTakeTest_v01() throws Exception {
        assertStdout("examples/array_take_test.bas", ArrayTakeTest::main);
    }

    @Test
    void arrayUniqueTest_v01() throws Exception {
        assertStdout("examples/array_unique_test.bas", ArrayUniqueTest::main);
    }

    @Test
    void chainedMethodTest_v01() throws Exception {
        assertStdout("examples/chained_method_test.bas", ChainedMethodTest::main);
    }

    @Test
    void constructorTest_v01() throws Exception {
        assertStdout("examples/constructor_test.bas", ConstructorTest::main);
    }

    @Test
    void serializeRoundtripTest_v01() throws Exception {
        assertStdout("examples/serialize_roundtrip_test.bas", SerializeRoundtripTest::main);
    }

    @Test
    void appendPrepend_v02() {
        var values = new ArrayList<>(List.of("b"));
        assertEquals(List.of("b", "c"), GbArrays.append(values, "c"));
        assertEquals(List.of("a", "b", "c"), GbArrays.prepend(values, "a"));
        assertEquals(List.of("a", "b", "c"), values);
        var base = List.of("a", "b");
        assertEquals(List.of("a", "b", "c"), ArrayAppendPrependTest.addTail(base));
        assertEquals(List.of("a", "b"), base);
    }

    @Test
    void insertRemove_v02() {
        var values = new ArrayList<>(List.of("a", "c"));
        assertEquals(List.of("a", "b", "c"), GbArrays.insert(values, 1, "b"));
        assertEquals(List.of("b", "c"), GbArrays.remove(values, 0));
        assertEquals(List.of("b", "c", "d"), GbArrays.insert(values, values.size(), "d"));
        assertThrows(IndexOutOfBoundsException.class, () -> GbArrays.remove(values, values.size()));
        var base = List.of("x", "y");
        assertEquals(List.of("y"), ArrayInsertRemoveTest.withoutFirst(base));
        assertEquals(List.of("x", "y"), base);
    }

    @Test
    void reverse_v02() {
        var base = List.of("x", "y");
        assertEquals(List.of("y", "x"), ArrayReverseTest.reversedCopy(base));
        assertEquals(List.of("x", "y"), base);
        assertEquals(List.of(), GbArrays.reverse(new ArrayList<String>()));
        assertEquals(List.of("solo"), GbArrays.reverse(new ArrayList<>(List.of("solo"))));
        var values = new ArrayList<>(List.of("a", "b", "c"));
        assertEquals(List.of("c", "b", "a"), GbArrays.reverse(values));
        assertEquals(List.of("c", "b", "a"), values);
    }

    @Test
    void sort_v02() {
        var mixed = new ArrayList<Object>(List.of(GbNumber.integer(3), UNKNOWN, GbNumber.integer(1), NOTHING));
        GbArrays.sort(mixed);
        assertEquals("1,3,unknown,nothing", GbArrays.join(mixed, ","));
        var absences = new ArrayList<Object>(List.of(UNKNOWN, NOTHING, UNKNOWN));
        assertEquals(List.of(UNKNOWN, NOTHING, UNKNOWN), GbArrays.sort(absences));
        assertEquals(List.of(), GbArrays.sort(new ArrayList<>()));
        assertEquals(List.of("solo"), GbArrays.sort(new ArrayList<>(List.of("solo"))));
        var base = List.of("b", "a");
        assertEquals(List.of("a", "b"), ArraySortTest.sortedCopy(base));
        assertEquals(List.of("b", "a"), base);
    }

    @Test
    void take_v02() {
        var values = new ArrayList<Object>(List.of(NOTHING, "a", "b"));
        assertSame(NOTHING, GbArrays.takeFirst(values));
        assertEquals("b", GbArrays.takeLast(values));
        assertEquals(List.of("a"), values);
        assertEquals("a", GbArrays.takeFirst(values));
        assertThrows(IllegalArgumentException.class, () -> GbArrays.takeLast(values));
        var base = List.of("a", "b");
        assertEquals("b", ArrayTakeTest.takeCopy(base));
        assertEquals(List.of("a", "b"), base);
    }

    @Test
    void unique_v02() {
        var values = new ArrayList<Object>(List.of(NOTHING, UNKNOWN, NOTHING, UNKNOWN));
        assertEquals(List.of(NOTHING, UNKNOWN), GbArrays.unique(values));
        assertEquals(List.of(NOTHING, UNKNOWN), values);
        var nums = new ArrayList<>(List.of(GbNumber.integer(1), GbNumber.integer(2), GbNumber.integer(1)));
        assertEquals("1,2", GbArrays.join(GbArrays.unique(nums), ","));
        var base = List.of("a", "a", "b");
        assertEquals(List.of("a", "b"), ArrayUniqueTest.uniqueCopy(base));
        assertEquals(List.of("a", "a", "b"), base);
    }

    @Test
    void cow_v02() {
        var base = ArrayCowTest.nums(1, 2, 3);
        assertEquals("42", ArrayCowTest.mutateFirst(base).toString());
        assertEquals("1", ArrayCowTest.readFirst(base).toString());
        var made = ArrayCowTest.makeArray();
        made.set(0, GbNumber.integer(9));
        assertEquals("0", ArrayCowTest.makeArray().get(0).toString());
        var nested = ArrayCowTest.nestedArrays();
        var changed = GbArrays.copy(nested);
        changed.set(0, GbArrays.copy(changed.get(0)));
        changed.get(0).set(0, GbNumber.integer(77));
        assertEquals("1", nested.get(0).get(0).toString());
        assertEquals("4", changed.get(1).get(1).toString());
        var appended = GbArrays.copy(GbArrays.append(base, GbNumber.integer(4)));
        appended.set(0, GbNumber.integer(5));
        assertEquals("1,2,3,4", GbArrays.join(base, ","));
        assertTrue(GbArrays.structurallyEqual(ArrayCowTest.nums(1, 2, 3, 4), base));
        assertFalse(GbArrays.structurallyEqual(appended, base));
    }

    @Test
    void chained_v02() {
        var run = new ChainedMethodTest();
        assertEquals("10", run.bump().area().toString());
        assertEquals(1, run.count());
        assertEquals("x=10", run.bump().label());
        assertEquals(2, run.count());
        assertEquals("sq=9", ChainedMethodTest.makeBox(GbNumber.integer(3)).label());
    }

    @Test
    void constructor_v02() {
        var source = new ConstructorTest.Prototype();
        var derived = source.derive("alice", GbNumber.integer(100), ConstructorTest::initializeAccount);
        var next = derived.derive("bob", GbNumber.integer(50), null);
        assertEquals("acct:alice", derived.label);
        assertEquals("acct:bob", next.label);
        assertEquals("55", next.deposit(GbNumber.integer(5)).toString());
        assertEquals("100", derived.balance.toString());
        assertEquals("", source.label);
        var plain = source.derive(null, null, null);
        assertEquals("", plain.label);
        assertEquals("0", plain.balance.toString());
    }
}
