package org.gbasic.migration.examples;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.gbasic.migration.runtime.GbNumber;
import org.gbasic.migration.runtime.GbPrint;
import org.gbasic.migration.runtime.GbXml;
import org.gbasic.migration.runtime.GbXmlReader;

/**
 * Converted from {@code examples/xml_window_13f_test.bas}.
 * Spec: {@code docs/specs/xml_window_13f_test.md}.
 */
public final class XmlWindow13FTest {
    private static final String FIXTURE_PATH = "examples/fixtures/edgar/f13_infotable_sample.xml";

    private XmlWindow13FTest() {}

    public static void main(String[] args) {
        // XML13F-R01: open streaming reader on 13F fixture
        Path fixture = GbXml.resolvePath(FIXTURE_PATH);
        GbXmlReader r = GbXml.reader(fixture);
        List<Map<String, Object>> rows = new ArrayList<>();
        GbNumber total = GbNumber.integer(0);

        // XML13F-R02: stream one <infoTable> subtree at a time (default-namespaced local-name match)
        while (GbXml.skipTo(r, "infoTable")) {
            Map<String, Object> t = GbXml.subtree(r);
            String issuer = GbXml.text(GbXml.find(t, "nameOfIssuer"));
            String cusip = GbXml.text(GbXml.find(t, "cusip"));
            GbNumber value = GbNumber.parse(GbXml.text(GbXml.find(t, "value")));
            GbNumber shares = GbNumber.parse(GbXml.text(GbXml.find(t, "shrsOrPrnAmt/sshPrnamt")));
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("issuer", issuer);
            row.put("cusip", cusip);
            row.put("value", value);
            row.put("shares", shares);
            rows.add(row);
            total = total.calculate(GbNumber.Operator.ADD, value, code -> {});
        }
        // XML13F-R03: close reader
        GbXml.close(r);

        // XML13F-R04..R05: summary and spot-check rows (indices 0, 4, 16)
        GbPrint.print("count=" + rows.size());
        GbPrint.print("total_value=" + GbPrint.format(total));
        printRow(1, rows.get(0));
        printRow(5, rows.get(4));
        printRow(17, rows.get(16));
    }

    private static void printRow(int oneBased, Map<String, Object> row) {
        GbPrint.print("row" + oneBased + ": " + row.get("issuer") + " | " + row.get("cusip")
                + " | " + GbPrint.format(row.get("value")) + " | " + GbPrint.format(row.get("shares")));
    }
}
