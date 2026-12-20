package org.gbasic.migration.stdlib;

import static org.gbasic.migration.runtime.GbPrint.Missing.UNKNOWN;
import static org.gbasic.migration.runtime.GoldenTestSupport.assertStdoutAgainst;
import static org.junit.jupiter.api.Assertions.*;

import java.io.IOException;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
import org.gbasic.migration.runtime.GbPrint;
import org.junit.jupiter.api.Test;

class MarketTest {
    @Test
    void blankSymbolDoesNotInvokeTransport() throws Exception {
        var handle = Market.withTransport(Market.stooq(), (h, req) -> {
            throw new AssertionError("a blank symbol must not reach the transport");
        });
        assertEquals("market.daily needs a non-empty symbol", Market.daily(handle, "  ", FROM, TO).message());
    }

    private static final Path ROOT = Path.of(System.getProperty("gbasic.repo.root"));
    private static final Path FIXTURES = ROOT.resolve("tests/market_fixtures");
    private static final LocalDate FROM = LocalDate.parse("2024-01-02");
    private static final LocalDate TO = LocalDate.parse("2024-01-08");

    @Test
    void v03_trackedFixtureProjectionGolden() throws Exception {
        Market.Result csv = Market.daily(Market.offline(Market.stooq(), FIXTURES), "AAPL", FROM, TO);
        Market.Result json = Market.daily(Market.offline(Market.tiingo("dummy-key"), FIXTURES), "MSFT", FROM, TO);
        assertTrue(csv.ok());
        assertFalse(csv.adjusted());
        assertTrue(json.ok());
        assertTrue(json.adjusted());
        assertStdoutAgainst(ROOT.resolve("java/src/test/resources/market-fixture-projection.out"), args -> {
            for (Market.Result result : List.of(csv, json)) {
                Map<?, ?> frame = (Map<?, ?>) result.frame();
                for (int i = 0; i < col(result, "date").size(); i++) {
                    int row = i;
                    System.out.println(String.join(" ", frame.values().stream()
                            .map(column -> GbPrint.format(((List<?>) column).get(row))).toList()));
                }
            }
        });
        assertSame(UNKNOWN, Market.closes(Market.offline(Market.stooq(), FIXTURES), "NOSUCH", FROM, TO));
        assertEquals(GbPrint.format(col(csv, "close")),
                GbPrint.format(Market.closes(Market.offline(Market.stooq(), FIXTURES), "AAPL", FROM, TO)));
    }

    @Test
    void v01_requestsStatusAndTransportPrecedence() throws Exception {
        Market.Handle original = Market.tiingo("dummy-key");
        AtomicInteger calls = new AtomicInteger();
        Market.Handle injected = Market.withTransport(Market.offline(Market.withTimeout(original, 7), FIXTURES), (h, req) -> {
            calls.incrementAndGet();
            assertEquals(7, h.timeout());
            assertEquals("MSFT", req.symbol());
            assertEquals("https://api.tiingo.com/tiingo/daily/msft/prices?startDate=2024-01-02&endDate=2024-01-08&token=dummy-key", req.url());
            assertFalse(h.toString().contains("dummy-key"));
            assertFalse(req.toString().contains("dummy-key"));
            return new Market.Response(403, "{}");
        });
        assertEquals(30, original.timeout());
        assertNull(original.offlineDir());
        assertNull(original.transport());
        assertFail(injected, "MSFT", "market: tiingo refused the request (HTTP 403) -- check the API key");
        assertFail(injected, 12, "market.daily needs a non-empty symbol");
        assertFail(injected, "  ", "market.daily needs a non-empty symbol");
        assertEquals("market.daily: from_date is after to_date", Market.daily(injected, "MSFT", TO, FROM).message());
        assertEquals(1, calls.get());

        for (int status : List.of(404, 401, 429, 503)) {
            Market.Handle stooq = Market.withTransport(Market.stooq(), (h, req) -> {
                assertEquals("https://stooq.com/q/d/l/?s=vow.de&d1=20240102&d2=20240108&i=d", req.url());
                assertEquals("VOW.DE", req.symbol());
                return new Market.Response(status, "");
            });
            String message = switch (status) {
                case 404 -> "market: no data for symbol 'VOW.DE' from stooq";
                case 401 -> "market: stooq refused the request (HTTP 401) -- check the API key";
                case 429 -> "market: stooq rate-limited this request (HTTP 429) -- wait, or use a provider with an API key";
                default -> "market: stooq returned status 503";
            };
            assertFail(stooq, "VOW.DE", message);
        }
    }

