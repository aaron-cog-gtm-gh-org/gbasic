package org.gbasic.migration.stdlib;

import org.junit.jupiter.api.Test;

import java.math.BigInteger;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FinioBai2Test {
    private static final Path DIR = Path.of("../tests/finio/bai2");
    private static final Path FDIR = Path.of("../tests/finio/foreign_bai2");
    private static final Finio.Registry REG = Finio.registry(List.of(FinioBai2.adapter()));

    @SuppressWarnings("unchecked")
    private static List<Map<String, Object>> records(Finio.Document doc) {
        return (List<Map<String, Object>>) doc.records();
    }

    @SuppressWarnings("unchecked")
    private static Map<String, Object> entities(Finio.Document doc) {
        return (Map<String, Object>) doc.entities();
    }

    @SuppressWarnings("unchecked")
    private static Map<String, Object> fields(Map<String, Object> rec) {
        return (Map<String, Object>) rec.get("fields");
    }

    @Test
    void baiV01RecognitionFramingAndSlashFolding() throws Exception {
        Finio.Document st = Finio.readFile(REG, DIR.resolve("statement.bai"), Map.of());
        Finio.Document pk = Finio.readFile(REG, DIR.resolve("packed.bai"), Map.of());
        assertEquals("exact", st.classification());
        assertEquals("2", st.revision());
        assertEquals(records(st).size(), records(pk).size());
        assertEquals(0, Finio.validate(REG, st).size());
        assertEquals(0, Finio.validate(REG, pk).size());

        // Slash inside a transaction text field is folded back rather than splitting into a bogus record
        String withSlash = st.source().text().toString().replace("CHECK PAID, SERIAL 10231", "PAY/REF 10231");
        Finio.Document sl = Finio.readText(REG, new Finio.Raw(withSlash), Map.of());
        assertEquals(records(st).size(), records(sl).size());
        assertEquals(0, Finio.validate(REG, sl).size());

        assertEquals("unknown", FinioBai2.recognise(new Finio.Raw("")).get("classification"));
        assertEquals("unknown", FinioBai2.recognise(new Finio.Raw("02,foo/")).get("classification"));
        assertEquals("possible", FinioBai2.recognise(new Finio.Raw("01,a,b,260101,0000,1,,,2/")).get("classification"));
        assertEquals("strong", FinioBai2.recognise(new Finio.Raw("01,a,b,260101,0000,1,,,1/\n99,0,0,2/")).get("classification"));
    }

    @Test
    @SuppressWarnings("unchecked")
    void baiV02ContinuationExtendsFieldList() throws Exception {
        Finio.Document cd = Finio.readFile(REG, DIR.resolve("continued.bai"), Map.of());
        List<Map<String, Object>> recs = records(cd);
        List<Map<String, Object>> groups = (List<Map<String, Object>>) entities(cd).get("groups");
        Map<String, Object> acct = ((List<Map<String, Object>>) groups.get(0).get("accounts")).get(0);
        int ident = (int) acct.get("identifier");
        List<Map<String, Object>> sums = (List<Map<String, Object>>) fields(recs.get(ident)).get("summaries");
        assertEquals(2, sums.size());
        assertEquals("2830000", ((Map<String, Object>) sums.get(1).get("amount")).get("value").toString());
        assertEquals(ident, recs.get(ident + 1).get("continues"));
        assertEquals("continuation", recs.get(ident + 1).get("kind"));
    }

    @Test
    @SuppressWarnings("unchecked")
    void baiV03ThreeLevelControlTotalsAndLocations() throws Exception {
        Finio.Document doc = Finio.readFile(REG, DIR.resolve("statement.bai"), Map.of());
        Finio.Document bad = Finio.readFile(REG, DIR.resolve("bad_total.bai"), Map.of());
        assertEquals(records(doc).size(), records(bad).size());
        List<Map<String, Object>> bi = Finio.validate(REG, bad);
        assertEquals(1, bi.size());
        assertEquals("group_control_total", bi.get(0).get("code"));
        String msg = (String) bi.get(0).get("message");
        assertTrue(msg.contains("9790000") && msg.contains("9780000"));
        assertTrue(msg.contains("row "));

        Map<String, Object> loc = (Map<String, Object>) ((Map<String, Object>) fields(records(doc).get(2))
                .get("customer_account_number")).get("location");
        assertEquals("delimited", loc.get("kind"));
        assertEquals(2, loc.get("row"));
        assertEquals(1, loc.get("column"));
        assertEquals("row 2, column 1", Finio.describeLocation(loc));

        Map<String, Object> tx = fields(records(doc).get(4));
        assertEquals("CHECK PAID, SERIAL 10231", ((Map<String, Object>) tx.get("text")).get("value"));
        assertEquals("-125000", ((Map<String, Object>) tx.get("amount")).get("value").toString());
        assertEquals("ok", ((Map<String, Object>) tx.get("amount")).get("status"));
    }

    @Test
    @SuppressWarnings("unchecked")
    void baiV04ForeignSamplesSpecExampleAndBlockPadding() throws Exception {
        Finio.Document spec = Finio.readFile(REG, FDIR.resolve("spec-section3.txt"), Map.of());
        assertEquals(0, Finio.validate(REG, spec).size());
        List<Map<String, Object>> groups = (List<Map<String, Object>>) entities(spec).get("groups");
        Map<String, Object> acct = ((List<Map<String, Object>>) groups.get(0).get("accounts")).get(0);
        assertEquals(new BigInteger("72000000"), FinioBai2.accountTotal(records(spec), acct).get("total"));

        List<String> files = List.of(
                "sample1.txt", "sample2.txt", "sample3.txt",
                "sample4-continuations-newline-delimited.txt",
                "sample5-issue113.txt", "spec-section3.txt");
        int readOk = 0;
        int clean = 0;
        for (String nm : files) {
            Finio.Document d = Finio.readFile(REG, FDIR.resolve(nm), Map.of());
            readOk++;
            if (Finio.validate(REG, d).isEmpty()) {
                clean++;
            }
        }
        assertEquals(6, readOk);
        assertEquals(3, clean);

        Finio.Document s3 = Finio.readFile(REG, FDIR.resolve("sample3.txt"), Map.of());
        List<String> codes = Finio.validate(REG, s3).stream().map(i -> (String) i.get("code")).toList();
        assertEquals(List.of("record_code"), codes);
        assertFalse(codes.contains("file_record_count"));

        // Re-emission round-trips cleanly and preserves packed bytes exactly
        Finio.Written written = Finio.writeText(REG, spec);
        Finio.Document reparsed = Finio.readText(REG, written.text(), Map.of());
        assertEquals(0, Finio.validate(REG, reparsed).size());
        assertEquals(records(spec).size(), records(reparsed).size());

        Finio.Document pk = Finio.readFile(REG, DIR.resolve("packed.bai"), Map.of());
        Finio.Written pkWritten = Finio.writeText(REG, pk);
        Finio.Document pkAgain = Finio.readText(REG, pkWritten.text(), Map.of());
        assertEquals(0, Finio.validate(REG, pkAgain).size());
        assertEquals(pkWritten.text(), Finio.writeText(REG, pkAgain).text());
    }
}
