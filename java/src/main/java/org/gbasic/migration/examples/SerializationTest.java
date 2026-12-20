package org.gbasic.migration.examples;

import static org.gbasic.migration.runtime.GbCodec.decode;
import static org.gbasic.migration.runtime.GbCodec.encode;
import static org.gbasic.migration.runtime.GbPrint.Missing.NOTHING;
import static org.gbasic.migration.runtime.GbPrint.Missing.UNKNOWN;
import static org.gbasic.migration.runtime.GbValues.array;
import static org.gbasic.migration.runtime.GbValues.num;
import static org.gbasic.migration.runtime.GbValues.record;

import java.util.List;
import java.util.Map;

import org.gbasic.migration.runtime.GbPrint;

/** examples/serialization_test.bas: encode/decode of primitives and nested records. */
public final class SerializationTest {
    private SerializationTest() {}

    public static void main(String[] args) {
        print(encode(num(42)));
        print(encode("quote: \"yes\" \\ ok"));
        print(encode(true));
        print(encode(false));
        print(encode(NOTHING));
        print(encode(UNKNOWN));
        print(encode(""));

        List<?> primitive = (List<?>) decode("[1,\"two\",true,false,nothing,unknown]");
        for (int i = 0; i < 6; i++) {
            print(primitive.get(i));
        }

        Map<String, Object> original = record(
                "name", "Cellar",
                "exits", record("north", num(2), "south", num(0)),
                "items", array("lamp", "note"),
                "description", "Line one.\nLine two with \"quote\" and \\slash.");
        Map<?, ?> copy = (Map<?, ?>) decode(encode(original));
        print(copy.get("name"));
        print(((Map<?, ?>) copy.get("exits")).get("north"));
        print(((Map<?, ?>) copy.get("exits")).get("south"));
        print(((List<?>) copy.get("items")).get(0));
        print(((List<?>) copy.get("items")).get(1));
        print(copy.get("description"));

        Map<String, Object> project = record(
                "title", "The Lantern Room",
                "areas", array(record("name", "Hall", "north", num(2))),
                "items", array(record("name", "lamp", "location", "cellar")),
                "triggers", array());
        Map<?, ?> loaded = (Map<?, ?>) decode(encode(project));
        print(loaded.get("title"));
        Map<?, ?> area = (Map<?, ?>) ((List<?>) loaded.get("areas")).get(0);
        print(area.get("name"));
        print(area.get("north"));
        print(((Map<?, ?>) ((List<?>) loaded.get("items")).get(0)).get("location"));
        print(num(((List<?>) loaded.get("triggers")).size()));
    }

    private static void print(Object value) {
        GbPrint.print(value);
    }
}
