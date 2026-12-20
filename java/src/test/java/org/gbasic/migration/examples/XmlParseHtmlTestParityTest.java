package org.gbasic.migration.examples;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import static org.gbasic.migration.examples.XmlExampleTestSupport.capture;
import static org.gbasic.migration.examples.XmlExampleTestSupport.repoPath;
import static org.gbasic.migration.runtime.GoldenTestSupport.assertStdout;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class XmlParseHtmlTestParityTest {
    @Test
    void htmlV01Golden() throws IOException {
        assertStdout("examples/xml_parse_html_test.bas", XmlParseHtmlTest::main);
    }

    // examples/xml_parse_html_test.bas:12-20
    @Test
    void htmlV02FindsFilingSentinelsAcrossInlineTags() throws IOException {
        assertEquals("""
                root=html
                sentinel1=found
                sentinel2=found
                sentinel3=found
                """, capture(out -> XmlParseHtmlTest.reportFiling(out, repoPath(XmlParseHtmlTest.FIXTURE))));
    }

    // examples/xml_parse_html_test.bas:23-26
    @Test
    void htmlV03RepairsSoupWithoutLayoutSeparators() throws IOException {
        assertEquals("""
                soup_root=html
                soup_text=TitlePara onebolditalic
                """, capture(XmlParseHtmlTest::reportSoup));
    }

    // examples/xml_parse_html_test.bas:29-34
    @Test
    void htmlV04ReportsOffsetZeroAndMissingCase() throws IOException {
        assertEquals("probe=found\nprobe=MISSING\n", capture(out -> {
            XmlParseHtmlTest.reportSentinel(out, "probe", "ABC", "ABC");
            XmlParseHtmlTest.reportSentinel(out, "probe", "ABC", "abc");
        }));
    }

    // examples/xml_parse_html_test.bas:12-15
    @Test
    void htmlV05MissingFixtureDoesNotPrint(@TempDir Path temp) {
        var bytes = new ByteArrayOutputStream();
        try (var out = new PrintStream(bytes, true, StandardCharsets.UTF_8)) {
            assertThrows(NoSuchFileException.class, () -> XmlParseHtmlTest.run(out, temp.resolve("missing.htm")));
        }
        assertEquals(0, bytes.size());
    }
}
