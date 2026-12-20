package org.gbasic.migration.stdlib;

import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MailTest {
    @Test
    void addressFormattingTrimsSurroundingSpace() {
        assertEquals("a@example.test", Mail.formatAddress("from", "  a@example.test  "));
    }

    @Test
    void composeRoundTripsEnvelopeAlternativeDateAndBinaryContent() {
        byte[] binary = {0, 65, (byte) 255};
        var composed = Mail.compose(Map.of("from", "Müller <a@example.test>", "to", "b@example.test",
                "bcc", "hidden@example.test", "subject", "résumé", "body", "hello", "html", "<b>é</b>",
                "attachments", List.of(Map.of("name", "bytes.bin", "content", binary)),
                "date", Instant.parse("2026-01-02T03:04:05Z"), "zone", "America/New_York"));
        assertEquals(List.of("b@example.test", "hidden@example.test"), composed.recipients());
        assertFalse(composed.text().contains("hidden@example.test"));
        assertTrue(composed.text().contains("Date: Thu, 01 Jan 2026 22:04:05 -0500\n"));
        assertTrue(composed.messageId().matches("<[0-9a-f]{32}@example\\.test>"));
        var decoded = Mail.parse(composed.text());
        assertEquals(List.of(), decoded.problems());
        assertEquals("Müller", decoded.from().name());
        assertEquals("résumé", decoded.subject());
        assertEquals("hello\n", decoded.text());
        assertEquals("<b>é</b>\n", decoded.html());
        assertEquals("1.1", decoded.textPart());
        assertEquals("1.2", decoded.htmlPart());
        assertEquals("bytes.bin", decoded.attachments().get(0).filename());
        assertArrayEquals(binary, decoded.attachments().get(0).body());
        assertEquals(-18000, decoded.dateOffset().totalSeconds());
        assertEquals("2026-01-02 03:04:05", decoded.date().toString());
    }

    @Test
    void composeRefusesHeaderBreaksReservedHeadersAndEmptyRecipients() {
        String from = "a@example.test", to = "b@example.test";
        assertTrue(assertThrows(IllegalArgumentException.class, () -> Mail.compose(Map.of("from", from, "to", to,
                "subject", "hello\r\nX-Other: bad"))).getMessage().startsWith("mail.compose: subject contains a line break"));
        assertTrue(assertThrows(IllegalArgumentException.class, () -> Mail.compose(Map.of("from", from, "to", to,
                "headers", Map.of("cOnTeNt-TyPe", "plain")))).getMessage().contains("would put the field in the message twice"));
        assertEquals("mail.compose: no recipients (to, cc and bcc are all empty)",
                assertThrows(IllegalArgumentException.class, () -> Mail.compose(Map.of("from", from))).getMessage());
    }

    @Test
    void parsedDuplicateHeadersQuotedPrintableAndBadHeaderBody() {
        var parsed = Mail.parse("From envelope\r\nSubject: =?utf-8?Q?caf=C3=A9?=\r\n\t=?utf-8?Q?_yes?=\r\n"
                + "X-Test: first\r\nx-test: second\r\nTo: Group: \"Last, First\" <x@example.test>;\r\n"
                + "Content-Type: text/plain; charset=utf-8\r\nContent-Transfer-Encoding: quoted-printable\r\n"
                + "not a header\r\nco= \t\r\nntent=21 \t");
        assertEquals("café yes", Mail.header(parsed, "subject"));
        assertEquals(List.of("first", "second"), Mail.headerAll(parsed, "X-TEST"));
        assertEquals(List.of(new Mail.Address("Last, First", "x@example.test")), parsed.to());
        assertEquals("not a header\ncontent!", parsed.text());
        assertTrue(parsed.problems().get(0).contains("the body is taken to begin there"));
    }

    @Test
    void relatedStartAndExtendedFilenameAndUnknownCharset() {
        var parsed = Mail.parse("Content-Type: multipart/related; boundary=b; start=\"<root>\"\n\n"
                + "--b\nContent-Type: text/plain\n\nnot root\n"
                + "--b\nContent-Type: text/html; charset=made-up\nContent-ID: <root>\n"
                + "Content-Disposition: inline; filename*0*=utf-8''caf%C3; filename*1*=%A9.html\n\n<b>root</b>\n--b--\n");
        assertNull(parsed.textPart());
        assertNull(parsed.html());
        assertEquals("2", parsed.htmlPart());
        assertEquals("café.html", parsed.attachments().get(0).filename());
        assertTrue(parsed.problems().get(0).startsWith("part 2: its charset 'made-up'"));
    }

    @Test
    void unpaddedBase64DecodesButMalformedBase64RemainsAvailable() {
        String head = "Content-Transfer-Encoding: base64\n\n";
        assertEquals("hi", Mail.parse(head + "aGk").text());
        var malformed = Mail.parse(head + "bad!");
        assertEquals("bad!", malformed.text());
        assertEquals(List.of("its base64 does not decode (base64_decode: not valid base64); its body is as sent"),
                malformed.problems());
    }

    @Test
    void flowedDepthAndOwnTextPreserveReplyUncertainty() {
        assertEquals("hello world\n> quotedline\n> -- \nend", Mail.unflow("hello  \nworld\n> quoted \n> line\n> -- \nend", true));
        assertEquals(new Mail.OwnText("Reply", "On Tuesday A wrote:\n> old\ninline", "attribution", 3,
                "1 unquoted line(s) below the quotation"),
                Mail.ownText("Reply\r\n\r\nOn Tuesday A wrote:\r\n> old\r\ninline"));
    }
}
