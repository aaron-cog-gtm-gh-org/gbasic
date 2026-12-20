package org.gbasic.migration.examples;

import java.io.IOException;
import java.io.PrintStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import org.gbasic.migration.runtime.GbPrint;
import org.gbasic.migration.runtime.GbXml;

public final class XmlParseHtmlTest {
    static final String FIXTURE = "examples/fixtures/edgar/tenk_10ka_sample.htm";

    private XmlParseHtmlTest() {}

    public static void main(String[] args) {
        try {
            run(System.out, Path.of(System.getProperty("gbasic.repo.root", "")).resolve(FIXTURE));
        } catch (IOException error) {
            throw new UncheckedIOException(error);
        }
    }

    static void run(PrintStream out, Path fixture) throws IOException {
        reportFiling(out, fixture);
        reportSoup(out);
    }

    static void reportFiling(PrintStream out, Path fixture) throws IOException {
        String source = String.join("\n", Files.readAllLines(fixture, StandardCharsets.UTF_8));
        var doc = GbXml.parseHtml(source);
        GbPrint.print(out, "root=" + doc.get("name"));
        String text = GbXml.text(doc);
        reportSentinel(out, "sentinel1", text, "SECURITIES AND EXCHANGE COMMISSION");
        reportSentinel(out, "sentinel2", text, "For the fiscal year ended March 31, 2026");
        reportSentinel(out, "sentinel3", text, "Emerging growth company");
    }

    static void reportSoup(PrintStream out) {
        var soup = GbXml.parseHtml("<html><body><h1>Title<p>Para one<b>bold<i>italic</body>");
        GbPrint.print(out, "soup_root=" + soup.get("name"));
        GbPrint.print(out, "soup_text=" + GbXml.text(soup));
    }

    static void reportSentinel(PrintStream out, String label, String haystack, String needle) {
        GbPrint.print(out, label + (haystack.contains(needle) ? "=found" : "=MISSING"));
    }
}
