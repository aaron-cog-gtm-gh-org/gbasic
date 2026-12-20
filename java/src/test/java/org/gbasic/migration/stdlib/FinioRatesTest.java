package org.gbasic.migration.stdlib;

import org.gbasic.migration.runtime.GbCalendar;
import org.gbasic.migration.runtime.GbDurations;
import org.gbasic.migration.runtime.GbError;
import org.gbasic.migration.runtime.GbPrint;
import org.gbasic.migration.runtime.GoldenTestSupport;
import org.gbasic.migration.runtime.Money;
import org.gbasic.migration.runtime.MoneyExchange;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.gbasic.migration.runtime.GbPrint.Missing.NOTHING;
import static org.gbasic.migration.runtime.GbPrint.Missing.UNKNOWN;
import static org.gbasic.migration.runtime.GbValues.record;
import static org.gbasic.migration.stdlib.FinioRates.*;
import static org.junit.jupiter.api.Assertions.*;

class FinioRatesTest {
    private static final String REPLAY = "tests/finio_rates/replay";
    private static final String JAN9 = "2026-01-09";
    private static final Clock CLOCK = Clock.fixed(Instant.parse("2026-01-09T12:34:56Z"), ZoneOffset.UTC);

    @Test
    void r01ToR05NativeGolden() throws IOException {
        var root = Path.of(System.getProperty("gbasic.repo.root"));
        var replay = offline(root.resolve(REPLAY));
        var warnings = new ArrayList<String>();
        GoldenTestSupport.assertStdoutAgainst(root.resolve("java/src/test/resources/finio-rates.stdout"), args -> {
            GbPrint.print(sourceIds());
            GbPrint.print(defaultOptions());
            GbPrint.print(defaultFxOptions());
            var n = fetch("nyfed_sofr", replay, CLOCK, (uri, timeout) -> fail("replay used HTTP"), warnings::add);
            var t = fetch("treasury_avg_interest", replay);
            GbPrint.print(latest(n));
            GbPrint.print(latest(t));
            GbPrint.print(revisions(n));
            var fx = fetch("ecb_fx", replay);
            GbPrint.print(rows(fx).size());
            GbPrint.print(fxOn(fx, "EUR", "USD", JAN9));
            GbPrint.print(fxOn(fx, "USD", "EUR", JAN9));
            GbPrint.print(fxOn(fx, "USD", "GBP", "2025-12-27"));
            GbPrint.print(fxOn(fx, "EUR", "BGN", JAN9));
            var money = new MoneyExchange();
            GbPrint.print(loadFx(fx, List.of(pair("USD", "GBP"), pair("EUR", "BGN"), pair("EUR", "USD")), money));
            assertEquals("0.7453186738", money.rateOn("USD", "GBP", GbCalendar.parseDate(JAN9)).rate());
            assertEquals("74.53", money.convert(Money.of("USD", "100"), "GBP", GbCalendar.parseDate(JAN9)).toString());
            assertEquals("74.53", money.convert(Money.of("USD", "100"), "GBP", GbCalendar.parseDate("2026-06-01")).toString());
            assertSame(UNKNOWN, fxOn(fx, "USD", "GBP", "2026-06-01"));
        });
        assertEquals(List.of(), warnings);
    }

