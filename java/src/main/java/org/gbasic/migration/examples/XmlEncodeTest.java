package org.gbasic.migration.examples;

import java.io.PrintStream;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.IntStream;

import org.gbasic.migration.runtime.GbNumber;
import org.gbasic.migration.runtime.GbPrint;
import org.gbasic.migration.runtime.GbXml;

public final class XmlEncodeTest {
    static final String ORDER = "<order id='A1'><item>Widget</item><item>Gadget</item></order>";
    static final String ESCAPED = "<n note='a &quot;b&quot; &amp; c'>5 &lt; 10 &amp; 3 &gt; 1</n>";

    private XmlEncodeTest() {}

    public static void main(String[] args) {
        run(System.out);
    }

    static void run(PrintStream out) {
        var doc = GbXml.parse(ORDER);
        GbPrint.print(out, "encode " + GbXml.encode(doc));
        GbPrint.print(out, "escaped " + GbXml.encode(GbXml.parse(ESCAPED)));
        GbPrint.print(out, "handbuilt " + GbXml.encode(handbuiltNode()));

        GbPrint.print(out, "rt_attrs_nested " + roundtrips("<a x='1'><b>hi</b><c/></a>"));
        GbPrint.print(out, "rt_prefix_ns " + roundtrips("<p:root xmlns:p='urn:x'><p:v>1</p:v></p:root>"));
        GbPrint.print(out, "rt_default_ns " + roundtrips("<root xmlns='urn:d'><v>1</v></root>"));
        GbPrint.print(out, "rt_empty " + roundtrips("<e/>"));
        GbPrint.print(out, "rt_entities " + roundtrips("<t>a &amp; b &lt; c</t>"));

        GbPrint.print(out, "--- pretty ---");
        GbPrint.print(out, GbXml.encode(doc, true));
    }

    static Map<String, Object> handbuiltNode() {
        var attrs = new LinkedHashMap<String, Object>();
        attrs.put("n", GbNumber.integer(5));
        attrs.put("s", "a<b&c");
        var node = new LinkedHashMap<String, Object>();
        node.put("name", "x");
        node.put("attrs", attrs);
        node.put("children", List.of("hello & <world>"));
        return node;
    }

    static boolean roundtrips(String source) {
        var once = GbXml.parse(source);
        return sameTree(once, GbXml.parse(GbXml.encode(once)));
    }

    // xml_encode_test.bas:4-7 compares serializations, including record field order.
    private static boolean sameTree(Object left, Object right) {
        if (left instanceof Map<?, ?> a && right instanceof Map<?, ?> b) {
            return new ArrayList<>(a.keySet()).equals(new ArrayList<>(b.keySet()))
                    && a.entrySet().stream().allMatch(entry -> sameTree(entry.getValue(), b.get(entry.getKey())));
        }
        if (left instanceof List<?> a && right instanceof List<?> b) {
            return a.size() == b.size()
                    && IntStream.range(0, a.size()).allMatch(i -> sameTree(a.get(i), b.get(i)));
        }
        return Objects.equals(left, right);
    }
}
