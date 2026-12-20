package org.gbasic.migration.examples;

import java.io.IOException;

import org.gbasic.migration.runtime.GbXml;
import org.junit.jupiter.api.Test;

import static org.gbasic.migration.examples.XmlExampleTestSupport.capture;
import static org.gbasic.migration.examples.XmlExampleTestSupport.readFixture;
import static org.gbasic.migration.runtime.GoldenTestSupport.assertStdout;
import static org.junit.jupiter.api.Assertions.assertEquals;

class XmlForm4TestParityTest {
    @Test
    void f4V01Golden() throws IOException {
        assertStdout("examples/xml_form4_test.bas", XmlForm4Test::main);
    }

    // examples/xml_form4_test.bas:7-13,34
    @Test
    void f4V02HeadersPreserveLeadingZerosAndWildcardOrder() throws IOException {
        var doc = GbXml.parse(readFixture(XmlForm4Test.FIXTURE));
        assertEquals("""
                doc_type=4
                symbol=AAPL
                owner_cik=0001780525
                owner_name=Newstead Jennifer
                wildcard_symbol=0000320193
                """, capture(out -> {
                    XmlForm4Test.printHeader(out, doc);
                    XmlForm4Test.printWildcard(out, doc);
                }));
    }

    // examples/xml_form4_test.bas:15-31
    @Test
    void f4V03PrintsAbsentAndPresentPrices() throws IOException {
        var doc = GbXml.parse(readFixture(XmlForm4Test.FIXTURE));
        assertEquals("""
                nonderiv_txn_count=2
                  txn0 security=Common Stock code=M shares=30104 price=[]
                  txn1 security=Common Stock code=F shares=16238 price=[296.42]
                """, capture(out -> XmlForm4Test.printTransactions(out, doc)));
    }

    // examples/xml_form4_test.bas:15-18
    @Test
    void f4V04EmptyTableHasNoTransactionRows() throws IOException {
        var doc = GbXml.parse("""
                <ownershipDocument>
                  <documentType>4</documentType>
                  <issuer><issuerTradingSymbol>AAPL</issuerTradingSymbol></issuer>
                  <reportingOwner><reportingOwnerId>
                    <rptOwnerCik>0001</rptOwnerCik><rptOwnerName>Example</rptOwnerName>
                  </reportingOwnerId></reportingOwner>
                  <nonDerivativeTable/>
                </ownershipDocument>
                """);
        assertEquals("nonderiv_txn_count=0\n", capture(out -> XmlForm4Test.printTransactions(out, doc)));
    }

    // examples/xml_form4_test.bas:37-48
    @Test
    void f4V05DistinguishesAttributesAndCatchesTextOfUnknown() throws IOException {
        var doc = GbXml.parse("<ownershipDocument/>");
        assertEquals("""
                attr_id=42 attr_kind=sale
                attr_missing_unknown=true
                attr_default=none
                find_miss_unknown=true
                find_all_miss_empty=0
                text_of_unknown_raises=true
                """, capture(out -> XmlForm4Test.printAbsences(out, doc)));
    }
}
