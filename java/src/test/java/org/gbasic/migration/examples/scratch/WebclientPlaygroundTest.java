package org.gbasic.migration.examples.scratch;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import org.gbasic.migration.runtime.GbError;
import org.gbasic.migration.runtime.GbPrint;
import org.gbasic.migration.runtime.GbValues;
import org.gbasic.migration.runtime.GbWebClient;
import org.gbasic.migration.runtime.GoldenTestSupport;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/**
 * webclient_playground.bas talks to https://httpbin.org, whose bodies vary by
 * client. Its baseline was captured from ./gbasic against
 * src/test/resources/fixtures/webclient_playground/server.py; this test serves
 * the same fixture bodies over a local HttpServer and drives the real
 * JDK adapter.
 */
class WebclientPlaygroundTest {
    private static final Path FIXTURES = Path.of("src/test/resources/fixtures/webclient_playground");
    private HttpServer server;
    private String base;
    private final List<String> seen = new ArrayList<>();

    @BeforeEach
    void start() throws IOException {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/", this::handle);
        server.start();
        base = "http://127.0.0.1:" + server.getAddress().getPort();
    }

    @AfterEach
    void stop() {
        server.stop(0);
    }

    private void handle(HttpExchange ex) throws IOException {
        String path = ex.getRequestURI().toString();
        String body = new String(ex.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
        seen.add(ex.getRequestMethod() + " " + path + " ua=" + ex.getRequestHeaders().getFirst("User-Agent")
                + " ct=" + ex.getRequestHeaders().getFirst("Content-Type"));
        String out;
        String type = "application/json";
        int status = 200;
        if (ex.getRequestMethod().equals("GET") && path.startsWith("/get")) {
            out = Files.readString(FIXTURES.resolve("get.json"));
        } else if (path.equals("/post")) {
            out = Files.readString(FIXTURES.resolve("post.json"));
        } else if (path.equals("/anything")) {
            out = "{\"headers\":{\"X-Demo\":\"" + ex.getRequestHeaders().getFirst("X-Demo") + "\"},\"json\":" + body + "}";
        } else if (path.equals("/notjson")) {
            out = "{oops";
        } else if (path.equals("/empty")) {
            out = "";
        } else {
            out = "";
            type = "text/html; charset=utf-8";
            status = 404;
        }
        byte[] data = out.getBytes(StandardCharsets.UTF_8);
        ex.getResponseHeaders().add("Content-Type", type);
        ex.sendResponseHeaders(status, data.length == 0 ? -1 : data.length);
        try (OutputStream os = ex.getResponseBody()) {
            os.write(data);
        }
    }

    @Test
    void timeoutBudgetIsSharedByAllRedirects() {
        server.createContext("/redirect/", ex -> {
            try (ex) {
                int step = Integer.parseInt(ex.getRequestURI().getPath().substring("/redirect/".length()));
                delayResponse();
                if (step < 3) {
                    ex.getResponseHeaders().set("Location", "/redirect/" + (step + 1));
                }
                ex.sendResponseHeaders(step < 3 ? 302 : 200, -1);
            }
        });
        var client = GbWebClient.jdk();
        String url = base + "/redirect/0";
        var control = client.request(Map.of("url", url, "timeout", 3));
        assertEquals("200", control.status().toString());
        assertEquals("OK", control.reason());
        assertEquals("webclient request failed: Timeout was reached",
                assertThrows(GbError.class, () -> client.request(Map.of("url", url, "timeout", 0.60))).getMessage());
    }

    @ParameterizedTest
    @ValueSource(strings = {"GET", "PATCH"})
    void timeoutBudgetIncludesTheEntireResponseBody(String method) {
        server.createContext("/slow-body", ex -> {
            try (ex) {
                ex.sendResponseHeaders(200, 4);
                var body = ex.getResponseBody();
                for (int i = 0; i < 4; i++) {
                    delayResponse();
                    body.write('x');
                    body.flush();
                }
            }
        });
        var client = GbWebClient.jdk();
        String url = base + "/slow-body";
        assertEquals("xxxx", client.request(Map.of("url", url, "method", method, "timeout", 3)).body());
        assertEquals("webclient request failed: Timeout was reached",
                assertThrows(GbError.class,
                        () -> client.request(Map.of("url", url, "method", method, "timeout", 0.60))).getMessage());
    }

    private static void delayResponse() throws IOException {
        try {
            Thread.sleep(250);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IOException(e);
        }
    }

    @Test
    void wpV01FixtureBaselineOverTheJdkClient(@TempDir Path scratch) throws Exception {
        Path baseline = Path.of("src/test/resources/baselines/scratch/webclient_playground.fixture.out");
        Path expected = scratch.resolve("http-1.1-stdout");
        Files.writeString(expected, Files.readString(baseline).replace("Status: 200 \n", "Status: 200 OK\n"));
        GoldenTestSupport.assertStdoutAgainst(expected,
                a -> WebclientPlayground.run(base, GbWebClient.jdk()));
        assertEquals(4, seen.size());
        assertTrue(seen.get(0).startsWith("GET /get?language=gbasic ua=gBASIC/1.0.0-rc1 webclient"));
        assertTrue(seen.get(1).endsWith("ct=application/x-www-form-urlencoded"));
        assertTrue(seen.get(2).endsWith("ct=application/json"));
    }

    @Test
    void wpR02JsonAndJsonError() {
        GbWebClient client = GbWebClient.jdk();
        GbWebClient.Response bad = client.get(base + "/notjson");
        assertEquals(GbPrint.Missing.UNKNOWN, bad.json());
        assertEquals("expected string at byte 1", bad.jsonError());
        assertEquals("the body is empty", client.get(base + "/empty").jsonError());
        GbWebClient.Response missing = client.get(base + "/status/404");
        assertEquals("404", missing.status().toString());
        assertEquals("Not Found", missing.reason());
        assertEquals(null, missing.jsonError());
        assertEquals(GbPrint.Missing.UNKNOWN, missing.header("x-none"));
        assertEquals("application/json", client.get(base + "/get").header("content-type"));
    }

    @Test
    void wpR03RequestValidationInTheSourceOrder() {
        GbWebClient client = new GbWebClient(r -> {
            throw new IOException("Could not resolve host: nowhere");
        });
        assertRaises("webclient URL must not be empty", () -> client.get(""));
        assertRaises("webclient URL must use http:// or https://", () -> client.get("ftp://x"));
        assertRaises("webclient URL is malformed", () -> client.get("http:///x"));
        assertRaises("webclient URL is malformed", () -> client.post("http://a b", ""));
        assertRaises("unknown webclient request field: verb", () -> client.request(GbValues.record("verb", "GET")));
        assertRaises("webclient.request requires a url field", () -> client.request(GbValues.record()));
        assertRaises("webclient request url must be a string", () -> client.request(GbValues.record("url", GbValues.num(1))));
        assertRaises("webclient request method must be a string",
                () -> client.request(GbValues.record("url", "http://x", "method", GbValues.num(1))));
        assertRaises("webclient request method is invalid",
                () -> client.request(GbValues.record("url", "http://x", "method", "GE T")));
        assertRaises("webclient request headers must be a record",
                () -> client.request(GbValues.record("url", "http://x", "headers", "h")));
        assertRaises("webclient request header name is invalid",
                () -> client.request(GbValues.record("url", "http://x", "headers", Map.of("a b", "v"))));
        assertRaises("webclient request header values must be strings",
                () -> client.request(GbValues.record("url", "http://x", "headers", Map.of("a", 1))));
        assertRaises("webclient request header value is invalid",
                () -> client.request(GbValues.record("url", "http://x", "headers", Map.of("a", "v\r\nx: y"))));
        assertRaises("webclient request body must be a string",
                () -> client.request(GbValues.record("url", "http://x", "body", true)));
        assertRaises("webclient: the request's timeout must be more than 0",
                () -> client.request(GbValues.record("url", "http://x", "timeout", GbValues.num(0))));
        assertRaises("webclient: the request's timeout is a number of seconds or a duration",
                () -> client.request(GbValues.record("url", "http://x", "timeout", "1")));
        assertRaises("webclient request follow must be true or false",
                () -> client.request(GbValues.record("url", "http://x", "follow", "no")));
        assertRaises("webclient request failed: Could not resolve host: nowhere",
                () -> client.request(GbValues.record("url", "http://nowhere", "method", "get", "follow", false,
                        "timeout", GbValues.number("2.5"))));
    }

    @Test
    void wpR04CustomMethodIsUpperCasedAndSent() {
        List<GbWebClient.Request> sent = new ArrayList<>();
        GbWebClient client = new GbWebClient(r -> {
            sent.add(r);
            return new GbWebClient.Exchange(201, "Created",
                    List.of(Map.entry("X-A", " 1 "), Map.entry("x-a", "2")), "[1]".getBytes(StandardCharsets.UTF_8));
        });
        GbWebClient.Response r = client.request(GbValues.record("url", "http://x", "method", "patch", "body", "b"));
        assertEquals("PATCH", sent.get(0).method());
        assertEquals("b", sent.get(0).body());
        assertEquals("2", r.headers().get("x-a"));
        assertEquals("Created", r.reason());
        assertEquals("[1]", GbPrint.format(r.json()));
        GbWebClient.Response put = GbWebClient.jdk().request(GbValues.record("url", base + "/anything", "method", "PUT",
                "body", "{\"name\":\"x\"}", "headers", Map.of("X-Demo", "d", "User-Agent", "mine")));
        assertEquals("200", put.status().toString());
        assertEquals("{\"headers\":{\"X-Demo\":\"d\"},\"json\":{\"name\":\"x\"}}", GbPrint.format(put.json()));
        assertTrue(seen.get(seen.size() - 1).startsWith("PUT /anything ua=mine ct=application/x-www-form-urlencoded"));
    }

    @Test
    void wpR05RecordAccess() {
        assertRaises("field access expects a record", () -> WebclientPlayground.field("s", "a"));
        assertRaises("unknown record field: a", () -> WebclientPlayground.field(Map.of(), "a"));
        assertRaises("field access expects a record", () -> WebclientPlayground.index("s", "a"));
        assertEquals(GbPrint.Missing.UNKNOWN, WebclientPlayground.index(Map.of(), "a"));
    }

    private static void assertRaises(String message, Runnable body) {
        assertEquals(message, assertThrows(GbError.class, body::run).getMessage());
    }
}