    @Test
    void v02_refusalsDoNotTurnIntoShortSeries() throws Exception {
        assertFail(Market.offline(Market.stooq(), FIXTURES), "LONG",
                "market: stooq sent CSV that does not read: line 3 has 7 fields where the header has 6");
        assertFail(Market.offline(Market.stooq(), FIXTURES), "EMPTY", "market: stooq returned no rows for 'EMPTY'");
        assertFail(body(Market.stooq(), "  <!DOCTYPE HTML><html>Verify your browser</html>"), "X",
                "market: stooq returned a web page rather than data (an anti-bot challenge that needs a real browser -- this provider is not usable from an HTTP client; use one with an API key)");
        assertFail(body(Market.stooq(), "<html>Access denied</html>"), "X",
                "market: stooq returned a web page rather than data (it may require an API key)");
        assertFail(body(Market.stooq(), "price\n\"never closes"), "X",
                "market: stooq sent CSV that does not read: csv.parse: the quote opened on line 2 is never closed");
        assertFail(body(Market.stooq(), "price\n7"), "X", "market: stooq rows carried no date column");
        for (String payload : List.of("{}", "[12,null]", "[{\"date\":]")) {
            assertFail(body(Market.tiingo("dummy-key"), payload), "X", "market: tiingo returned no rows for 'X'");
        }
    }

    @Test
    void v03_stableOrderAndUnknownCells() throws Exception {
        Market.Handle m = Market.withTransport(Market.stooq(), (h, req) -> {
            assertEquals("https://stooq.com/q/d/l/?s=x.us&d1=20240102&d2=20240108&i=d", req.url());
            return new Market.Response(200, "Date, Close, Open, Note\r\n\r\n"
                    + "2024-01-09,2,N/A,\"first, note\"\r\n"
                    + "2024-01-01,1,,\"escaped \"\"quote\"\"\"\r\n"
                    + "2024-01-09,3,null,last");
        });
        Market.Result r = Market.daily(m, "X", FROM, TO);
        assertTrue(r.ok());
        assertEquals(List.of("2024-01-01", "2024-01-09", "2024-01-09"),
                col(r, "date").stream().map(GbPrint::format).toList());
        assertEquals("[1,2,3]", GbPrint.format(col(r, "close")));
        assertEquals(List.of(UNKNOWN, UNKNOWN, UNKNOWN), col(r, "open"));
    }

    @Test
    void v04_adjustedPresenceBeatsRawAndSkipsNonRecords() throws Exception {
        Market.Result r = Market.daily(body(Market.tiingo("dummy-key"), """
                [123, true, {"ignored":"record without date"},
                 {"DATE":"2024-01-03T00:00:00.000Z","open":2,"AdJcLoSe":null,"close":99,
                  "adjHigh":"2.5","high":20,"adjLow":false,"low":4,"adjVolume":12345}]
                """), "X", FROM, TO);
        assertTrue(r.ok());
        assertTrue(r.adjusted());
        assertEquals("[2]", GbPrint.format(col(r, "open")));
        assertEquals("[2.5]", GbPrint.format(col(r, "high")));
        assertEquals(List.of(UNKNOWN), col(r, "low"));
        assertEquals(List.of(UNKNOWN), col(r, "close"));
        assertEquals("[12345]", GbPrint.format(col(r, "volume")));
    }

    private static Market.Handle body(Market.Handle handle, String body) {
        return Market.withTransport(handle, (h, req) -> new Market.Response(200, body));
    }

    private static void assertFail(Market.Handle handle, Object symbol, String expected)
            throws IOException, InterruptedException {
        assertEquals(new Market.Result(false, UNKNOWN, false, expected), Market.daily(handle, symbol, FROM, TO));
    }

    private static List<?> col(Market.Result result, String name) {
        return (List<?>) ((Map<?, ?>) result.frame()).get(name);
    }
}
