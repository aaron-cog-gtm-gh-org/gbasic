package org.gbasic.migration.stdlib;

import org.gbasic.migration.runtime.GbNumber;
import org.gbasic.migration.runtime.GbXml;
import org.gbasic.migration.runtime.Money;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.gbasic.migration.runtime.GbPrint.Missing.UNKNOWN;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FinioIso20022Test {

    @Test
    void isoV01NamespaceDeclarationAndFamilyMatching() {
        assertEquals("urn:iso:std:iso:20022:tech:xsd:", FinioIso20022.namespacePrefix());
        String xml = "<Document xmlns=\"urn:iso:std:iso:20022:tech:xsd:pain.001.001.03\"></Document>";
        String msg = FinioIso20022.declaredMessage(xml);
        assertEquals("pain.001.001.03", msg);
        assertEquals("pain.001.001.03", FinioIso20022.declaredMessage(new Finio.Raw(xml)));
        assertTrue(FinioIso20022.isFamily(msg, "pain.001"));
        assertFalse(FinioIso20022.isFamily(msg, "pain.001.001.03"));
        assertFalse(FinioIso20022.isFamily(msg, "camt.053"));
        assertEquals("", FinioIso20022.declaredMessage("<Document/>"));
    }

    @Test
    void isoV02AndV03TextAndNumberFields() {
        Map<String, Object> root = GbXml.parse(
                "<R><A>  hi </A><B>   </B><N>42</N><Bad>12a</Bad></R>",
                Map.of("keep_space", true));

        var a = FinioIso20022.textField(root, "A", "R/A", 0);
        assertEquals("ok", a.get("status"));
        assertEquals("hi", a.get("value"));
        assertEquals("hi", a.get("raw"));
        assertEquals("R/A[0]", Finio.describeLocation((Map<String, ?>) a.get("location")));

        var b = FinioIso20022.textField(root, "B", "R/B", 1);
        assertEquals("unknown", b.get("status"));
        assertEquals(UNKNOWN, b.get("value"));
        assertEquals("", b.get("raw"));

        var c = FinioIso20022.textField(root, "C", "R/C", 0);
        assertEquals("unknown", c.get("status"));
        assertEquals(UNKNOWN, c.get("raw"));

        var n = FinioIso20022.numberField(root, "N", "R/N", 0);
        assertEquals("ok", n.get("status"));
        assertEquals(42L, n.get("value"));

        var bad = FinioIso20022.numberField(root, "Bad", "R/Bad", 0);
        assertEquals("invalid", bad.get("status"));
        assertEquals("expected a count, found '12a'", bad.get("why"));

        var absentNum = FinioIso20022.numberField(root, "Missing", "R/Missing", 0);
        assertEquals("unknown", absentNum.get("status"));
    }

    @Test
    void isoV04AmountFieldBranches() {
        Map<String, Object> root = GbXml.parse(
                "<R><A Ccy=\"USD\">12.34</A><NoCcy>10</NoCcy>"
                        + "<BadAmt Ccy=\"USD\">1.2.3</BadAmt>"
                        + "<BadCcy Ccy=\"ZZZ\">10</BadCcy>"
                        + "<Empty Ccy=\"USD\"> </Empty></R>");

        var ok = FinioIso20022.amountField(root, "A", "R/A", 0);
        assertEquals("ok", ok.get("status"));
        assertEquals(Money.of("USD", "12.34"), ok.get("value"));
        assertEquals("USD", ok.get("currency"));

        var noCcy = FinioIso20022.amountField(root, "NoCcy", "R/NoCcy", 0);
        assertEquals("invalid", noCcy.get("status"));
        assertEquals("the amount carries no Ccy attribute, so it is a number in no currency", noCcy.get("why"));

        var badAmt = FinioIso20022.amountField(root, "BadAmt", "R/BadAmt", 0);
        assertEquals("invalid", badAmt.get("status"));
        assertEquals("'1.2.3' is not a decimal amount", badAmt.get("why"));

        var badCcy = FinioIso20022.amountField(root, "BadCcy", "R/BadCcy", 0);
        assertEquals("invalid", badCcy.get("status"));
        assertEquals("'ZZZ' is not a currency this build knows", badCcy.get("why"));

        var empty = FinioIso20022.amountField(root, "Empty", "R/Empty", 0);
        assertEquals("unknown", empty.get("status"));

        var absent = FinioIso20022.amountField(root, "None", "R/None", 0);
        assertEquals("unknown", absent.get("status"));
        assertEquals(UNKNOWN, absent.get("raw"));
    }

    @Test
    void isoV05AndV06DecimalFieldAndPredicates() {
        Map<String, Object> root = GbXml.parse("<R><S>99.50</S><Bad>abc</Bad></R>");

        var ok = FinioIso20022.decimalField(root, "S", "R/S", 0, "EUR");
        assertEquals("ok", ok.get("status"));
        assertEquals(Money.of("EUR", "99.50"), ok.get("value"));

        var noCcy = FinioIso20022.decimalField(root, "S", "R/S", 0, "");
        assertEquals("invalid", noCcy.get("status"));
        assertEquals("this total has no currency of its own and its context declares none", noCcy.get("why"));

        var badCcy = FinioIso20022.decimalField(root, "S", "R/S", 0, "ZZZ");
        assertEquals("invalid", badCcy.get("status"));

        var badDec = FinioIso20022.decimalField(root, "Bad", "R/Bad", 0, "EUR");
        assertEquals("invalid", badDec.get("status"));

        var missing = FinioIso20022.decimalField(root, "Missing", "R/Missing", 0, "EUR");
        assertEquals("unknown", missing.get("status"));

        assertFalse(FinioIso20022.isDecimal(""));
        assertFalse(FinioIso20022.isDecimal("."));
        assertFalse(FinioIso20022.isDecimal("-."));
        assertTrue(FinioIso20022.isDecimal("-0.5"));
        assertTrue(FinioIso20022.isDecimal("12.34"));
        assertFalse(FinioIso20022.isDecimal("+1"));
        assertFalse(FinioIso20022.isDecimal("1-2"));

        assertFalse(FinioIso20022.allDigits(""));
        assertTrue(FinioIso20022.allDigits("09"));
        assertFalse(FinioIso20022.allDigits("9a"));
    }
}