    @Test
    void r01OptionsSourceAndTransportErrors() {
        assertTrue(sources().stream().allMatch(feed -> feed.get("keyless").equals(true)));
        assertEquals("European Central Bank", source("ecb_fx").get("publisher"));
        assertEquals(Map.of("offline_dir", "fixture"), offline("fixture"));
        error(2000, 113, 5, "finio_rates: unknown source 'FRED' (known: nyfed_sofr, nyfed_effr, nyfed_obfr, treasury_avg_interest, ecb_fx)",
                () -> source("FRED"));
        error(2000, 138, 13, "finio_rates: unknown option 'extra' (known: limit, offline_dir, timeout, from, to)",
                () -> fetch("FRED", record("limit", 5, "extra", 1)));
        error(2000, 133, 9, "finio_rates: options must be a record", () -> fetch("FRED", 1));
        String missing = Path.of(System.getProperty("gbasic.repo.root"), REPLAY).toString();
        error(2000, 158, 13, "finio_rates: no recorded response for nyfed_obfr (expected " + missing + "/nyfed_obfr.json)",
                () -> fetch("nyfed_obfr", offline(missing)));
        error(2000, 166, 9, "finio_rates: https://markets.newyorkfed.org/api/rates/unsecured/effr/last/13.json answered 503",
                () -> fetch("nyfed_effr", record("limit", 13, "timeout", GbDurations.literal("2 seconds")), CLOCK,
                        (uri, t) -> {
                            assertEquals("/api/rates/unsecured/effr/last/13.json", uri.getPath());
                            assertEquals(Duration.ofSeconds(2), t);
                            return new Response(503, "");
                        }, ignored -> fail("unexpected warning")));
        error(3001, 164, 5, "webclient: the request's timeout must be more than 0",
                () -> fetch("nyfed_sofr", record("timeout", 0), CLOCK, (uri, t) -> fail("called transport"), ignored -> {}));
    }

    @Test
    void r02JsonMissingRevisionMalformedAndExactRates() {
        var fed = simulate("nyfed_sofr", NOTHING, """
                {"refRates":[
                  {"effectiveDate":"2026-01-09","percentRate":1e-6,"revisionIndicator":null},
                  {"effectiveDate":"2026-01-08","percentRate":null,"revisionIndicator":"  "},
                  {"effectiveDate":"2026-01-09","percentRate":9007199254740993.123456789},
                  {"effectiveDate":"2026-01-07"}
                ]}
                """);
        var rows = rows(fed);
        assertEquals("1e-06", rows.get(0).get("rate"));
        assertEquals(new GbPrint.ExactDecimal(new BigDecimal("0.000001"), "1e-06"), rows.get(0).get("value"));
        assertEquals(true, rows.get(0).get("revised"));
        assertSame(UNKNOWN, rows.get(1).get("value"));
        assertEquals(false, rows.get(1).get("revised"));
        assertEquals("9007199254740993.123456789", rows.get(2).get("rate"));
        assertSame(UNKNOWN, rows.get(2).get("revised"));
        assertSame(UNKNOWN, rows.get(3).get("rate"));
        assertEquals(List.of(rows.get(0)), revisions(fed));
        assertSame(rows.get(0), latest(fed));
        assertSame(rows.get(1), onDate(fed, "2026-01-08"));
        assertSame(UNKNOWN, onDate(fed, "2025-12-31"));
        assertEquals(GbCalendar.parseDateTime("2026-01-09 12:34:56"), fed.get("fetched_at"));
        var treasury = simulate("treasury_avg_interest", NOTHING, """
                {"data":[
                  {"record_date":"2026-01-09","security_desc":"A","avg_interest_rate_amt":" 3.490 "},
                  {"record_date":"2026-01-08","security_desc":"B","avg_interest_rate_amt":""},
                  {"record_date":"2026-01-07","security_desc":"C"}
                ]}
                """);
        assertEquals("3.490", rows(treasury).get(0).get("rate"));
        assertEquals("3.49", GbPrint.format(rows(treasury).get(0).get("value")));
        assertSame(UNKNOWN, rows(treasury).get(1).get("rate"));
        assertSame(UNKNOWN, rows(treasury).get(2).get("rate"));
        error(1003, 275, 17, "number conversion failed: invalid numeric string",
                () -> simulate("treasury_avg_interest", NOTHING, """
                        {"data":[{"record_date":"2026-01-09","security_desc":"A","avg_interest_rate_amt":"no"}]}
                        """));
        var malformed = simulate("nyfed_effr", NOTHING, "x");
        assertEquals(false, malformed.get("ok"));
        assertEquals(List.of(), rows(malformed));
        assertEquals("the publisher's response was not JSON: expected value at byte 0", malformed.get("message"));
        var warnings = new ArrayList<String>();
        var bom = fetch("nyfed_effr", NOTHING, CLOCK, (uri, timeout) -> new Response(200, "\uFEFF{}"), warnings::add);
        assertEquals(true, bom.get("ok"));
        assertEquals(List.of(), rows(bom));
        assertEquals(List.of("warning: try_decode: the text begins with a UTF-8 byte-order mark (EF BB BF, written by Windows tools "
                + "before the first character); it was skipped at stdlib/finio_rates.bas:199:5 [2132]"), warnings);
        error(1003, 231, 5, "for in expects an array, a file, an sql block or a csv source",
                () -> simulate("nyfed_obfr", NOTHING, "{\"refRates\":null}"));
        for (String id : List.of("nyfed_sofr", "treasury_avg_interest")) {
            var empty = simulate(id, NOTHING, "{}");
            assertEquals(List.of(), rows(empty));
            assertSame(UNKNOWN, latest(empty));
            assertEquals(List.of(), revisions(empty));
        }
    }

