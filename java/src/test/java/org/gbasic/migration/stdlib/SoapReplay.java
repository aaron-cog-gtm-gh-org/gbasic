package org.gbasic.migration.stdlib;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.gbasic.migration.runtime.GbCodec;
import org.gbasic.migration.runtime.GbWebClient;

/**
 * The native soap library's recorded HTTP exchanges with tests/soap/service.py
 * (fixtures/soap/exchanges.jsonl, written by capture.py), answered again. A
 * request must be byte-identical to one the native library sent (method,
 * path, body, content type, SOAPAction), except on the paths named loose,
 * whose requests hold a fresh nonce or a signature of a key made per run.
 */
final class SoapReplay implements GbWebClient.Transport {
    static final String BASE = "http://127.0.0.1:18080";
    static final Path FIXTURES = Path.of("src/test/resources/fixtures/soap");
    static final Path ROOT = Path.of("..");

    private final Map<String, List<Map<String, Object>>> exact = new HashMap<>();
    private final Map<String, Integer> used = new HashMap<>();
    private final Map<String, Map<String, Object>> byPath = new HashMap<>();
    private final Set<String> loose;
    final Map<String, GbWebClient.Request> last = new LinkedHashMap<>();
    final List<String> warnings = new ArrayList<>();

    @SuppressWarnings("unchecked")
    SoapReplay(Set<String> loose) throws IOException {
        this.loose = loose;
        for (String line : Files.readAllLines(FIXTURES.resolve("exchanges.jsonl"), StandardCharsets.UTF_8)) {
            if (line.isBlank()) {
                continue;
            }
            Map<String, Object> e = (Map<String, Object>) GbCodec.decodeJson(line.replace("{{PORT}}", "18080")).value();
            String key = e.get("method") + " " + e.get("path") + "\n" + e.get("body");
            exact.computeIfAbsent(key, k -> new ArrayList<>()).add(e);
            byPath.putIfAbsent(e.get("method") + " " + e.get("path"), e);
        }
    }

    static Clock clock() throws IOException {
        return Clock.fixed(Instant.parse(Files.readString(FIXTURES.resolve("clock.txt")).strip()), ZoneOffset.UTC);
    }

    Soap soap() throws IOException {
        return new Soap(new GbWebClient(this), clock(), ROOT, warnings::add);
    }

    String lastWarning() {
        return warnings.isEmpty() ? null : warnings.get(warnings.size() - 1);
    }

    String sentBody(String path) {
        GbWebClient.Request r = last.get(path);
        if (r == null) {
            throw new AssertionError("nothing was sent to " + path);
        }
        return r.body();
    }

    static String header(GbWebClient.Request r, String name) {
        for (Map.Entry<String, String> h : r.headers().entrySet()) {
            if (h.getKey().equalsIgnoreCase(name)) {
                return h.getValue();
            }
        }
        return null;
    }

    @Override
    @SuppressWarnings("unchecked")
    public GbWebClient.Exchange send(GbWebClient.Request request) {
        if (!request.url().startsWith(BASE)) {
            throw new AssertionError("a request outside the replay: " + request.url());
        }
        String path = request.url().substring(BASE.length());
        String body = request.body() == null ? "" : request.body();
        last.put(path, request);
        String key = request.method() + " " + path + "\n" + body;
        Map<String, Object> e;
        List<Map<String, Object>> hits = exact.get(key);
        if (hits != null) {
            int i = used.merge(key, 1, Integer::sum) - 1;
            e = hits.get(Math.min(i, hits.size() - 1));
            Map<String, Object> h = (Map<String, Object>) e.get("headers");
            if (request.method().equals("POST")) {
                assertHeader(h, "content-type", header(request, "Content-Type"), path);
                assertHeader(h, "soapaction", header(request, "SOAPAction"), path);
                assertHeader(h, "authorization", header(request, "Authorization"), path);
            }
        } else if (loose.stream().anyMatch(path::startsWith) && byPath.containsKey(request.method() + " " + path)) {
            e = byPath.get(request.method() + " " + path);
        } else {
            throw new AssertionError("the native library sent no such request: " + request.method() + " " + path
                    + "\n" + body);
        }
        String ct = (String) e.get("content_type");
        int status = Integer.parseInt(String.valueOf(e.get("status")));
        return new GbWebClient.Exchange(status, status == 200 ? "OK" : "Error",
                ct.isEmpty() ? List.of() : List.of(Map.entry("Content-Type", ct)),
                ((String) e.get("response")).getBytes(StandardCharsets.UTF_8));
    }

    private static void assertHeader(Map<String, Object> recorded, String name, String sent, String path) {
        Object want = recorded.get(name);
        if (want == null ? sent != null : !want.equals(sent)) {
            throw new AssertionError(path + ": header " + name + " sent " + sent + ", the native library sent " + want);
        }
    }

    static String fixture(String name) throws IOException {
        return Files.readString(FIXTURES.resolve(name), StandardCharsets.UTF_8).replace("{{PORT}}", "18080");
    }
}
