package org.gbasic.migration.examples;

import java.util.List;
import java.util.Map;
import org.gbasic.migration.runtime.GbPrint;
import org.gbasic.migration.runtime.GbXml;

/**
 * Converted from {@code examples/xml_parse_test.bas}.
 * Spec: {@code docs/specs/xml_parse_test.md}.
 */
public final class XmlParseTest {
    private XmlParseTest() {}

    @SuppressWarnings("unchecked")
    public static void main(String[] args) {
        // XMLPARSE-R02: attributes + nesting + local names + coalesced text
        Map<String, Object> doc =
                GbXml.parse("<order id='A1' qty='3'><item>Widget</item><item>Gadget</item></order>");
        Map<String, Object> docAttrs = (Map<String, Object>) doc.get("attrs");
        List<Object> docChildren = (List<Object>) doc.get("children");
        GbPrint.print("root " + doc.get("name") + " id=" + docAttrs.get("id") + " qty=" + docAttrs.get("qty"));
        GbPrint.print("items " + docChildren.size());
        Map<String, Object> item0 = (Map<String, Object>) docChildren.get(0);
        Map<String, Object> item1 = (Map<String, Object>) docChildren.get(1);
        GbPrint.print("item0 " + ((List<Object>) item0.get("children")).get(0));
        GbPrint.print("item1 " + ((List<Object>) item1.get("children")).get(0));

        // XMLPARSE-R03: namespaces: local name (prefix stripped), qname (as written), ns URI
        Map<String, Object> ns =
                GbXml.parse("<a:root xmlns:a='urn:example:x'><a:leaf>v</a:leaf></a:root>");
        GbPrint.print("ns local=" + ns.get("name") + " qname=" + ns.get("qname") + " uri=" + ns.get("ns"));
        Map<String, Object> leaf = (Map<String, Object>) ((List<Object>) ns.get("children")).get(0);
        GbPrint.print("leaf local=" + leaf.get("name") + " qname=" + leaf.get("qname"));

        // XMLPARSE-R04: predefined entities decoded, CDATA preserved, adjacent runs coalesced
        Map<String, Object> ent =
                GbXml.parse("<t>5 &lt; 10 &amp; 3 &gt; 1 <![CDATA[ raw <b> ]]></t>");
        GbPrint.print("entity [" + ((List<Object>) ent.get("children")).get(0) + "]");

        // XMLPARSE-R05: whitespace-only text dropped by default; retained with keep_space=true
        GbPrint.print("ws_default " + ((List<Object>) GbXml.parse("<p> <x/> <y/> </p>").get("children")).size());
        GbPrint.print("ws_keep " + ((List<Object>) GbXml.parse("<p> <x/> <y/> </p>", true).get("children")).size());

        // XMLPARSE-R06: mixed content keeps inter-element separating whitespace
        Map<String, Object> mixed = GbXml.parse("<p>a <b>b</b> <i>c</i> d</p>");
        GbPrint.print("ws_mixed " + ((List<Object>) mixed.get("children")).size() + " " + GbXml.encode(mixed));

        // XMLPARSE-R07: indented element nested inside mixed content still drops its indentation
        Map<String, Object> nest = GbXml.parse("<p>a <q>  <x/>  </q> b</p>");
        GbPrint.print("ws_nested " + GbXml.encode(nest));

        // XMLPARSE-R08: no namespace -> ns is nothing; empty element -> no children
        Map<String, Object> plain = GbXml.parse("<plain/>");
        GbPrint.print("plain_ns_nothing " + GbXml.isNothing(plain.get("ns")));
        GbPrint.print("plain_children " + ((List<Object>) plain.get("children")).size());
    }
}