    @Test
    void r03CsvWindowRowsAndDiagnostics() {
        var warnings = new ArrayList<String>();
        String csv = """
                 CURRENCY,OBS_VALUE,OBS_COM,TIME_PERIOD,CURRENCY_DENOM,NOTES,
                USD,1.2350,,2026-01-09,EUR,"line one
                two",
                RUB,19,Indicative rate,2026-01-09,EUR,,
                RUB,20,Indicative rate,2026-01-09,EUR,,
                JPY,  ,,2026-01-09,EUR,,
                GBP,0.91,,2026-01-09,EUR,,
                """;
        csv = " " + csv.stripLeading();
        String body = csv;
        var result = fetch("ecb_fx", record("limit", 3), CLOCK, (uri, timeout) -> {
            assertEquals("startPeriod=2026-01-06&endPeriod=2026-01-09&format=csvdata", uri.getRawQuery());
            return new Response(200, body);
        }, warnings::add);
        assertEquals(GbCalendar.parseDate("2026-01-06"), result.get("from"));
        assertEquals(GbCalendar.parseDate(JAN9), result.get("to"));
        assertEquals(List.of("RUB"), result.get("excluded"));
        assertEquals(List.of("1.2350", "0.91"), rows(result).stream().map(r -> r.get("rate")).toList());
        assertEquals(Map.of("kind", "delimited", "row", 7, "column", "OBS_VALUE"), rows(result).get(1).get("location"));
        assertEquals(List.of("warning: csv.parse: the header on line 1 had spaces around names, which were trimmed; "
                + "and it ends with 1 unnamed column (a delimiter ending the line); it is dropped, and a record with something "
                + "there is refused at stdlib/finio_rates.bas:351:5 [2133]"), warnings);
        var missing = simulate("ecb_fx", record("from", "2025-12-01", "to", JAN9), "OTHER\nfoo\n\"not read");
        assertEquals(false, missing.get("ok"));
        assertEquals("the publisher's response has no CURRENCY and OBS_VALUE columns", missing.get("message"));
        assertEquals(List.of(), rows(simulate("ecb_fx", NOTHING, "OTHER\n")));
        assertEquals(List.of(), rows(simulate("ecb_fx", NOTHING, "")));
        error(5101, 351, 5, "csv.parse: the quote opened on line 2 is never closed",
                () -> simulate("ecb_fx", NOTHING, "CURRENCY,OBS_VALUE\n\"USD,1"));
        error(1003, 333, 22, "that duration would be 0.864 seconds, and a duration holds whole seconds; "
                + "round the seconds first, such as (1 second) * round(n)",
                () -> simulate("ecb_fx", record("limit", new BigDecimal("0.00001")), ""));
    }

