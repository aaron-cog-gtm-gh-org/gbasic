package org.gbasic.migration.examples;

import java.io.IOException;
import java.math.BigDecimal;
import java.util.List;

import org.gbasic.migration.examples.PbiNestedArrayTest.Prototype;
import org.gbasic.migration.examples.PbiNestedArrayTest.Serials;
import org.gbasic.migration.runtime.GbNumber;
import org.gbasic.migration.runtime.GbPrint;
import org.gbasic.migration.runtime.GbRecord;
import org.gbasic.migration.runtime.GbRecord.Field;
import org.gbasic.migration.runtime.GbRecord.Method;
import org.gbasic.migration.runtime.GoldenTestSupport;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

class ArraysRecordsParityTest {
    @Test
    void pbiNestedArrayV01() throws IOException {
        GoldenTestSupport.assertStdout("examples/pbi_nested_array_test.bas", PbiNestedArrayTest::main);
    }

    @Test
    void pbiNestedArrayV02() {
        // examples/pbi_nested_array_test.bas:19-25
        assertEquals("MISMATCH trial: got 4, want 5", PbiNestedArrayTest.check("trial", 4, 5));
    }

    @Test
    void pbiNestedArrayV03() {
        // examples/pbi_nested_array_test.bas:13-18,27,43-64
        Serials serials = new Serials();
        Prototype engine = PbiNestedArrayTest.engine(serials);
        assertEquals(0L, engine.get("serial"));
        assertEquals(0L, serials.count());
        List<String> tags = List.of("x", "y");
        Prototype original = Prototype.of(PbiNestedArrayTest.Field.copy("racks",
                List.of(tags, List.of(engine.derive()))));
        Prototype first = original.derive();
        Prototype second = first.derive();
        assertEquals(1L, PbiNestedArrayTest.serialAt(original, "racks", 1, 0));
        assertEquals(2L, PbiNestedArrayTest.serialAt(first, "racks", 1, 0));
        assertEquals(3L, PbiNestedArrayTest.serialAt(second, "racks", 1, 0));
        assertEquals(tags, ((List<?>) second.get("racks")).get(0));
        assertEquals(3L, serials.count());
    }

    @Test
    void pbiPolicyParseV01() throws IOException {
        GoldenTestSupport.assertStdout("examples/pbi_policy_parse_test.bas", PbiPolicyParseTest::main);
    }

    @Test
    void pbiPolicyParseV02() {
        // examples/pbi_policy_parse_test.bas:4-11,19
        GbRecord account = PbiPolicyParseTest.account();
        assertEquals(List.of("owner", "bank", "balance", "score", "scratch", "plain"), account.keys());
        assertEquals(100L, account.get("balance"));
        assertEquals(99L, account.get("score"));
        assertEquals("temp", account.get("scratch"));
    }

    @Test
    void recordHelpersV01() throws IOException {
        GoldenTestSupport.assertStdout("examples/record_helpers_test.bas", RecordHelpersTest::main);
    }

    @Test
    void recordHelpersV02() {
        // examples/record_helpers_test.bas:5-10
        GbRecord record = GbRecord.of(new Field("x", 1L), new Field("y", 2L));
        assertFalse(record.has("X"));
        assertEquals("{\"y\":2}", GbPrint.format(record.removeKey("x")));
        assertEquals("{\"x\":1,\"y\":2}", GbPrint.format(record));
    }

    @Test
    void recordKeywordKeysV01() throws IOException {
        GoldenTestSupport.assertStdout("examples/record_keyword_keys_test.bas", RecordKeywordKeysTest::main,
                "unused");
    }

    @Test
    void recordKeywordKeysV02() {
        // examples/record_keyword_keys_test.bas:20-22,46-50
        GbRecord reserved = RecordKeywordKeysTest.reservedKeys();
        assertEquals(5L, reserved.get("in"));
        assertEquals(8L, reserved.get("while"));
        assertEquals(9L, reserved.get("function"));
        GbRecord q = RecordKeywordKeysTest.nonIdentifierKey();
        assertEquals(5L, q.get("Rate (%)"));
        assertFalse(q.has("rate (%)"));
    }

