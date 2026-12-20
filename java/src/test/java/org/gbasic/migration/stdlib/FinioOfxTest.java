package org.gbasic.migration.stdlib;

import org.gbasic.migration.runtime.GbPrint;
import org.gbasic.migration.runtime.GbRuntimeException;
import org.gbasic.migration.runtime.GoldenTestSupport;
import org.gbasic.migration.runtime.Money;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.gbasic.migration.runtime.GbPrint.Missing.UNKNOWN;
import static org.gbasic.migration.runtime.GbValues.record;
import static org.gbasic.migration.stdlib.Finio.Raw;
import static org.junit.jupiter.api.Assertions.*;

class FinioOfxTest {
    private static final Path ROOT = Path.of(System.getProperty("gbasic.repo.root"));
    private static final Finio.Registry REG = Finio.registry(List.of(FinioOfx.adapter()));

    @Test
    void o01ToO05NativeGolden() throws IOException {
        var fixtures = ROOT.resolve("tests/finio/ofx");
        var inputs = List.of("statement_v1.ofx", "statement_v2.ofx", "duplicate_fitid.ofx");
        var sources = new ArrayList<Raw>();
        for (String input : inputs) sources.add(new Raw(Files.readAllBytes(fixtures.resolve(input))));
        GoldenTestSupport.assertStdoutAgainst(ROOT.resolve("java/src/test/resources/finio-ofx.stdout"), args -> {
            for (var raw : sources) {
                var doc = Finio.readText(REG, raw, Map.of());
                GbPrint.print(FinioOfx.recognise(raw));
                GbPrint.print(doc.entities());
                GbPrint.print(Finio.validate(REG, doc));
                GbPrint.print(raw.equals(Finio.writeText(REG, doc).text()));
            }
            GbPrint.print(printable(FinioOfx.scan(new Raw("<OFX><X>é</X><X></X><Y> \n</OFX><"))));
            GbPrint.print(FinioOfx.registryEntry());
            var issues = read("""
                    <OFX>
                    <SONRS><STATUS><CODE>00</CODE><MESSAGE></MESSAGE></STATUS></SONRS>
                    <INVSTMTRS><STMTTRN><TRNAMT>1</TRNAMT></STMTTRN></INVSTMTRS>
                    <CCSTMTRS><STATUS><SEVERITY>WARN</SEVERITY></STATUS><CURDEF>USD</CURDEF>
                    <CCACCTFROM><ACCTID>A</ACCTID></CCACCTFROM><CCACCTFROM><ACCTID>B</ACCTID></CCACCTFROM>
                    <BANKTRANLIST><DTSTART>20260101</DTSTART><DTEND>20260131</DTEND>
                    <STMTTRN><FITID></FITID><TRNAMT></TRNAMT><DTPOSTED>20251231150000[-8:PST]</DTPOSTED></STMTTRN>
                    <STMTTRN><FITID></FITID><TRNAMT> 1e0 </TRNAMT><DTPOSTED>20260101</DTPOSTED></STMTTRN>
                    <STMTTRN><TRNTYPE>DEBIT</TRNTYPE><DTPOSTED>1</DTPOSTED></STMTTRN>
                    <STMTTRN><FITID>D</FITID><TRNAMT>+.125</TRNAMT><DTPOSTED>20260131</DTPOSTED></STMTTRN>
                    </BANKTRANLIST><AVAILBAL><BALAMT>0</BALAMT></AVAILBAL></CCSTMTRS>
                    </OFX>
                    """);
            GbPrint.print(issues.entities());
            GbPrint.print(Finio.validate(REG, issues));
        });
    }

