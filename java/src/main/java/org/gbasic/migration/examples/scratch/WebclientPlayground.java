package org.gbasic.migration.examples.scratch;

import static org.gbasic.migration.runtime.GbText.concat;
import static org.gbasic.migration.runtime.GbText.len;

import java.util.LinkedHashMap;
import java.util.Map;

import org.gbasic.migration.runtime.GbCodec;
import org.gbasic.migration.runtime.GbError;
import org.gbasic.migration.runtime.GbPrint;
import org.gbasic.migration.runtime.GbValues;
import org.gbasic.migration.runtime.GbWebClient;

/**
 * examples/scratch/webclient_playground.bas: GET, POST, a custom request and
 * a 404 against an httpbin-compatible service. {@link #run} takes the base
 * URL and the client so a local fixture can stand in for httpbin.org.
 */
public final class WebclientPlayground {
    static final String BASE = "https://httpbin.org";

    private WebclientPlayground() {}

    public static void main(String[] args) {
        run(BASE, GbWebClient.jdk());
    }

    static void run(String base, GbWebClient webclient) {
        GbPrint.print("=== Simple GET ===");
        GbWebClient.Response response = webclient.get(base + "/get?language=gbasic");
        GbPrint.print(concat("Status: ", response.status(), " ", response.reason()));
        GbPrint.print(concat("Content-Type: ", response.header("content-type")));
        GbPrint.print(concat("Body bytes: ", len(response.body())));
        if (response.json() != GbPrint.Missing.UNKNOWN) {
            GbPrint.print(concat("Query parameter: ", field(field(response.json(), "args"), "language")));
        }

        GbPrint.print("");
        GbPrint.print("=== POST encoded JSON ===");
        Map<String, Object> payload = GbValues.record("name", "Ada", "language", "gBASIC", "active", true);
        GbWebClient.Response posted = webclient.post(base + "/post", GbCodec.encode(payload));
        GbPrint.print(concat("Status: ", posted.status()));
        GbPrint.print(concat("Response body bytes: ", len(posted.body())));

        GbPrint.print("");
        GbPrint.print("=== Custom request and headers ===");
        Map<String, Object> headers = new LinkedHashMap<>();
        headers.put("Accept", "application/json");
        headers.put("Content-Type", "application/json");
        headers.put("X-Demo", "webclient-playground");
        GbWebClient.Response custom = webclient.request(GbValues.record(
                "method", "POST",
                "url", base + "/anything",
                "headers", headers,
                "body", GbCodec.encode(payload),
                "timeout", GbValues.num(15)));
        GbPrint.print(concat("Status: ", custom.status()));
        if (custom.json() != GbPrint.Missing.UNKNOWN) {
            GbPrint.print(concat("Header received by server: ", index(field(custom.json(), "headers"), "X-Demo")));
            GbPrint.print(concat("Parsed JSON name: ", field(field(custom.json(), "json"), "name")));
        }

        GbPrint.print("");
        GbPrint.print("=== HTTP error status ===");
        GbWebClient.Response missing = webclient.get(base + "/status/404");
        GbPrint.print(concat("404 request returned status: ", missing.status()));
        GbPrint.print("Execution continued after the HTTP error response.");
    }

    /** record.name: a missing field raises. */
    static Object field(Object record, String name) {
        if (!(record instanceof Map<?, ?> map)) {
            throw new GbError("field access expects a record");
        }
        if (!map.containsKey(name)) {
            throw new GbError("unknown record field: " + name);
        }
        return map.get(name);
    }

    /** record["name"]: a missing field is unknown. */
    static Object index(Object record, String name) {
        if (!(record instanceof Map<?, ?> map)) {
            throw new GbError("field access expects a record");
        }
        return map.containsKey(name) ? map.get(name) : GbPrint.Missing.UNKNOWN;
    }
}
