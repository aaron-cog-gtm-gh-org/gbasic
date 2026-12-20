package org.gbasic.migration.examples;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.gbasic.migration.runtime.GbNumber;
import org.gbasic.migration.runtime.GbPrint;
import org.gbasic.migration.runtime.GbStrings;
import org.gbasic.migration.runtime.GbXml;
import org.gbasic.migration.runtime.GbXmlException;
import org.gbasic.migration.runtime.GbXmlReader;

/**
 * Converted from {@code examples/xml_positions_test.bas}.
 * Spec: {@code docs/specs/xml_positions_test.md}.
 */
public final class XmlPositionsTest {
    private static final String FIXTURE_PATH = "examples/fixtures/xml/hard_cases.xml";

    private XmlPositionsTest() {}

    @SuppressWarnings("unchecked")
    public static void main(String[] args) {
        Path src = GbXml.resolvePath(FIXTURE_PATH);
        String text;
        try {
            text = Files.readString(src, StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }

        // XMLPOS-R01: default keys vs opt-in positions keys
        GbPrint.print("default keys:   " + GbPrint.format(new ArrayList<>(GbXml.parse(text).keySet())));
        Map<String, Object> posOpts = Map.of("positions", Boolean.TRUE);
        Map<String, Object> p = GbXml.parse(text, posOpts);
        GbPrint.print("with positions: " + GbPrint.format(new ArrayList<>(p.keySet())));

        // XMLPOS-R02: per-element lines (comment on line 7, two elements on line 13)
        GbPrint.print("root line " + GbPrint.format(p.get("line")));
        Map<String, Object> emptyEl = (Map<String, Object>) GbXml.find(p, "empty");
        GbPrint.print("empty line " + GbPrint.format(emptyEl.get("line")));
        List<Map<String, Object>> dups = GbXml.findAll(p, "dup");
        GbPrint.print("dup lines " + GbPrint.format(dups.get(0).get("line")) + " "
                + GbPrint.format(dups.get(1).get("line")));

        // XMLPOS-R03: keep_space, both spellings
        GbPrint.print("--- keep_space, both spellings ---");
        GbPrint.print("boolean " + ((List<Object>) GbXml.parse("<p> <x/> </p>", true).get("children")).size());
        GbPrint.print("record  "
                + ((List<Object>) GbXml.parse("<p> <x/> </p>", Map.of("keep_space", Boolean.TRUE)).get("children"))
                        .size());
        GbPrint.print("default " + ((List<Object>) GbXml.parse("<p> <x/> </p>").get("children")).size());

        // XMLPOS-R04: past the 16-bit clamp (70,000 elements -> line 70003)
        GbPrint.print("--- past the 16-bit clamp ---");
        StringBuilder big = new StringBuilder(70000 * 7 + 64);
        big.append("<?xml version=\"1.0\"?>\n<root>\n");
        for (int i = 0; i < 70000; i++) {
            big.append("  <r/>\n");
        }
        big.append("</root>\n");
        Map<String, Object> b = GbXml.parse(big.toString(), posOpts);
        List<Object> bChildren = (List<Object>) b.get("children");
        Map<String, Object> last = (Map<String, Object>) bChildren.get(bChildren.size() - 1);
        GbPrint.print("elements " + bChildren.size());
        GbPrint.print("last line " + GbPrint.format(last.get("line")) + " (clamped would be 65535)");

        // XMLPOS-R05: unknown option refused by name
        GbPrint.print("--- an unknown option is refused by name ---");
        Map<String, Object> badOpts = new LinkedHashMap<>();
        badOpts.put("positionz", Boolean.TRUE);
        try {
            GbXml.parse(text, badOpts);
        } catch (GbXmlException err) {
            GbPrint.print("refused: " + err.getMessage());
        }

        // XMLPOS-R06: streaming reader reports the NODE's line, not the buffer's
        GbPrint.print("--- the streaming reader reports the NODE's line, not the buffer's ---");
        GbXmlReader rd = GbXml.reader(src);
        StringBuilder names = new StringBuilder();
        StringBuilder lines = new StringBuilder();
        List<Long> distinct = new ArrayList<>();
        while (true) {
            Map<String, Object> ev = GbXml.read(rd);
            if (GbXml.isNothing(ev)) {
                break;
            }
            if ("element".equals(ev.get("kind"))) {
                names.append(' ').append(ev.get("name"));
                long line = exactLong(ev.get("line"));
                lines.append(' ').append(line);
                if (!distinct.contains(line)) {
                    distinct.add(line);
                }
            }
        }
        GbXml.close(rd);
        GbPrint.print("elements" + names);
        GbPrint.print("lines   " + lines);
        GbPrint.print("distinct lines " + distinct.size());

        // XMLPOS-R07: byte ranges extract the element's own source
        GbPrint.print("--- byte ranges extract the element's own source ---");
        Map<String, Object> rr = GbXml.parse(text, posOpts);
        for (Object c : (List<Object>) rr.get("children")) {
            if (c instanceof Map<?, ?> rec) {
                long bs = exactLong(rec.get("byte_start"));
                long be = exactLong(rec.get("byte_end"));
                GbPrint.print("  " + rec.get("name") + " [" + GbStrings.byteSlice(text, bs, be - bs) + "]");
            }
        }

        // XMLPOS-R08: byte_slice (UTF-8 bytes) vs mid (Unicode codepoints)
        GbPrint.print("--- the range is BYTES, and `mid` is codepoints ---");
        Map<String, Object> u = (Map<String, Object>) GbXml.find(rr, "utf8");
        long uStart = exactLong(u.get("byte_start"));
        long uEnd = exactLong(u.get("byte_end"));
        GbPrint.print("  codepoints " + GbStrings.codepointLength(text) + " bytes " + GbStrings.byteCount(text));
        GbPrint.print("  byte_slice [" + GbStrings.byteSlice(text, uStart, uEnd - uStart) + "]");
        GbPrint.print("  mid        [" + GbStrings.mid(text, uStart, uEnd - uStart) + "]");

        // XMLPOS-R09: ranges are absent unless asked for
        GbPrint.print("--- ranges are absent unless asked for ---");
        Map<String, Object> plain = GbXml.parse(text);
        GbPrint.print("  has byte_start: " + plain.containsKey("byte_start"));

        // XMLPOS-R10: content and attribute ranges, exact 64-bit integer positions (book gap G39)
        GbPrint.print("--- content and attribute ranges, exact (book gap G39) ---");
        String t = "<inv no=\"A>7\" cur='USD'><line qty=\"3\">Bolt &amp; nut</line><empty/></inv>";
        Map<String, Object> v = GbXml.parse(t, posOpts);
        long vCs = exactLong(v.get("content_start"));
        long vCe = exactLong(v.get("content_end"));
        Map<String, Object> vAttrBytes = (Map<String, Object>) v.get("attribute_bytes");
        Map<String, Object> noRange = (Map<String, Object>) vAttrBytes.get("no");
        Map<String, Object> curRange = (Map<String, Object>) vAttrBytes.get("cur");
        GbPrint.print("  content      [" + GbStrings.byteSlice(t, vCs, vCe - vCs) + "]");
        GbPrint.print("  no           [" + sliceRange(t, noRange) + "]");
        GbPrint.print("  cur          [" + sliceRange(t, curRange) + "]");

        List<Object> vChildren = (List<Object>) v.get("children");
        Map<String, Object> ln = (Map<String, Object>) vChildren.get(0);
        long lnCs = exactLong(ln.get("content_start"));
        long lnCe = exactLong(ln.get("content_end"));
        Map<String, Object> lnAttrBytes = (Map<String, Object>) ln.get("attribute_bytes");
        Map<String, Object> qtyRange = (Map<String, Object>) lnAttrBytes.get("qty");
        GbPrint.print("  line content [" + GbStrings.byteSlice(t, lnCs, lnCe - lnCs) + "]");
        GbPrint.print("  line qty     [" + sliceRange(t, qtyRange) + "]");

        Map<String, Object> em = (Map<String, Object>) vChildren.get(1);
        long emEnd = exactLong(em.get("byte_end"));
        boolean selfClosingEmptyAtEnd = exactLong(em.get("content_start")) == emEnd
                && exactLong(em.get("content_end")) == emEnd;
        GbPrint.print("  self-closing content is empty at its end: " + selfClosingEmptyAtEnd);

        GbNumber vLineSum = ((GbNumber) v.get("line"))
                .calculate(GbNumber.Operator.ADD, GbNumber.integer(9007199254740992L), code -> {});
        GbNumber lnStartSum = ((GbNumber) ln.get("byte_start"))
                .calculate(GbNumber.Operator.ADD, GbNumber.integer(9007199254740991L), code -> {});
        GbPrint.print("  exact: " + GbPrint.format(vLineSum) + " " + GbPrint.format(lnStartSum));
    }

    private static long exactLong(Object value) {
        return ((GbNumber) value).exactValue().longValueExact();
    }

    private static String sliceRange(String source, Map<String, Object> range) {
        long start = exactLong(range.get("byte_start"));
        long end = exactLong(range.get("byte_end"));
        return GbStrings.byteSlice(source, start, end - start);
    }
}
