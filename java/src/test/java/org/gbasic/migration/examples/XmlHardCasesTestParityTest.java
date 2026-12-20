package org.gbasic.migration.examples;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;

import org.gbasic.migration.runtime.GbXml;
import org.gbasic.migration.runtime.GbXmlException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import static org.gbasic.migration.examples.XmlExampleTestSupport.capture;
import static org.gbasic.migration.examples.XmlExampleTestSupport.readFixture;
import static org.gbasic.migration.examples.XmlExampleTestSupport.repoPath;
import static org.gbasic.migration.runtime.GoldenTestSupport.assertStdout;
import static org.junit.jupiter.api.Assertions.*;

class XmlHardCasesTestParityTest {
    @Test
    void hardV01Golden() throws IOException {
        assertStdout("examples/xml_hard_cases_test.bas", XmlHardCasesTest::main);
    }

    // examples/xml_hard_cases_test.bas:28-44
    @Test
    void hardV02PreservesQualifiedAttributesAndDropsComments() throws IOException {
        var doc = GbXml.parse(readFixture(XmlHardCasesTest.FIXTURE));
        assertEquals("""
                attrs: {"xmlns:ns":"urn:example","attr":"plain","ns:qattr":"qualified"}
                both ids: {"xmlns:r":"urn:r","id":"plain","r:id":"rel"}
                """, capture(out -> XmlHardCasesTest.printAttributes(out, doc)));
        String children = capture(out -> XmlHardCasesTest.printChildren(out, doc));
        assertEquals("children: 10", children.lines().findFirst().orElseThrow());
        assertEquals(11L, children.lines().count());
        assertFalse(children.lines().anyMatch(line -> line.matches("\\d+ text .*")));
    }

    // examples/xml_hard_cases_test.bas:36-44
    @Test
    void hardV03PrintsTextChildrenInPlace() throws IOException {
        var doc = GbXml.parse("<root>left<b>bold</b>right</root>");
        assertEquals("""
                children: 3
                0 text [left]
                1 elem b qname=b text=[bold]
                2 text [right]
                """, capture(out -> XmlHardCasesTest.printChildren(out, doc)));
    }

    // examples/xml_hard_cases_test.bas:46-64; the original golden retains literal spacing.
    @Test
    void hardV04ReportsTrimmedTextAndReencodesStoredText() throws IOException {
        var doc = GbXml.parse(readFixture(XmlHardCasesTest.FIXTURE));
        String golden = Files.readString(repoPath("examples/xml_hard_cases_test.out"), StandardCharsets.UTF_8);
        String expected = golden.substring(golden.indexOf("--- text() ---"));
        assertEquals(expected, capture(out -> XmlHardCasesTest.printTextAndEncoding(out, doc)));
    }

    // examples/xml_hard_cases_test.bas:19-22
    @Test
    void hardV05ReadOrParseFailurePrecedesAnyOutput(@TempDir Path temp) throws IOException {
        var bytes = new ByteArrayOutputStream();
        Path invalid = Files.writeString(temp.resolve("invalid.xml"), "<r>");
        try (var out = new PrintStream(bytes, true, StandardCharsets.UTF_8)) {
            assertThrows(NoSuchFileException.class, () -> XmlHardCasesTest.run(out, temp.resolve("missing.xml")));
            assertThrows(GbXmlException.class, () -> XmlHardCasesTest.run(out, invalid));
        }
        assertEquals(0, bytes.size());
    }
}
