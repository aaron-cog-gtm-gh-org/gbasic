package org.gbasic.migration.examples;

import org.gbasic.migration.runtime.GbPrint;
import org.gbasic.migration.runtime.GbText;
import org.gbasic.migration.runtime.GbUnicodeCase;
import org.gbasic.migration.runtime.GoldenTestSupport;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TextInputParityTest {
    @Test
    void stringModifierPipelineTestGolden() throws IOException {
        GoldenTestSupport.assertStdout("examples/string_modifier_pipeline_test.bas", StringModifierPipelineTest::main);
    }

    @Test
    void pipelineBoundaries() {
        assertEquals(" | apple |  | ", StringModifierPipelineTest.pipeline("\t,apple,, \r", ",", " | "));
        assertEquals(List.of(""), GbText.splitLiteral(GbText.trim(" \t\r "), ","));
        assertEquals(List.of("a", "b", ""), GbText.splitLiteral("a.*b.*", ".*"));
        assertEquals("\0 café\u00a0", GbText.trim(" \0 café\u00a0 "));
        assertThrows(IllegalArgumentException.class, () -> GbText.splitLiteral("abc", ""));
    }

    @Test
    void stringTestGolden() throws IOException {
        GoldenTestSupport.assertStdout("examples/string_test.bas", StringTest::main);
    }

    @Test
    void unicodeBytesTestGolden() throws IOException {
        GoldenTestSupport.assertStdout("examples/unicode_bytes_test.bas", UnicodeBytesTest::main);
    }

    @Test
    void byteBoundaries() {
        assertEquals(0, GbText.code(GbText.chr(0) + "b"));
        assertEquals(0x10ffff, GbText.code(GbText.chr(0x10ffff)));
        assertArrayEquals(new byte[]{0, (byte) 255}, GbText.fromBytes(0, 255));
        assertEquals(240, GbText.byteAt("😀", 0));
        assertThrows(IllegalArgumentException.class, () -> GbText.chr(-1));
        assertThrows(IllegalArgumentException.class, () -> GbText.chr(0xd800));
        assertThrows(IllegalArgumentException.class, () -> GbText.chr(0x110000));
        assertThrows(IllegalArgumentException.class, () -> GbText.code(""));
        assertThrows(IllegalArgumentException.class, () -> GbText.fromBytes(-1));
        assertThrows(IllegalArgumentException.class, () -> GbText.fromBytes(256));
        assertThrows(IllegalArgumentException.class, () -> GbText.byteAt("", 0));
        assertThrows(IllegalArgumentException.class, () -> GbText.byteAt("é", -1));
        assertThrows(IllegalArgumentException.class, () -> GbText.byteAt("é", 2));
    }

    @Test
    void nulCodec() {
        assertEquals("\"a\\u0000b\"", GbText.encodeString("a\0b"));
        assertEquals("a\0b", GbText.decodeString("\"a\\u0000b\""));
        assertEquals("\"\\\"\\\\\\t\\r\\né\\u0008\\u000c\"", GbText.encodeString("\"\\\t\r\né\b\f"));
        assertEquals("\"\\/\t\r\né\b\f😀",
                GbText.decodeString("\"\\\"\\\\\\/\\t\\r\\né\\b\\f\\ud83d\\ude00\""));
        assertEquals("é", GbText.decodeString(" \"é\" "));
        assertThrows(IllegalArgumentException.class, () -> GbText.decodeString("é"));
        assertThrows(IllegalArgumentException.class, () -> GbText.decodeString("\"a\"b"));
        assertThrows(IllegalArgumentException.class, () -> GbText.decodeString("\"\\x\""));
        assertThrows(IllegalArgumentException.class, () -> GbText.decodeString("\"\\u00xx\""));
        assertThrows(IllegalArgumentException.class, () -> GbText.decodeString("\"\\ud800\""));
    }

    @Test
    void unicodeCaseTestGolden() throws IOException {
        GoldenTestSupport.assertStdout("examples/unicode_case_test.bas", UnicodeCaseTest::main);
    }

    @Test
    void caseMappingBoundaries() {
        assertTrue(GbUnicodeCase.caselessEquals("Straße", "STRASSE"));
        assertTrue(GbUnicodeCase.caselessEquals("Σς", "σσ"));
        assertFalse(GbUnicodeCase.caselessEquals("café", "cafe"));
        assertFalse(GbUnicodeCase.caselessEquals("café", "cafe\u0301"));
        assertFalse(GbUnicodeCase.caselessEquals("I", "ı"));
        assertEquals("ος", GbUnicodeCase.lower("ΟΣ"));
        assertEquals("οσ\u0301α", GbUnicodeCase.lower("ΟΣ\u0301Α"));
        assertEquals("ο\u0301ς\u0301", GbUnicodeCase.lower("Ο\u0301Σ\u0301"));
        assertEquals("σ", GbUnicodeCase.lower("Σ"));
        assertEquals("\ud801\udc00", GbUnicodeCase.upper("\ud801\udc28"));
        assertEquals("Ɤ", GbUnicodeCase.upper("ɤ"));
    }

    @Test
    void unicodeCharsTestGolden() throws IOException {
        GoldenTestSupport.assertStdout("examples/unicode_chars_test.bas", UnicodeCharsTest::main);
    }

    @Test
    void codePointBoundaries() {
        assertEquals(2, GbText.length("e\u0301"));
        assertEquals(0, GbText.length(""));
        assertEquals("", GbText.left("a😀b", -1));
        assertEquals("a😀b", GbText.left("a😀b", Integer.MAX_VALUE));
        assertEquals("", GbText.right("a😀b", -1));
        assertEquals("a😀b", GbText.right("a😀b", Integer.MAX_VALUE));
        assertEquals("a😀", GbText.mid("a😀b", -1, 2));
        assertEquals("", GbText.mid("a😀b", 1, -1));
        assertEquals("😀b", GbText.mid("a😀b", 1, Integer.MAX_VALUE));
        assertEquals("a😀Xb", GbText.mid("a😀b", 2, 0, "X"));
        assertEquals(2, GbText.findOrNothing("a😀b", "b"));
        assertEquals(1, GbText.findOrNothing("a😀b", "😀"));
        assertEquals(0, GbText.findOrNothing("", ""));
        assertSame(GbPrint.Missing.NOTHING, GbText.findOrNothing("a😀b", "."));
    }

    @Test
    void utf8BomTestGolden() throws IOException {
        GoldenTestSupport.assertStdout("examples/utf8_bom_test.bas", Utf8BomTest::main);
    }

    @Test
    void originalFixtureBeginsWithBom() throws IOException {
        Path repo = Path.of(System.getProperty("gbasic.repo.root"));
        try (var source = Files.newInputStream(repo.resolve("examples/utf8_bom_test.bas"))) {
            assertArrayEquals(new byte[]{(byte) 0xef, (byte) 0xbb, (byte) 0xbf}, source.readNBytes(3));
        }
    }
}
