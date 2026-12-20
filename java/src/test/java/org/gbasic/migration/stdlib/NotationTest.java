package org.gbasic.migration.stdlib;

import org.gbasic.migration.runtime.GbDateTime;
import org.gbasic.migration.runtime.GbDateTime.Precision;
import org.gbasic.migration.runtime.GbDuration;
import org.gbasic.migration.runtime.GbNumber;
import org.gbasic.migration.runtime.GoldenTestSupport;
import org.gbasic.migration.runtime.Money;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

import static org.gbasic.migration.runtime.GbNumber.Kind.DECIMAL;
import static org.gbasic.migration.runtime.GbNumber.Kind.INEXACT;
import static org.gbasic.migration.runtime.GbNumber.Kind.INTEGER;
import static org.gbasic.migration.runtime.GbPrint.Missing.NOTHING;
import static org.gbasic.migration.runtime.GbPrint.Missing.UNKNOWN;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class NotationTest {
    @Test
    void tryDecoderReturnsFailureForUnterminatedArray() {
        var result = Notation.tryFromText("[1");
        assertEquals(false, result.get("ok"));
        assertSame(NOTHING, result.get("value"));
    }

    @Test
    void v1SourceShapeGolden() throws IOException {
        // tests/run_notation.sh:70-97
        GbDateTime date = GbDateTime.date(LocalDate.of(2026, 3, 15), Precision.DAY);
        Money price = Money.of("USD", "19.99");
        Map<String, Object> document = new LinkedHashMap<>();
        document.put("id", GbNumber.integer(4471));
        document.put("issued", date);
        document.put("customer", Map.of("name", "Ada Lovelace & Co."));
        document.put("prices", List.of(price, Money.of("USD", "3.459"), Money.of("JPY", "500")));
        document.put("dates", List.of(date, date));
        document.put("total", price);
        GoldenTestSupport.assertStdoutAgainst(repo().resolve("java/src/test/resources/notation-shape.stdout"),
                args -> System.out.println(Notation.toText(document)));
        Map<?, ?> decoded = assertInstanceOf(Map.class, Notation.fromText(Notation.toText(document)));
        assertEquals(List.copyOf(document.keySet()), List.copyOf(decoded.keySet()));
        assertEquals(document.get("prices"), decoded.get("prices"));
        assertEquals(document.get("dates"), decoded.get("dates"));
        assertEquals("4471", decoded.get("id").toString());
    }

    @Test
    void v2StringsKeysCommentsAndLocations() {
        // tests/notation_test.bas:117-141, 181-200; stdlib/notation.bas:431-591
        Map<String, Object> keys = new LinkedHashMap<>();
        keys.put("_a2", "she said \"go\"\\\n\t\u0007\u001b\u007f");
        keys.put("", "a\0b");
        keys.put("a\0z", "cafe 日本語 😀");
        keys.put("end", "don't");
        String document = Notation.toText(keys);
        assertTrue(document.contains("_a2: \"she said \\\"go\\\"\\\\\\n\\t\\u{07}\\u{1B}\\u{7F}\""));
        assertTrue(document.contains("\"\": \"a\\u{0}b\""));
        assertTrue(document.contains("\"a\\u{0}z\": \"cafe 日本語 😀\""));
        assertEquals(keys, Notation.fromText("' η\r\n\t" + document + " ' ignored 😀"));
        assertEquals(Map.of("a", "don't", "é", "😀", "a\0b", "c"),
                Notation.fromText("{ a: \"don't\", é: \"\\u{1F600}\", \"a\\u{0}b\": \"c\" }"));
        assertEquals(List.of("raw\n\0"), Notation.fromText("[\"raw\n\0\"]"));
        failure("{\"é\": 1 \"b\":2}", "notation: expected ',' or '}' at line 1, column 10");
        failure("[\"a\nb\" 1]", "notation: expected ',' or ']' at line 1, column 8");
        failure("['xyz", "notation: expected a value at line 1, column 6");
    }

    @Test
    void v3ScalarsNumbersAndLiveHandles() {
        // stdlib/notation.bas:208-248, 599-618, 738-760
        assertEquals("{}\n", Notation.toText(Map.of()));
        assertEquals("[]\n", Notation.toText(List.of()));
        assertEquals(Map.of(), Notation.fromText("{}"));
        assertEquals(List.of(), Notation.fromText("[]"));
        String source = "[nothing, unknown, true, false, 9007199254740993, 1.0, 0.100000000000000001,"
                + " 1e0, -0.0, 0xA, 0x1.8p1, +INFINITY, -inf, nan, -nan]";
        List<?> values = assertInstanceOf(List.class, Notation.fromText(source));
        assertSame(NOTHING, values.get(0));
        assertSame(UNKNOWN, values.get(1));
        assertEquals(List.of(true, false), values.subList(2, 4));
        number(values.get(4), INTEGER, "9007199254740993");
        number(values.get(5), DECIMAL, "1");
        number(values.get(6), DECIMAL, "0.100000000000000001");
        number(values.get(7), INEXACT, "1");
        number(values.get(8), INEXACT, "-0");
        number(values.get(9), INEXACT, "10");
        number(values.get(10), INEXACT, "3");
        number(values.get(11), INEXACT, "inf");
        number(values.get(12), INEXACT, "-inf");
        number(values.get(13), INEXACT, "nan");
        number(values.get(14), INEXACT, "-nan");
        assertEquals("[ 1, 1, -0, 0, 10, 1e+20 ]\n",
                Notation.toText(Notation.fromText("[1.0, 1e0, -0e0, -0, 0xA, 1e20]")));
        List<?> edge = assertInstanceOf(List.class, Notation.fromText(
                "[-9223372036854775808, 9223372036854775808, 1e999999, 1e-999999, -nan(INF), 0.0000000000000000001]"));
        number(edge.get(0), INTEGER, "-9223372036854775808");
        number(edge.get(1), INEXACT, "9.223372036854776e+18");
        number(edge.get(2), INEXACT, "inf");
        number(edge.get(3), INEXACT, "0");
        number(edge.get(4), INEXACT, "-nan");
        number(edge.get(5), INEXACT, "1e-19");
        assertEquals("notation: the document root must be a record or an array; got nothing",
                assertThrows(IllegalArgumentException.class, () -> Notation.toText(NOTHING)).getMessage());
        assertEquals("notation: the document root must be a record or an array; got number",
                assertThrows(IllegalArgumentException.class, () -> Notation.toText(5)).getMessage());
        assertEquals("notation: a regex value cannot be written as text (<regex a+>)"
                        + " -- it is a live handle rather than data, and writing it would read back as a string",
                assertThrows(IllegalArgumentException.class,
                        () -> Notation.toText(Map.of("r", new Notation.LiveHandle("regex", "<regex a+>")))).getMessage());
    }

    @Test
    void v4DefaultsCascadeAndStopAtRecords() {
        // stdlib/notation.bas:261-380, 766-831; tests/notation_test.bas:105-115, 172-180
        GbDateTime date = GbDateTime.date(LocalDate.of(2026, 3, 15), Precision.DAY);
        assertEquals("{date}: [ [ \"2026-03-15\" ], [] ]\n", Notation.toText(List.of(List.of(date), List.of())));
        assertEquals("[ [], {date}: [ \"2026-03-15\" ] ]\n", Notation.toText(List.of(List.of(), List.of(date))));
        assertEquals(List.of(List.of(date), List.of()), Notation.fromText("{date}: [[2026-03-15],[]]"));
        assertEquals(List.of(List.of(date), List.of(Money.of("EUR", "2"))),
                Notation.fromText("[{date}:[\"2026-03-15\"],{EUR}:[2]]"));
        assertEquals("[ {date}: [ \"2026-03-15\" ], {EUR}: [ \"2\" ] ]\n",
                Notation.toText(List.of(List.of(date), List.of(Money.of("EUR", "2")))));
        assertEquals(List.of(Money.of("USD", "1"), List.of(Money.of("JPY", "500")), Map.of("name", "Ada")),
                Notation.fromText("{USD}: [1, {JPY}:[500], {name:\"Ada\"}]"));
        assertEquals("[ {USD}: \"1\", \"plain\" ]\n", Notation.toText(List.of(Money.of("USD", "1"), "plain")));
        assertEquals(List.of(), Notation.fromText("{nosuch}: []"));
        assertEquals(List.of(Map.of()), Notation.fromText("{nosuch}: [{}]"));
    }

    @Test
    void v5DateTimePrecisionOffsetsAndWarnings() {
        // tests/notation_test.bas:62-103; src/eval.c:9049-9376, 53435-53498
        String doc = "{\"y\" {date}:2026, m {date}: \"2026-03\", d {date}:\"2024-02-29\","
                + " h {date}:\"2026-03-15 12\", i {date}:\"2026-03-15 12:05\","
                + " s {datetime}:\"2026-03-15\", t {time}:\"14:30:05\"}";
        Map<?, ?> values = assertInstanceOf(Map.class, Notation.fromText(doc));
        assertEquals(GbDateTime.date(LocalDate.of(2026, 1, 1), Precision.YEAR), values.get("y"));
        assertEquals(GbDateTime.date(LocalDate.of(2026, 3, 1), Precision.MONTH), values.get("m"));
        assertEquals(GbDateTime.date(LocalDate.of(2024, 2, 29), Precision.DAY), values.get("d"));
        assertEquals(new GbDateTime(LocalDateTime.of(2026, 3, 15, 12, 0), Precision.HOUR, false), values.get("h"));
        assertEquals(new GbDateTime(LocalDateTime.of(2026, 3, 15, 12, 5), Precision.MINUTE, false), values.get("i"));
        assertEquals(GbDateTime.date(LocalDate.of(2026, 3, 15), Precision.SECOND), values.get("s"));
        assertEquals(GbDateTime.time(LocalTime.of(14, 30, 5), Precision.SECOND), values.get("t"));
        assertEquals(values, Notation.fromText(Notation.toText(values)));
        assertEquals("[ {date}: \"09\", {time}: \"09:30\" ]\n",
                Notation.toText(Notation.fromText("[{time}:09,{time}:\"09:30\"]")));
        assertEquals("{ x {date}: \"-001-12-31 23:30\" }\n",
                Notation.toText(Notation.fromText("{x {date}: \"0000-01-01T00:30+01\"}")));
        List<Notation.Warning> warnings = new ArrayList<>();
        List<?> shifted = assertInstanceOf(List.class, Notation.fromText(
                "[{datetime}:\"2026-03-15T02:00:01.125-0330\",{time}:\"14:30:05,250\","
                        + "{time}:\"01:02:03.000\",{date}:\"2026-03-15T12:30z\"]", Map.of(), warnings::add));
        assertEquals(new GbDateTime(LocalDateTime.of(2026, 3, 15, 5, 30, 1), Precision.SECOND, false), shifted.get(0));
        assertEquals(GbDateTime.time(LocalTime.of(14, 30, 5), Precision.SECOND), shifted.get(1));
        assertEquals(GbDateTime.time(LocalTime.of(1, 2, 3), Precision.SECOND), shifted.get(2));
        assertEquals(new GbDateTime(LocalDateTime.of(2026, 3, 15, 12, 30), Precision.MINUTE, false), shifted.get(3));
        assertEquals(List.of(2123, 2123), warnings.stream().map(Notation.Warning::code).toList());
        assertTrue(warnings.get(0).message().endsWith("it was dropped"));
    }

    @Test
    void v5ExactMoneyDurationsAndPaths() {
        // tests/notation_test.bas:104-106, 160-179; stdlib/notation.bas:672-735
        Map<?, ?> values = assertInstanceOf(Map.class, Notation.fromText("{sub {USD}:\"  +3459e-3\\t\","
                + " y {JPY}:500, k {KWD}:\"12.3456789\", d {duration}:\"2 days -3 hours 15 minutes 1\","
                + " f {file}:\"absent/../name\", p {dir}:\"\", z {duration}:\"\"}"));
        assertEquals(Money.of("USD", "3.459"), values.get("sub"));
        assertEquals(Money.of("JPY", "500"), values.get("y"));
        assertEquals(Money.of("KWD", "12.3456789"), values.get("k"));
        assertEquals(new GbDuration(0, 0, 0, 1, 21, 15, 0), values.get("d"));
        assertEquals(new Notation.FileRef("absent/../name"), values.get("f"));
        assertEquals(new Notation.DirRef(""), values.get("p"));
        assertEquals(new GbDuration(0, 0, 0, 0, 0, 0, 0), values.get("z"));
        assertEquals(values, Notation.fromText(Notation.toText(values)));
        assertEquals(List.of(new GbDuration(0, 0, 0, 0, 12, 0, 0),
                        new GbDuration(0, 0, 0, 0, 0, -1, -1)),
                Notation.fromText("{duration}: [\"0.5 days\", \"-61 seconds\"]"));
        assertEquals("{duration}: [ \"1 month\" ]\n",
                Notation.toText(List.of(new GbDuration(0, 1, 0, 0, 0, 0, 0))));
        Money min = new Money(Money.Unit.iso("USD"), Long.MIN_VALUE);
        assertEquals(List.of(min), Notation.fromText(Notation.toText(List.of(min))));
        assertEquals(new BigDecimal("1.000000"), assertInstanceOf(Money.class,
                assertInstanceOf(List.class, Notation.fromText("{USD}: [\"1\\u{0}ignored\"]")).get(0)).amount());
    }

    @Test
    void v6StructuralAndLexicalDiagnostics() {
        // stdlib/notation.bas:523-591, 629-644, 766-917
        failure(" ' only comment", "notation: the document is empty; the root must be a record or an array");
        failure(42, "byte_count: argument must be a string");
        failure("  5", "notation: the document root must be a record or an array, at line 1, column 3");
        failure("{date}: 2026", "notation: the document root must be a record or an array");
        failure("{date}: {}", "notation: the document root must be a record or an array");
        failure("{a: 1, }", "notation: a trailing comma before '}' at line 1, column 6");
        failure("[1, ]", "notation: a trailing comma before ']' at line 1, column 3");
        failure("{a {123}: 1}", "notation: expected a type tag at line 1, column 4");
        failure("{a {USD: 1}", "notation: expected '}' at line 1, column 8");
        failure("{a}", "notation: expected ':' at line 1, column 4");
        failure("{a: 1", "notation: expected ',' or '}' at line 1, column 6");
        failure("{a: [1 2]}", "notation: expected ',' or ']' at line 1, column 8");
        failure("{a:1}\n trailing", "notation: trailing content at line 2, column 2");
        failure("{date}: [] []", "notation: trailing content at line 1, column 12");
        failure("{[}", "notation: expected a field name at line 1, column 2");
        failure("[,]", "notation: expected a value at line 1, column 2");
        failure("{a: nope}", "number conversion failed: invalid numeric string");
        failure("{x: 1} \"\\q\"", "notation: unknown escape at line 1, column 8");
        failure("[\"\\", "notation: unterminated escape at line 1, column 2");
        failure("[\"no", "notation: unterminated string at line 1, column 2");
        failure("[\"\\u?\"]", "notation: \\u must be followed by { at line 1, column 2");
        failure("[\"\\u{1\"]", "notation: unterminated \\u{...} at line 1, column 2");
        failure("[\"\\u{}\"]", "number conversion failed: invalid numeric string");
        failure("[\"\\u{A.B}\"]", "chr: code must be an integer");
        failure("[\"\\u{110000}\"]", "chr: codepoint must be between 0 and 0x10FFFF");
        failure("[\"\\u{D800}\"]", "chr: surrogate codepoints (0xD800..0xDFFF) are not valid");
    }

    @Test
    void v6ModifierDiagnosticsKeepTheValuePosition() {
        // stdlib/notation.bas:648-735; tests/notation_test.bas:245-250, 295-298
        failure("{\n  a: 1,\n  b {nosuch}: \"2\"\n}", "notation: unknown type tag 'nosuch' at line 3, column 15");
        failure("{x {date}: \"not-a-date\"}", "notation: date modifier expects an ISO-like date string at line 1, column 12");
        failure("{x {date}: \"2026-02-29\"}", "notation: `2026-02-29` is not a real date -- "
                + "2026 was not a leap year, so February 2026 has 28 days at line 1, column 12");
        failure("{x {time}: \"09:60\"}", "notation: `09:60` is not a real time -- a minute is 0 to 59, not 60 at line 1, column 12");
        failure("{x {datetime}: \"2026-04-31\"}", "notation: `2026-04-31` is not a real date-time -- April 2026 has 30 days at line 1, column 16");
        failure("{x {dir}: \"a\\u{0}b\"}", "notation: dir modifier: a path cannot contain an interior NUL byte at line 1, column 11");
        failure("{x {duration}: \"1.25 seconds\"}", "notation: that duration would be 1.25 seconds,"
                + " and a duration holds whole seconds; round the seconds first, such as (1 second) * round(n) at line 1, column 16");
        failure("{x {duration}: \"1 month\"}", "notation: unknown duration unit 'month' at line 1, column 16");
        failure("{x {duration}: \"2  days\"}", "notation: unknown duration unit '' at line 1, column 16");
        failure("{x {duration}: \"abc days\"}", "notation: number conversion failed: invalid numeric string at line 1, column 16");
        failure("{x {ZWD}: 1}", "notation: money.of: ZWD is not a known currency at line 1, column 11");
        failure("{x {USD}: 1e-7}", "notation: money text has more decimal places than the currency can store at line 1, column 11");
        failure("{x {USD}: \"9223372036854.775808\"}", "notation: money value is out of range at line 1, column 11");
        failure("{x {USD}: \".\"}", "notation: money text is not a number at line 1, column 11");
        failure("{x {USD}: \"1.2.3\"}", "notation: money text has more than one decimal point at line 1, column 11");
        failure("{x {USD}: \"1e+\"}", "notation: money text has a malformed exponent at line 1, column 11");
        failure("{x {USD}: \"12x\"}", "notation: money text has trailing characters at line 1, column 11");
    }

    @Test
    void v7WrapBoundaryTiesKeysAndTryOutcome() {
        // stdlib/notation.bas:295-325, 375-380, 418-423, 844-857, 908-917
        String text = "😀".repeat(66);
        assertEquals("[ \"" + text + "\" ]\n", Notation.toText(List.of(text)));
        assertEquals("[\n  \"" + text + "x\"\n]\n", Notation.toText(List.of(text + "x")));
        assertEquals("{ k: \"" + "a".repeat(63) + "\" }\n", Notation.toText(Map.of("k", "a".repeat(63))));
        assertEquals("{\n  k: \"" + "a".repeat(64) + "\"\n}\n", Notation.toText(Map.of("k", "a".repeat(64))));
        Money jpy = Money.of("JPY", "1"), usd = Money.of("USD", "2");
        assertEquals("{JPY}: [ \"1\", {USD}: \"2\", {USD}: \"2\", \"1\" ]\n",
                Notation.toText(List.of(jpy, usd, usd, jpy)));
        assertEquals("[ {JPY}: \"1\", {USD}: \"2\" ]\n", Notation.toText(List.of(jpy, usd)));
        var good = Notation.tryFromText("{ 1: false, a: true, \"1\": true, A: nothing }");
        assertEquals(List.of("ok", "value", "message"), List.copyOf(good.keySet()));
        assertEquals(true, good.get("ok"));
        assertEquals("", good.get("message"));
        Map<?, ?> result = assertInstanceOf(Map.class, good.get("value"));
        assertEquals(List.of("1", "a", "A"), List.copyOf(result.keySet()));
        assertEquals(Map.of("1", true, "a", true, "A", NOTHING), result);
        assertEquals("{ \"1\": true, a: true, A: nothing }\n", Notation.toText(result));
    }

    @Test
    void v7SourceCurrencyTableAndSuppliedRegistration() throws IOException {
        var entries = Pattern.compile("\\{ \"([A-Z]{3})\",\\s*[0-9]+, ([0-9]) \\}")
                .matcher(Files.readString(repo().resolve("src/currency_table.h")));
        int count = 0;
        while (entries.find()) {
            String code = entries.group(1);
            int digits = Integer.parseInt(entries.group(2));
            Money money = new Money(new Money.Unit(code, digits), 1);
            assertEquals(List.of(money), Notation.fromText(Notation.toText(List.of(money))), code);
            count++;
        }
        assertEquals(178, count);
        Money.Unit custom = new Money.Unit("ABC", 5);
        Map<String, Notation.RegisteredCurrency> currencies = Map.of("ABC", new Notation.RegisteredCurrency(custom, false));
        assertEquals(List.of(Money.of(custom, ".123456789")),
                Notation.fromText("{ABC}: [.123456789]", currencies, warning -> { throw new AssertionError(warning); }));
        Map<String, Notation.RegisteredCurrency> retired = Map.of("ABC", new Notation.RegisteredCurrency(custom, true));
        assertEquals("notation: money.of: ABC is historical; new values are refused at line 1, column 9",
                Notation.tryFromText("{ABC}: [1]", retired, warning -> { throw new AssertionError(warning); }).get("message"));
    }

    private static Path repo() {
        return Path.of(System.getProperty("gbasic.repo.root"));
    }

    private static void number(Object value, GbNumber.Kind kind, String text) {
        GbNumber number = assertInstanceOf(GbNumber.class, value);
        assertEquals(kind, number.kind());
        assertEquals(text, number.toString());
    }

    private static void failure(Object input, String message) {
        assertEquals(message, assertThrows(IllegalArgumentException.class, () -> Notation.fromText(input)).getMessage());
        assertEquals(Map.of("ok", false, "value", NOTHING, "message", message), Notation.tryFromText(input));
    }
}
