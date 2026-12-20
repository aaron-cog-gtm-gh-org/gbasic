package org.gbasic.migration.stdlib;

import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import static org.gbasic.migration.runtime.GbPrint.Missing.UNKNOWN;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FinioNachaTest {
    private static final Path NDIR = Path.of("../tests/finio/nacha");
    private static final Path CDIR = Path.of("../tests/finio/camt");
    private static final Finio.Registry REG = Finio.registry(List.of(FinioNacha.adapter()));
    private static final Finio.Registry ALL = Finio.registry(List.of(
            FinioNacha.adapter(), FinioCamt.adapter(), FinioBai2.adapter()));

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
    void nachaV01LayoutCoverageAndDirectionTable() {
        for (String kind : List.of("file_header", "batch_header", "entry_detail", "addenda", "batch_control", "file_control")) {
            assertTrue(Finio.coverage(FinioNacha.layoutFor(kind), 94).complete(), kind);
        }
        assertTrue(Finio.coverage(FinioNacha.layoutAddendaReturn(), 94).complete());
        assertTrue(Finio.coverage(FinioNacha.layoutAddendaNoc(), 94).complete());

        assertEquals("credit", FinioNacha.directionOf("22"));
        assertEquals("credit", FinioNacha.directionOf("21"));
        assertEquals("debit", FinioNacha.directionOf("55")); // loan debit quirk
        assertEquals("debit", FinioNacha.directionOf("26"));
        assertEquals("unknown", FinioNacha.directionOf("99"));
    }

    @Test
    void nachaV02RecognitionBranches() throws Exception {
        byte[] payroll = Files.readAllBytes(NDIR.resolve("payroll.ach"));
        Map<String, Object> r = FinioNacha.recognise(new Finio.Raw(payroll));
        assertEquals("exact", r.get("classification"));
        assertEquals(UNKNOWN, r.get("revision"));
        assertEquals("unknown", FinioNacha.recognise(new Finio.Raw(Files.readAllBytes(NDIR.resolve("near_miss.dat")))).get("classification"));
        assertEquals("unknown", FinioNacha.recognise(new Finio.Raw(Files.readAllBytes(NDIR.resolve("not_ach.txt")))).get("classification"));
        assertEquals("unknown", FinioNacha.recognise(new Finio.Raw("")).get("classification"));

        String damaged = new String(payroll).replace("A09410", "A09310");
        assertEquals("strong", FinioNacha.recognise(new Finio.Raw(damaged)).get("classification"));

        byte[] jumbled = Files.readAllBytes(NDIR.resolve("out_of_order.ach"));
        assertEquals("possible", FinioNacha.recognise(new Finio.Raw(jumbled)).get("classification"));
    }

    @Test
    @SuppressWarnings("unchecked")
    void nachaV03ToV06ArithmeticHashWrapBlockingAndCorruption() throws Exception {
        Finio.Document doc = Finio.readFile(REG, NDIR.resolve("payroll.ach"), Map.of());
        assertEquals("aba.nacha", doc.adapter());
        assertEquals(140, records(doc).size());
        List<Map<String, Object>> batches = (List<Map<String, Object>>) entities(doc).get("batches");
        assertEquals(3, batches.size());
        assertEquals(6, entities(doc).get("padding_records"));
        assertEquals(0, Finio.validate(REG, doc).size());

        // 10-digit hash truncation on batch 3 (120 entries)
        Map<String, Object> big = fields(records(doc).get(132));
        assertEquals(1999999880L, ((Map<String, Object>) big.get("entry_hash")).get("value"));
        long rawSum = (long) FinioNacha.batchTotals(records(doc), batches.get(2)).get("hash");
        assertTrue(rawSum > 10_000_000_000L);
        assertEquals(1999999880L, rawSum % 10_000_000_000L);

        // Corrupted total
        Finio.Document bad = Finio.readFile(REG, NDIR.resolve("bad_total.ach"), Map.of());
        List<Map<String, Object>> bi = Finio.validate(REG, bad);
        assertEquals(1, bi.size());
        assertEquals("batch_credit_total", bi.get(0).get("code"));
        String msg = (String) bi.get(0).get("message");
        assertTrue(msg.contains("4347.50") && msg.contains("4337.50"));

        // Out-of-order file still reads; validate names record_sequence
        Finio.Document jdoc = Finio.readFile(REG, NDIR.resolve("out_of_order.ach"), Map.of());
        List<String> jcodes = Finio.validate(REG, jdoc).stream().map(i -> (String) i.get("code")).toList();
        assertTrue(jcodes.contains("record_sequence"));
        assertTrue(jcodes.contains("batch_credit_total"));

        // Blocking factor check (139 records)
        byte[] payroll = Files.readAllBytes(NDIR.resolve("payroll.ach"));
        byte[] shortBytes = java.util.Arrays.copyOf(payroll, payroll.length - 95);
        Finio.Document sdoc = Finio.readText(REG, new Finio.Raw(shortBytes), Map.of());
        assertEquals(139, records(sdoc).size());
        assertTrue(Finio.validate(REG, sdoc).stream().anyMatch(i -> "blocking".equals(i.get("code"))));
    }

    @Test
    void nachaV07ByteFidelitySetFieldAndMultiAdapterRegistry() throws Exception {
        byte[] payroll = Files.readAllBytes(NDIR.resolve("payroll.ach"));
        Finio.Document doc = Finio.readText(REG, new Finio.Raw(payroll), Map.of());
        assertTrue(doc.byteFidelity());
        assertEquals(new Finio.Raw(payroll), Finio.writeText(REG, doc).text());

        // setField returns an updated copy without mutating doc and refuses wrong width
        assertThrows(IllegalArgumentException.class,
                () -> FinioNacha.setField(doc, 2, "amount", "123"));
        Finio.Document updated = FinioNacha.setField(doc, 2, "amount", "0000099900");
        assertEquals(new Finio.Raw(payroll), Finio.writeText(REG, doc).text());
        assertNotEquals(new Finio.Raw(payroll), Finio.writeText(REG, updated).text());
        assertTrue(Finio.validate(REG, updated).stream().anyMatch(i -> "batch_credit_total".equals(i.get("code"))));

        // Cross-adapter non-ambiguity
        Finio.Identification ni = Finio.identify(ALL, new Finio.Raw(payroll));
        assertEquals(1, ni.candidates().size());
        assertEquals("aba.nacha", ni.candidates().get(0).adapter());

        Finio.Identification ci = Finio.identify(ALL, new Finio.Raw(Files.readAllBytes(CDIR.resolve("statement.xml"))));
        assertEquals(1, ci.candidates().size());
        assertEquals("iso20022.camt053", ci.candidates().get(0).adapter());

        // Directory scan with revision-keyed counts
        Finio.Scan report = Finio.scan(ALL, CDIR);
        assertEquals(5, report.examined());
        assertEquals(3, report.counts().get("iso20022.camt053/camt.053.001.08"));
        assertEquals(1, report.counts().get("iso20022.camt053/camt.053.001.02"));
    }
}
