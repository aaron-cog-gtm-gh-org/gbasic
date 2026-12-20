package org.gbasic.migration.examples;

import java.io.IOException;
import java.io.PrintStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import org.gbasic.migration.runtime.GbPrint;
import org.gbasic.migration.runtime.GbXml;
import org.gbasic.migration.runtime.GbXmlException;

public final class XmlForm4Test {
    static final String FIXTURE = "examples/fixtures/edgar/form4_sample.xml";

    private XmlForm4Test() {}

    public static void main(String[] args) {
        try {
            run(System.out, Path.of(System.getProperty("gbasic.repo.root", "")).resolve(FIXTURE));
        } catch (IOException error) {
            throw new UncheckedIOException(error);
        }
    }

    static void run(PrintStream out, Path fixture) throws IOException {
        var doc = GbXml.parse(Files.readString(fixture, StandardCharsets.UTF_8));
        printHeader(out, doc);
        printTransactions(out, doc);
        printWildcard(out, doc);
        printAbsences(out, doc);
    }

    static void printHeader(PrintStream out, Object doc) {
        GbPrint.print(out, "doc_type=" + textAt(doc, "documentType"));
        GbPrint.print(out, "symbol=" + textAt(doc, "issuer/issuerTradingSymbol"));
        GbPrint.print(out, "owner_cik=" + textAt(doc, "reportingOwner/reportingOwnerId/rptOwnerCik"));
        GbPrint.print(out, "owner_name=" + textAt(doc, "reportingOwner/reportingOwnerId/rptOwnerName"));
    }

    static void printTransactions(PrintStream out, Object doc) {
        var transactions = GbXml.findAll(doc, "nonDerivativeTable/nonDerivativeTransaction");
        GbPrint.print(out, "nonderiv_txn_count=" + transactions.size());
        for (int i = 0; i < transactions.size(); i++) {
            Object transaction = transactions.get(i);
            String security = textAt(transaction, "securityTitle/value");
            String code = textAt(transaction, "transactionCoding/transactionCode");
            String shares = textAt(transaction, "transactionAmounts/transactionShares/value");
            Object priceNode = GbXml.find(transaction, "transactionAmounts/transactionPricePerShare/value");
            String price = priceNode == GbPrint.Missing.UNKNOWN ? "" : GbXml.text(priceNode);
            GbPrint.print(out, "  txn" + i + " security=" + security + " code=" + code
                    + " shares=" + shares + " price=[" + price + "]");
        }
    }

    static void printWildcard(PrintStream out, Object doc) {
        GbPrint.print(out, "wildcard_symbol=" + textAt(doc, "issuer/*"));
    }

    static void printAbsences(PrintStream out, Object doc) {
        var record = GbXml.parse("<rec id='42' kind='sale'><n>x</n></rec>");
        GbPrint.print(out, "attr_id=" + GbXml.attr(record, "id") + " attr_kind=" + GbXml.attr(record, "kind"));
        GbPrint.print(out, "attr_missing_unknown=" + (GbXml.attr(record, "absent") == GbPrint.Missing.UNKNOWN));
        GbPrint.print(out, "attr_default=" + GbXml.attr(record, "absent", "none"));

        GbPrint.print(out, "find_miss_unknown=" + (GbXml.find(doc, "no/such/path") == GbPrint.Missing.UNKNOWN));
        GbPrint.print(out, "find_all_miss_empty=" + GbXml.findAll(doc, "no/such/path").size());
        String message = "";
        try {
            textAt(doc, "nope");
        } catch (GbXmlException error) {
            message = error.getMessage();
        }
        GbPrint.print(out, "text_of_unknown_raises=" + message.contains("xml.text was given unknown"));
    }

    private static String textAt(Object node, String path) {
        return GbXml.text(GbXml.find(node, path));
    }
}
