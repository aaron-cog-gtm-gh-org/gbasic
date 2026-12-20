package org.gbasic.migration.examples;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import org.gbasic.migration.runtime.GbXml;
import org.gbasic.migration.runtime.GoldenTestSupport;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;

class XmlExamplesBatchTest {
    @Test
    void xmlParseTestMatchesGolden() throws Exception {
        GoldenTestSupport.assertStdout("examples/xml_parse_test.bas", XmlParseTest::main);
    }

    @Test
    void xmlPositionsTestMatchesGolden() throws Exception {
        GoldenTestSupport.assertStdout("examples/xml_positions_test.bas", XmlPositionsTest::main);
    }

    @Test
    void xmlReaderTestMatchesGoldenAndCleansTempFile() throws Exception {
        Path tmp = GbXml.resolvePath("examples/tmp_xml_reader.xml");
        // XMLREAD-V02: verify pre-existing temp file is replaced and cleaned up
        Files.writeString(tmp, "<stale/>", StandardCharsets.UTF_8);
        GoldenTestSupport.assertStdout("examples/xml_reader_test.bas", XmlReaderTest::main);
        assertFalse(Files.exists(tmp), "tmp_xml_reader.xml must be deleted after run");
    }

    @Test
    void xmlRefusalsTestMatchesGoldenAndCleansTempFile() throws Exception {
        Path tmp = GbXml.resolvePath("examples/tmp_xml_refusals.xml");
        GoldenTestSupport.assertStdout("examples/xml_refusals_test.bas", XmlRefusalsTest::main);
        assertFalse(Files.exists(tmp), "tmp_xml_refusals.xml must be deleted after run");
    }

    @Test
    void xmlWindow13FTestMatchesGolden() throws Exception {
        GoldenTestSupport.assertStdout("examples/xml_window_13f_test.bas", XmlWindow13FTest::main);
    }
}