    @Test
    void o01RecognitionPrecedenceMissingValuesAndRefusal() {
        assertEquals(List.of("sgml", "xml"), FinioOfx.dialects());
        assertEquals(List.of("102", "200", "203", "211"), FinioOfx.revisions());
        assertEquals(record("classification", "unknown", "reasons", List.of("the source is empty")), recognise(""));
        assertEquals(record("classification", "unknown", "reasons",
                List.of("no <?OFX?> processing instruction and no OFXHEADER: line")), recognise("a,b"));
        assertEquals(record("classification", "possible", "dialect", "xml", "reasons",
                List.of("an <?OFX?> processing instruction declares version 200", "but there is no <OFX> element")),
                recognise("OFXHEADER:100\n<?OFX VERSION=200?>"));
        assertEquals(record("classification", "possible", "dialect", "sgml", "reasons",
                List.of("an OFXHEADER: block declares version  and data ", "but there is no <OFX> element")),
                recognise("OFXHEADER:100"));
        assertEquals(record("classification", "strong", "revision", "102", "dialect", "sgml",
                "reasons", List.of("an OFXHEADER: block declares version 102 and data OTHER",
                        "and DATA is not OFXSGML, which 1.x declares")),
                recognise("\n\rOFXHEADER:100\rDATA: OTHER \r\nVERSION: 102\t\r<OFX></OFX>"));
        assertEquals("203", recognise("<?OFX?> <?OTHER VERSION=203?><OFX>").get("revision"));
        assertEquals("", recognise("<?OFX?><OFX>").get("revision"));
        var refusal = assertThrows(GbRuntimeException.class, () -> Finio.readText(REG,
                new Raw("OFXHEADER:100\nDATA:OFXSGML\nVERSION:999\n<OFX></OFX>"), Map.of()));
        assertEquals("finio.read_text: adapter 'ofx' does not implement revision '999' -- it has 102, 200, 203, 211",
                refusal.getMessage());
        assertEquals(2000, refusal.code());
        assertEquals("stdlib/finio.bas", refusal.source());
        assertEquals(859, refusal.line());
        assertEquals(9, refusal.column());
        assertEquals(0, refusal.getStackTrace().length);
    }

    @Test
    void o02PermissiveScannerAndMissingCloses() {
        assertEquals(List.of(), FinioOfx.scan(new Raw("text<!--! --><?OFX?> a<")));
        var events = FinioOfx.scan(new Raw("<OFX> <SECLIST><K>A &amp;</K></SECLIST><MEMO> </NO> <B/>z</OFX>"));
        assertEquals(List.of("open", "open", "leaf", "close", "leaf", "leaf", "close"),
                events.stream().map(e -> e.get("kind")).toList());
        assertEquals("A &amp;", events.get(2).get("value"));
        assertEquals("OFX/SECLIST", events.get(3).get("path"));
        assertEquals(new Raw(" "), events.get(4).get("raw"));
        assertEquals("B/", events.get(5).get("name"));
        assertEquals(List.of(), read("<STMTRS><CURDEF>USD</CURDEF>").records());
        assertEquals(List.of(), read("<OFX></OFX>").records());
        assertEquals(List.of(), Finio.validate(REG, read("")));
    }

    @Test
    void o03MoneyPrecisionCurrencyRebindingAndLastLeafWins() {
        var doc = read("""
                <OFX>
                <STMTRS><STMTTRN><TRNAMT>1</TRNAMT></STMTTRN></STMTRS>
                <STMTRS><CURDEF>USD</CURDEF><STMTTRN><TRNAMT>123456789.123456</TRNAMT><MEMO>A</MEMO><MEMO>B</MEMO></STMTTRN></STMTRS>
                <STMTRS><STMTTRN><TRNAMT>1.</TRNAMT></STMTTRN><LEDGERBAL><BALAMT>1.0000001</BALAMT></LEDGERBAL></STMTRS>
                <CCSTMTRS><CURDEF>JPY</CURDEF><STMTTRN><TRNAMT>-.25</TRNAMT></STMTTRN></CCSTMTRS>
                <STMTRS><CURDEF>ZZZ</CURDEF><STMTTRN><TRNAMT>2</TRNAMT></STMTTRN></STMTRS>
                <STMTRS><CURDEF>USD</CURDEF><STMTTRN><TRNAMT>9.2.2</TRNAMT></STMTTRN></STMTRS>
                </OFX>
                """);
        assertEquals("the statement declares no CURDEF, so this is a number in no currency", field(doc, 0, "TRNAMT").get("why"));
        assertEquals(new BigDecimal("123456789.123456"), ((Money) field(doc, 2, "TRNAMT").get("value")).amount());
        assertEquals("B", field(doc, 2, "MEMO").get("value"));
        assertEquals(record("kind", "xml", "path", "OFX/STMTRS/STMTTRN/MEMO", "occurrence", 1),
                field(doc, 2, "MEMO").get("location"));
        assertEquals("USD", field(doc, 4, "TRNAMT").get("currency"));
        assertEquals("1.00", field(doc, 4, "TRNAMT").get("value").toString());
        assertEquals("'USD' is not a currency this build knows", field(doc, 5, "BALAMT").get("why"));
        assertEquals(Money.of("JPY", "-.25"), field(doc, 7, "TRNAMT").get("value"));
        assertEquals("'ZZZ' is not a currency this build knows", field(doc, 9, "TRNAMT").get("why"));
        assertEquals(UNKNOWN, field(doc, 11, "TRNAMT").get("currency"));
        assertEquals("'9.2.2' is not a signed decimal amount", field(doc, 11, "TRNAMT").get("why"));
    }

