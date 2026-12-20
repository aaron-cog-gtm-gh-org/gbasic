package org.gbasic.migration.examples;

import org.gbasic.migration.runtime.GbPrint;

import java.io.IOException;
import java.util.List;

import org.gbasic.migration.runtime.GbXml;
import org.gbasic.migration.runtime.GbXmlException;
import org.junit.jupiter.api.Test;

import static org.gbasic.migration.examples.XmlExampleTestSupport.capture;
import static org.gbasic.migration.runtime.GoldenTestSupport.assertStdout;
import static org.junit.jupiter.api.Assertions.*;

class XmlFindPathsTestParityTest {
    @Test
    void pathV01Golden() throws IOException {
        assertStdout("examples/xml_find_paths_test.bas", XmlFindPathsTest::main);
    }

    // examples/xml_find_paths_test.bas:8-26,33-44
    @Test
    void pathV02WalksEveryParentAndAgreesOnFirstMatch() throws IOException {
        var root = GbXml.parse(XmlFindPathsTest.SOURCE);
        assertEquals("[1][2][3]", XmlFindPathsTest.texts(GbXml.findAll(root, "s/n")));
        assertEquals("[1][2][t][3]", XmlFindPathsTest.texts(GbXml.findAll(root, "*/n")));
        assertEquals("[0][1][2][3][deep]", XmlFindPathsTest.texts(GbXml.findAll(root, "s/*")));
        assertEquals("[deep]", XmlFindPathsTest.texts(GbXml.findAll(root, "s/g/n")));
        assertEquals("[1][2][3]", XmlFindPathsTest.texts(GbXml.findAll(root, "//s//n//")));
        assertEquals(3, GbXml.findAll(root, "s").size());
        assertEquals("1", GbXml.text(GbXml.find(root, "s/n")));
        assertEquals("deep", GbXml.text(GbXml.find(root, "s/g/n")));
        assertEquals("1", GbXml.text(GbXml.find(root, "*/n")));
        assertEquals("", capture(out -> assertTrue(XmlFindPathsTest.agree(out, root))));
    }

    // examples/xml_find_paths_test.bas:10-16,28-31
    @Test
    void pathV03MissesHaveNoNodesOrText() {
        var root = GbXml.parse(XmlFindPathsTest.SOURCE);
        for (String path : List.of("n", "s/q", "", "///")) {
            assertEquals(GbPrint.Missing.UNKNOWN, GbXml.find(root, path));
            assertEquals(List.of(), GbXml.findAll(root, path));
        }
        assertEquals("", XmlFindPathsTest.texts(List.of()));
    }

    // examples/xml_find_paths_test.bas:47-57
    @Test
    void pathV04ReportsBothRefusalsAndContinues() throws IOException {
        var root = GbXml.parse(XmlFindPathsTest.SOURCE);
        assertEquals("""
                65 steps: xml.find: the path has more than 64 steps
                1024 bytes: xml.find_all: the path is 1024 bytes, and a path may be at most 1023
                64 steps: true
                1023 bytes: 0
                """, capture(out -> XmlFindPathsTest.printLimits(out, root)));
    }

    // examples/xml_find_paths_test.bas:52-54; the native limit is in UTF-8 bytes.
    @Test
    void pathV05CountsMultibytePathsInBytes() {
        var root = GbXml.parse(XmlFindPathsTest.SOURCE);
        var error = assertThrows(GbXmlException.class, () -> GbXml.findAll(root, "é".repeat(512)));
        assertEquals(5001, error.errorCode());
        assertEquals("xml.find_all: the path is 1024 bytes, and a path may be at most 1023", error.getMessage());
    }
}
