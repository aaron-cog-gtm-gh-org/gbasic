package org.gbasic.migration.examples;

import static org.gbasic.migration.runtime.GbCodec.decode;
import static org.gbasic.migration.runtime.GbCodec.encode;
import static org.gbasic.migration.runtime.GbCodec.jsonEncodable;
import static org.gbasic.migration.runtime.GbCodec.jsonEncode;
import static org.gbasic.migration.runtime.GbPrint.Missing.NOTHING;
import static org.gbasic.migration.runtime.GbPrint.Missing.UNKNOWN;
import static org.gbasic.migration.runtime.GbPrint.format;
import static org.gbasic.migration.runtime.GbValues.array;
import static org.gbasic.migration.runtime.GbValues.num;
import static org.gbasic.migration.runtime.GbValues.number;
import static org.gbasic.migration.runtime.GbValues.record;

import java.time.Clock;
import java.util.List;
import java.util.Map;
import java.util.function.UnaryOperator;

import org.gbasic.migration.runtime.GbDateTime;
import org.gbasic.migration.runtime.GbNumber;
import org.gbasic.migration.runtime.GbPrint;

/** examples/json_strict_test.bas: json_encode (RFC 8259) beside the encode dialect. */
public final class JsonStrictTest {
    private JsonStrictTest() {}

    public static void main(String[] args) {
        run(Clock.systemUTC());
    }

    static void run(Clock clock) {
        // ---- scalars (json_strict_test.bas:15-23)
        print(jsonEncode(NOTHING));
        print(jsonEncode(true));
        print(jsonEncode(false));
        print(jsonEncode(num(0)));
        print(jsonEncode(num(42)));
        print(jsonEncode(num(-17)));
        print(jsonEncode(GbNumber.parse("1.5")));
        print(jsonEncode(""));
        print(jsonEncode("plain"));

        // ---- escaping (:26-29)
        print(jsonEncode("quote \" backslash \\ slash /"));
        print(jsonEncode("tab\there\nnewline"));
        print(jsonEncode("ctrl:" + (char) 1 + (char) 31));
        print(jsonEncode("unicode: caf\u00e9 " + new String(Character.toChars(0x1F600))));

        // ---- containers (:32-36)
        print(jsonEncode(array()));
        print(jsonEncode(record()));
        print(jsonEncode(array(num(1), num(2), num(3))));
        print(jsonEncode(array("a", true, NOTHING)));
        print(jsonEncode(record("a", num(1), "b", "two", "c", false)));

        // ---- nothing in every position (:39-42)
        print(jsonEncode(NOTHING));
        print(jsonEncode(array(NOTHING)));
        print(jsonEncode(record("v", NOTHING)));
        print(jsonEncode(record("a", array(record("b", NOTHING)))));

        // ---- a representative HTTP API body (:45-51)
        Map<String, Object> payload = record(
                "name", "test",
                "optional", NOTHING,
                "items", array(num(1), num(2), num(3)),
                "nested", record("enabled", true, "note", "caf\u00e9"));
        print(jsonEncode(payload));

        // ---- json_encodable preflight (:58-67)
        UnaryOperator<Object> helper = JsonStrictTest::helper;
        print("encodable {a:1}      : " + format(jsonEncodable(record("a", num(1)))));
        print("encodable nested ok  : " + format(jsonEncodable(record("a", array(num(1), record("b", NOTHING))))));
        print("encodable unknown    : " + format(jsonEncodable(UNKNOWN)));
        print("encodable {a:unknown}: " + format(jsonEncodable(record("a", UNKNOWN))));
        print("encodable [unknown]  : " + format(jsonEncodable(array(UNKNOWN))));
        print("encodable nan        : " + format(jsonEncodable(number("nan"))));
        print("encodable inf        : " + format(jsonEncodable(number("inf"))));
        print("encodable date       : " + format(jsonEncodable(GbDateTime.utc(clock.instant()))));
        print("encodable function   : " + format(jsonEncodable(helper)));
        print("encodable nothing    : " + format(jsonEncodable(NOTHING)));

        // ---- the native dialect is UNCHANGED (:70-74)
        print("encode nothing : " + encode(NOTHING));
        print("encode unknown : " + encode(UNKNOWN));
        print("encode record  : " + encode(record("a", NOTHING, "b", UNKNOWN)));
        print("decode dialect : " + format(((List<?>) decode("[nothing,unknown]")).get(0)));
        print("string array   : " + format(array(num(1), UNKNOWN, NOTHING)));
    }

    static Object helper(Object a) {
        return a;
    }

    private static void print(Object value) {
        GbPrint.print(value);
    }
}