    @Test
    void o04ForeignCorpusAndPeriodEdges() throws IOException {
        var names = List.of("anzcc.ofx", "bank_medium.ofx", "bank_small.ofx", "checking.ofx",
                "error_message.ofx", "fidelity-savings.ofx", "multiple_accounts.ofx",
                "ofx-v102-empty-tags.ofx", "signon_fail.ofx", "suncorp.ofx");
        int clean = 0;
        for (var name : names) {
            var path = ROOT.resolve("tests/finio/foreign_ofx").resolve(name);
            var doc = Finio.readFile(REG, path, Map.of());
            if (Finio.validate(REG, doc).isEmpty()) clean++;
            assertArrayEquals(Files.readAllBytes(path), Finio.writeText(REG, doc).text().bytes());
        }
        assertEquals(6, clean);
        var doc = read("""
                <OFX><STMTRS><CURDEF>USD</CURDEF>
                <BANKTRANLIST><DTSTART>20260101</DTSTART><DTEND>20260131</DTEND>
                <STMTTRN><FITID>A</FITID><TRNAMT>1</TRNAMT><DTPOSTED>20260201</DTPOSTED></STMTTRN>
                </BANKTRANLIST>
                <BANKTRANLIST><DTSTART>20260101</DTSTART>
                <STMTTRN><FITID>B</FITID><TRNAMT>1</TRNAMT><DTPOSTED>20260201</DTPOSTED></STMTTRN>
                </BANKTRANLIST>
                </STMTRS></OFX>
                """);
        assertEquals(List.of(), Finio.validate(REG, doc));
        var earlyPeriodOnly = read("""
                <OFX><STMTRS><CURDEF>USD</CURDEF><BANKTRANLIST><DTSTART>20260101</DTSTART><DTEND>20260131</DTEND>
                <STMTTRN><FITID>A</FITID><TRNAMT>1</TRNAMT><DTPOSTED>20260201[-5:EST]</DTPOSTED></STMTTRN>
                </BANKTRANLIST></STMTRS></OFX>
                """);
        assertEquals("20260201", Finio.validate(REG, earlyPeriodOnly).get(0).get("found"));
    }

    @Test
    void o05UntouchedSourceBytesAndAdapterMetadata() {
        byte[] bytes = {'<', 'X', '>', (byte) 0xe9, '\r', '\n'};
        var raw = new Raw(bytes);
        var doc = Finio.readText(REG, raw, Map.of("adapter", "ofx"));
        assertArrayEquals(bytes, Finio.writeText(REG, doc).text().bytes());
        assertEquals(new Raw(new byte[]{(byte) 0xe9, '\r', '\n'}), FinioOfx.scan(raw).get(0).get("raw"));
        assertTrue(FinioOfx.adapter().byteFidelity());
        assertTrue(FinioOfx.adapter().semanticFidelity());
        assertEquals(List.of("102", "103", "151", "160", "200", "202", "203", "211"), FinioOfx.registryEntry().get("known_revisions"));
        assertEquals(List.of(), doc.loss());
    }

    private static Finio.Document read(String text) { return Finio.readText(REG, new Raw(text), Map.of("adapter", "ofx")); }

    private static Map<String, Object> recognise(String text) { return FinioOfx.recognise(new Raw(text)); }

    @SuppressWarnings("unchecked")
    private static Map<String, Object> field(Finio.Document doc, int index, String name) {
        var row = (Map<String, Object>) ((List<?>) doc.records()).get(index);
        return (Map<String, Object>) ((Map<?, ?>) row.get("fields")).get(name);
    }

    private static Object printable(Object value) {
        if (value instanceof Raw raw) return raw.toString();
        if (value instanceof List<?> list) return list.stream().map(FinioOfxTest::printable).toList();
        if (value instanceof Map<?, ?> map) {
            var result = new LinkedHashMap<>();
            map.forEach((key, item) -> result.put(key, printable(item)));
            return result;
        }
        return value;
    }
}