    @Test
    void recordMethodDispatchV01() throws IOException {
        GoldenTestSupport.assertStdout("examples/record_method_dispatch_test.bas", RecordMethodDispatchTest::main);
    }

    @Test
    void recordMethodDispatchV02() {
        // examples/record_method_dispatch_test.bas:4-18
        GbRecord person = RecordMethodDispatchTest.person();
        GbRecord moved = RecordMethodDispatchTest.attachGreeting(RecordMethodDispatchTest.renameAndMove(person));
        assertEquals("ada", person.get("name"));
        assertEquals("london", RecordMethodDispatchTest.city(person));
        assertEquals("baltimore", RecordMethodDispatchTest.city(moved));
        assertEquals("hi grace", moved.call("hello"));
        assertEquals("hi ada", moved.with("name", "ada").call("hello"));
    }

    @Test
    void recordStringKeysV01() throws IOException {
        GoldenTestSupport.assertStdout("examples/record_string_keys_test.bas", RecordStringKeysTest::main);
    }

    @Test
    void recordStringKeysV02() {
        // examples/record_string_keys_test.bas:17-18,38-42
        GbRecord record = RecordStringKeysTest.duplicatePlain();
        assertEquals(1L, record.get("plain"));
        assertEquals(List.of("plain", "plain"), record.keys());
        assertEquals(List.of(1L, 2L), record.values());
        assertEquals(List.of(), record.removeKey("plain").keys());
        assertEquals(List.of("plain", "plain"), record.keys());
    }

    @Test
    void recordStringKeysV03() {
        // examples/record_string_keys_test.bas:24-36
        GbRecord record = GbRecord.of(new Field("say \"hi\"", "hello"), new Field("prix en €", 9L));
        String expected = "{\"say \\\"hi\\\"\":\"hello\",\"prix en €\":9}";
        assertEquals(expected, RecordStringKeysTest.encodeFlat(record));
        GbRecord decoded = RecordStringKeysTest.decodeFlat(expected);
        assertEquals(List.of("say \"hi\"", "prix en €"), decoded.keys());
        assertEquals("hello", decoded.get("say \"hi\""));
        GbNumber price = (GbNumber) decoded.get("prix en €");
        assertEquals(GbNumber.Kind.INTEGER, price.kind());
        assertEquals(BigDecimal.valueOf(9), price.exactValue());
    }

    @Test
    void recordV01() throws IOException {
        GoldenTestSupport.assertStdout("examples/record_test.gb", RecordTest::main);
    }

    @Test
    void recordV02() {
        // examples/record_test.gb:1-12
        GbRecord original = RecordTest.customer();
        GbRecord renamed = original.with("name", "Grace");
        for (GbRecord customer : List.of(original, renamed)) {
            assertEquals(37L, customer.get("age"));
            GbNumber balance = (GbNumber) customer.get("balance");
            assertEquals(GbNumber.Kind.DECIMAL, balance.kind());
            assertEquals(0, new BigDecimal("120.00").compareTo(balance.exactValue()));
        }
    }

    @Test
    void thisMethodV01() throws IOException {
        GoldenTestSupport.assertStdout("examples/this_method_test.bas", ThisMethodTest::main);
    }

    @Test
    void thisMethodV02() {
        // examples/this_method_test.bas:11-19,26-29
        GbRecord tile = ThisMethodTest.addScaled(ThisMethodTest.rectangle("tile", 2, 5)
                .with("area", (Method) (receiver, args) -> GbNumber.integer(6)));
        assertEquals("tile area=6", tile.call("describe"));
        assertEquals("0", GbPrint.format(tile.call("scaled", GbNumber.integer(0))));
        assertEquals("-18", GbPrint.format(tile.call("scaled", GbNumber.integer(-3))));
    }
}