    @Test
    void r04FxMissingIdentityStalenessAndDivisionRefusals() {
        var fx = fetch("ecb_fx", offline(Path.of(System.getProperty("gbasic.repo.root"), REPLAY)));
        assertEquals("1", ((Map<?, ?>) fxOn(fx, "GBP", "GBP", JAN9)).get("rate"));
        assertSame(UNKNOWN, fxOn(fx, "EUR", "USD", "2025-12-01"));
        assertSame(UNKNOWN, fxOn(fx, "EUR", "ZAR?", JAN9));
        assertEquals("1.9558", ((Map<?, ?>) fxOn(fx, "EUR", "BGN", JAN9,
                record("max_age", GbDurations.literal("9 days")))).get("rate"));
        assertEquals("157.636145", ((Map<?, ?>) fxOn(fx, "USD", "JPY", JAN9)).get("rate"));
        var small = (Map<?, ?>) fxOn(series(record("date", JAN9, "quote", "IDR", "rate", "19171", "value", 19171)),
                "IDR", "EUR", JAN9);
        assertEquals("5.216211987e-05", small.get("rate"));
        assertEquals(small.get("rate"), GbPrint.format(small.get("value")));
        var stale = fetch("ecb_fx", offline(Path.of(System.getProperty("gbasic.repo.root"), "tests/finio_rates/replay_lastn")));
        assertEquals(List.of("ARS", "DZD", "MAD", "TWD"), stale.get("excluded"));
        assertSame(UNKNOWN, fxOn(stale, "EUR", "RUB", "2026-11-03"));
        assertEquals("2022-03-01", ((Map<?, ?>) fxOn(stale, "EUR", "RUB", "2026-11-03",
                record("max_age", GbDurations.literal("5000 days")))).get("date"));
        error(1003, 425, 31, "division by zero",
                () -> fxOn(series(record("date", JAN9, "quote", "USD", "value", 0)), "USD", "EUR", JAN9));
        error(1003, 398, 16, "log10 of a non-positive number",
                () -> fxOn(series(record("date", JAN9, "quote", "USD", "value", -2)), "USD", "EUR", JAN9));
        error(1003, 469, 5, "date modifier expects an ISO-like date string", () -> fxOn(fx, "EUR", "USD", "not a date"));
        error(2000, 316, 13, "finio_rates: unknown fx option 'maxage' (known: max_age)",
                () -> fxOn(fx, "EUR", "USD", "", record("maxage", 5)));
        error(1003, 314, 5, "keys: argument must be a record", () -> fxOn(fx, "EUR", "USD", "", 1));
        error(1003, 484, 12, "duration comparison requires duration values",
                () -> fxOn(fx, "EUR", "USD", JAN9, record("max_age", 1)));
        assertSame(UNKNOWN, fxOn(series(), "USD", "USD", JAN9));
    }

    @Test
    void r05LoadSkipsMissingAndPartialRefusalsWithoutUndoingRates() {
        var fx = series(record("date", "2026-01-08", "quote", "USD", "rate", "2", "value", 2),
                record("date", JAN9, "quote", "USD", "rate", "0", "value", 0));
        var money = new MoneyExchange();
        var report = loadFx(fx, List.of(pair("EUR", "USD"), pair("USD", "USD"), pair("EUR", "GBP")), money);
        assertEquals(record("loaded", 0, "pairs", List.of(), "skipped", List.of(
                record("from", "EUR", "to", "USD", "why", "an exchange rate must be positive"),
                record("from", "USD", "to", "USD", "why", "a currency needs no rate against itself"),
                record("from", "EUR", "to", "GBP", "why", "the series carries no publication with both currencies"))), report);
        assertEquals("2", money.rateOn("EUR", "USD", GbCalendar.parseDate(JAN9)).rate());
        assertEquals(record("loaded", 0, "pairs", List.of(), "skipped", List.of()), loadFx(series(), List.of(), money));
    }

    private static Map<String, Object> simulate(String feed, Object options, String body) {
        return fetch(feed, options, CLOCK, (uri, timeout) -> new Response(200, body), msg -> fail(msg));
    }

    private static Map<String, Object> pair(String from, String to) { return record("from", from, "to", to); }

    private static Map<String, Object> series(Object... rows) { return record("base", "EUR", "observations", List.of(rows)); }

    @SuppressWarnings("unchecked")
    private static List<Map<String, Object>> rows(Map<String, Object> series) {
        return (List<Map<String, Object>>) series.get("observations");
    }

    private static void error(int code, int line, int column, String message, Executable action) {
        GbError error = assertThrows(GbError.class, action);
        assertEquals(code, error.code());
        assertEquals("stdlib/finio_rates.bas", error.source());
        assertEquals(line, error.line());
        assertEquals(column, error.column());
        assertEquals(message, error.getMessage());
        assertEquals(0, error.getStackTrace().length);
    }
}
