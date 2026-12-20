package org.gbasic.migration.stdlib;

import org.gbasic.migration.runtime.GbNumber;
import org.gbasic.migration.runtime.GbPrint;
import org.gbasic.migration.runtime.GoldenTestSupport;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class OwnershipTest {
    @Test
    void missingStakeFieldsRemainUnknownInTheFrame() {
        var frame = Ownership.stakes(List.of(Map.of("filer", "Example")));
        assertEquals(List.of("Example"), frame.get("filer"));
        assertEquals(List.of(org.gbasic.migration.runtime.GbPrint.Missing.UNKNOWN), frame.get("cusip"));
    }

    @Test
    void v01_trackedStakesGolden() throws IOException {
        GoldenTestSupport.assertStdout("examples/ownership_stakes_test.bas", args -> {
            Path fixtures = Path.of(System.getProperty("gbasic.repo.root"), "examples/fixtures/edgar");
            try {
                var g = Ownership.stake(fixtures.resolve("sc13g_trinity_novus_sample.xml"), "2026-03-06");
                var d = Ownership.stake(fixtures.resolve("sc13d_trinity_perceptive_sample.xml"), "2026-05-04");
                GbPrint.print("== real 13G field-check (Novus / Trinity Biotech) ==");
                printEvent(g);
                GbPrint.print("== real 13D field-check (Perceptive / Trinity Biotech) ==");
                printEvent(d);
                var events = Ownership.stakes(List.of(g, d));
                GbPrint.print("== events frame (same subject, two holders) ==");
                GbPrint.print("rows=" + events.get("form").size() + " forms="
                        + events.get("form").get(0) + "," + events.get("form").get(1));
                GbPrint.print("filers=" + events.get("filer").get(0) + " | " + events.get("filer").get(1));
                GbPrint.print("percents=" + events.get("percent").get(0) + " | " + events.get("percent").get(1));
                var flip = Ownership.stakes(List.of(
                        Map.of("form", "13G", "filer", "Rivendell Capital LP", "percent", GbNumber.parse("6.5"),
                                "filed", "2026-01-15"),
                        Map.of("form", "13D", "filer", "Rivendell Capital LP", "percent", GbNumber.parse("8.2"),
                                "filed", "2026-04-02")));
                GbPrint.print("== synthetic flip (same filer) ==");
                for (int i = 0; i < flip.get("form").size(); i++) {
                    GbPrint.print(flip.get("filed").get(i) + " " + flip.get("form").get(i)
                            + " " + flip.get("percent").get(i) + "% " + flip.get("filer").get(i));
                }
                GbPrint.print("flip visible: 13G->13D ? "
                        + flip.get("form").equals(List.of("13G", "13D")));
            } catch (IOException e) {
                throw new UncheckedIOException(e);
            }
        });
    }

    @Test
    void v02_cutoffAndCurrentFirstDelta() throws IOException {
        // stdlib/ownership.bas:34–164
        String records = "<table xmlns='urn:test'>" + holding("01", "2", "20")
                + holding("02", "3", "30") + holding("03", "4", "40") + "</table>";
        var prior = report(records, "2023-01-03");
        assertEquals(List.of("01", "02", "03"), prior.get("cusip"));
        assertEquals(List.of("2", "3", "4"), text(prior.get("value")));
        assertEquals(List.of("2000", "3000", "4000"), text(report(records, "2023-01-02").get("value")));
        var current = report("<table>" + holding("04", "5", "50") + holding("01", "3", "25")
                + holding("03", "8", "40") + "</table>", "2023-01-04");
        var delta = Ownership.delta(prior, current);
        assertEquals(List.of("04", "01", "03", "02"), delta.get("cusip"));
        assertEquals(List.of("new", "changed", "unchanged", "exited"), delta.get("status"));
        assertEquals(List.of("0", "20", "40", "30"), text(delta.get("prior_shares")));
        assertEquals(List.of("50", "25", "40", "0"), text(delta.get("shares")));
        assertEquals(List.of("50", "5", "0", "-30"), text(delta.get("delta_shares")));
        assertEquals(List.of("0", "2", "4", "3"), text(delta.get("prior_value")));
        assertEquals(List.of("5", "3", "8", "0"), text(delta.get("value")));
        assertEquals(List.of("5", "1", "4", "-3"), text(delta.get("delta_value")));

        var duplicate = report("<table>" + holding("01", "2", "20") + holding("01", "3", "100") + "</table>",
                "2023-01-04");
        assertEquals(List.of("0", "30", "40"), text(Ownership.delta(duplicate, prior).get("delta_shares")));
    }

    @Test
    void v03_missingFieldsFirstMatchAndRejectedDocuments() throws IOException {
        // stdlib/ownership.bas:58–78,203–299
        assertEquals(List.of(), report("<table/>", "2023-01-03").get("cusip"));
        var noIssuer = assertThrows(IllegalArgumentException.class,
                () -> report("<table><infoTable/></table>", "2023-01-03"));
        assertTrue(noIssuer.getMessage().startsWith("xml.text was given unknown"));
        var invalidNumber = assertThrows(NumberFormatException.class,
                () -> report("<table>" + holding("01", "a", "3") + "</table>", "2023-01-03"));
        assertEquals("number conversion failed: invalid numeric string", invalidNumber.getMessage());
        assertThrows(IOException.class, () -> report("<table>", "2023-01-03"));
        assertThrows(IOException.class, () -> stake("<!DOCTYPE x><x/>"));
        var missing = assertThrows(IllegalArgumentException.class, () -> stake("<filing/>"));
        assertTrue(missing.getMessage().contains("pre-2025 text filings are out of scope"));
        var other = assertThrows(IllegalArgumentException.class, () -> stake(document("13F", "")));
        assertEquals("ownership.stake: submissionType '13F' is not a Schedule 13D or 13G", other.getMessage());
        var row = stake(document("13D/13G/A", """
                <coverPageHeaderReportingPersonDetails><reportingPersonName> First </reportingPersonName></coverPageHeaderReportingPersonDetails>
                <coverPageHeaderReportingPersonDetails><reportingPersonName>Second</reportingPersonName></coverPageHeaderReportingPersonDetails>
                """));
        assertEquals("13D", row.get("form"));
        assertEquals(true, row.get("amended"));
        assertEquals("First", row.get("filer"));
        assertEquals("unknown", row.get("percent"));
        assertEquals("", row.get("issuer_cik"));
        assertEquals(List.of(), Ownership.stakes(List.of()).get("form"));
        assertEquals(List.of(GbPrint.Missing.UNKNOWN), Ownership.stakes(List.of(Map.of())).get("percent"));
    }

    private static List<String> text(List<?> values) {
        return values.stream().map(GbPrint::format).toList();
    }

    private static void printEvent(Map<String, Object> row) {
        GbPrint.print("form=" + row.get("form") + " filer=" + row.get("filer")
                + " percent=" + row.get("percent") + " amended=" + row.get("amended"));
        GbPrint.print("issuer_name=" + row.get("issuer_name") + " issuer_cik=" + row.get("issuer_cik")
                + " cusip=" + row.get("cusip"));
        GbPrint.print("event_date=" + row.get("event_date") + " filed=" + row.get("filed"));
    }

    private static String holding(String cusip, String value, String shares) {
        return "<infoTable><nameOfIssuer>Issuer " + cusip + "</nameOfIssuer><cusip>" + cusip
                + "</cusip><value>" + value + "</value><shrsOrPrnAmt><sshPrnamt>" + shares
                + "</sshPrnamt></shrsOrPrnAmt></infoTable>";
    }

    private static String document(String type, String formData) {
        return "<filing><headerData><submissionType>" + type + "</submissionType></headerData><formData>"
                + formData + "</formData></filing>";
    }

    private static Map<String, List<Object>> report(String xml, String filed) throws IOException {
        return Ownership.report13f(input(xml), filed, code -> fail("unexpected warning " + code));
    }

    private static Map<String, Object> stake(String xml) throws IOException {
        return Ownership.stake(input(xml), "2026-01-01");
    }

    private static ByteArrayInputStream input(String xml) {
        return new ByteArrayInputStream(xml.getBytes(StandardCharsets.UTF_8));
    }
}
