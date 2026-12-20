package org.gbasic.migration.stdlib;

import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import static org.gbasic.migration.runtime.GbPrint.Missing.UNKNOWN;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FinioCamtTest {
    private static final Path CDIR = Path.of("../tests/finio/camt");
    private static final Finio.Registry REG = Finio.registry(List.of(FinioCamt.adapter()));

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
    void camtV01RecognitionAndUnsupportedVersionRefusal() throws Exception {
        String stmtText = Files.readString(CDIR.resolve("statement.xml"));
        Map<String, Object> r = FinioCamt.recognise(new Finio.Raw(stmtText));
        assertEquals("exact", r.get("classification"));
        assertEquals("camt.053.001.08", r.get("revision"));
        assertEquals("unknown", FinioCamt.recognise(new Finio.Raw("")).get("classification"));
        assertEquals("unknown", FinioCamt.recognise(new Finio.Raw(Files.readAllBytes(CDIR.resolve("not_camt.xml")))).get("classification"));

        String mention = "Please send the camt file. The namespace is urn:iso:std:iso:20022:tech:xsd:camt.053.001.08 as agreed.";
        assertEquals("possible", FinioCamt.recognise(new Finio.Raw(mention)).get("classification"));

        byte[] older = Files.readAllBytes(CDIR.resolve("older_version.xml"));
        assertEquals("exact", FinioCamt.recognise(new Finio.Raw(older)).get("classification"));
        assertEquals("camt.053.001.02", FinioCamt.recognise(new Finio.Raw(older)).get("revision"));
        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> Finio.readText(REG, new Finio.Raw(older), Map.of()));
        assertTrue(ex.getMessage().contains("does not implement revision"));
        assertTrue(ex.getMessage().contains("camt.053.001.02") && ex.getMessage().contains("camt.053.001.08"));
    }

    @Test
    @SuppressWarnings("unchecked")
    void camtV02AndV03StatementArithmeticBalancesAndSummary() throws Exception {
        String stmtText = Files.readString(CDIR.resolve("statement.xml"));
        Finio.Document doc = Finio.readFile(REG, CDIR.resolve("statement.xml"), Map.of());
        List<Map<String, Object>> stmts = (List<Map<String, Object>>) entities(doc).get("statements");
        assertEquals(2, stmts.size());
        Map<String, Object> st0 = stmts.get(0);
        assertEquals(5, ((List<?>) st0.get("entries")).size());
        assertEquals(2, ((List<?>) st0.get("balances")).size());
        assertEquals("USD", st0.get("currency"));
        assertEquals(0, Finio.validate(REG, doc).size());

        Finio.Document bad = Finio.readFile(REG, CDIR.resolve("bad_balance.xml"), Map.of());
        List<Map<String, Object>> bi = Finio.validate(REG, bad);
        assertEquals(1, bi.size());
        assertEquals("balance_movement", bi.get(0).get("code"));
        String msg = (String) bi.get(0).get("message");
        assertTrue(msg.contains("13446.66") && msg.contains("13456.66"));

        String brokenSummary = stmtText.replace("<Sum>5550.10</Sum>", "<Sum>5550.11</Sum>");
        Finio.Document sdoc = Finio.readText(REG, new Finio.Raw(brokenSummary), Map.of());
        List<String> scodes = Finio.validate(REG, sdoc).stream().map(i -> (String) i.get("code")).toList();
        assertTrue(scodes.contains("summary_credit_total"));
        assertFalse(scodes.contains("balance_movement"));
    }

    @Test
    @SuppressWarnings("unchecked")
    void camtV04XmlLocationsByteSlicesAndSemanticRoundTrip() throws Exception {
        byte[] raw = Files.readAllBytes(CDIR.resolve("statement.xml"));
        Finio.Document doc = Finio.readText(REG, new Finio.Raw(raw), Map.of());
        List<Map<String, Object>> recs = records(doc);
        Map<String, Object> st0 = ((List<Map<String, Object>>) entities(doc).get("statements")).get(0);
        List<Integer> entries = (List<Integer>) st0.get("entries");

        Map<String, Object> a0 = (Map<String, Object>) fields(recs.get(entries.get(0))).get("amount");
        Map<String, Object> a3 = (Map<String, Object>) fields(recs.get(entries.get(3))).get("amount");
        Map<String, Object> loc0 = (Map<String, Object>) a0.get("location");
        Map<String, Object> loc3 = (Map<String, Object>) a3.get("location");
        assertEquals("xml", loc0.get("kind"));
        assertEquals("BkToCstmrStmt/Stmt/Ntry/Amt", loc0.get("path"));
        assertEquals(0, loc0.get("occurrence"));
        assertEquals(3, loc3.get("occurrence"));
        assertEquals("BkToCstmrStmt/Stmt/Ntry/Amt[3] (line 71)", Finio.describeLocation(loc3));

        int off = (int) loc0.get("byte_offset");
        int len = (int) loc0.get("byte_length");
        assertEquals("<Amt Ccy=\"USD\">1250.00</Amt>", new String(raw, off, len, StandardCharsets.UTF_8));

        assertFalse(doc.byteFidelity());
        Finio.Written out = Finio.writeText(REG, doc);
        assertFalse(out.text().equals(new Finio.Raw(raw)));
        List<Map<String, Object>> loss = (List<Map<String, Object>>) out.loss();
        assertEquals(1, loss.size());
        assertEquals("narrowed", loss.get(0).get("kind"));

        Finio.Document again = Finio.readText(REG, out.text(), Map.of());
        assertEquals(0, Finio.validate(REG, again).size());
        assertEquals(2, ((List<?>) entities(again).get("statements")).size());
    }

    @Test
    @SuppressWarnings("unchecked")
    void camtV05ToV07CounterpartyRemittanceLossAndMixedCurrency() throws Exception {
        String stmtText = Files.readString(CDIR.resolve("statement.xml"));
        Finio.Document doc = Finio.readText(REG, new Finio.Raw(stmtText), Map.of());
        List<Map<String, Object>> recs = records(doc);
        Map<String, Object> st0 = ((List<Map<String, Object>>) entities(doc).get("statements")).get(0);
        List<Integer> entries = (List<Integer>) st0.get("entries");

        Map<String, Object> detailed = fields(recs.get(entries.get(0)));
        Map<String, Object> bare = fields(recs.get(entries.get(1)));
        assertEquals("ORION LTD", ((Map<String, Object>) detailed.get("counterparty")).get("value"));
        assertEquals("ORION LTD", ((Map<String, Object>) detailed.get("debtor")).get("value"));
        assertEquals("unknown", ((Map<String, Object>) detailed.get("creditor")).get("status"));
        assertEquals("unknown", ((Map<String, Object>) bare.get("counterparty")).get("status"));
        assertEquals(UNKNOWN, ((Map<String, Object>) bare.get("counterparty")).get("value"));

        String rich = stmtText.replace("<Refs><EndToEndId>ORION</EndToEndId></Refs>",
                "<Refs><EndToEndId>ORION</EndToEndId><AcctSvcrRef>BANK-77</AcctSvcrRef></Refs>"
                        + "<RmtInf><Ustrd>INV 1001</Ustrd><Ustrd>INV 1002</Ustrd>"
                        + "<Strd><RfrdDocInf><Nb>1001</Nb></RfrdDocInf></Strd>"
                        + "<Strd><RfrdDocInf><Nb>1002</Nb></RfrdDocInf></Strd></RmtInf>"
                        + "<Purp><Cd>SUPP</Cd></Purp>");
        Finio.Document rdoc = Finio.readText(REG, new Finio.Raw(rich), Map.of());
        Map<String, Object> rst0 = ((List<Map<String, Object>>) entities(rdoc).get("statements")).get(0);
        int e0 = ((List<Integer>) rst0.get("entries")).get(0);
        Map<String, Object> rf = fields(records(rdoc).get(e0));
        assertEquals("INV 1001\nINV 1002", ((Map<String, Object>) rf.get("remittance")).get("value"));
        assertEquals(List.of("1001", "1002"), ((Map<String, Object>) rf.get("referred_documents")).get("value"));
        assertEquals("BANK-77", ((Map<String, Object>) rf.get("account_servicer_ref")).get("value"));
        List<Map<String, Object>> rloss = (List<Map<String, Object>>) rdoc.loss();
        assertEquals(1, rloss.size());
        assertTrue(((String) rloss.get(0).get("why")).contains("TxDtls/Purp/Cd is not interpreted"));
        assertEquals("SUPP", rloss.get(0).get("raw"));

        Finio.Document mixed = Finio.readFile(REG, CDIR.resolve("mixed_currency.xml"), Map.of());
        List<String> mcodes = Finio.validate(REG, mixed).stream().map(i -> (String) i.get("code")).toList();
        assertTrue(mcodes.contains("entry_currency"));
        assertTrue(mcodes.contains("uncountable_entry"));

        Finio.Document junk = Finio.readText(REG, new Finio.Raw(
                stmtText.replace("<Amt Ccy=\"USD\">87.45</Amt>", "<Amt Ccy=\"USD\">eighty seven</Amt>")), Map.of());
        Map<String, Object> jf = (Map<String, Object>) fields(records(junk).get(entries.get(1))).get("amount");
        assertEquals("invalid", jf.get("status"));
        assertEquals(UNKNOWN, jf.get("value"));
        assertEquals("eighty seven", jf.get("raw"));
        assertFalse(Finio.validate(REG, junk).isEmpty());
    }
}
