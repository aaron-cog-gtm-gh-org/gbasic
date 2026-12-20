package org.gbasic.migration.runtime;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.ProtocolException;
import java.net.SocketTimeoutException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

/**
 * The webclient module (src/eval.c webclient_*): request validation, the
 * response record and its json/json_error fields, over an injectable
 * {@link Transport}. {@link #jdk()} uses the JDK HTTP transports.
 */
public final class GbWebClient {
    public static final double DEFAULT_TIMEOUT_SECONDS = 30.0;
    public static final int MAX_RESPONSE_BYTES = 32 * 1024 * 1024;
    public static final String USER_AGENT = "gBASIC/1.0.0-rc1 webclient";
    private static final Set<String> FIELDS = Set.of("method", "url", "headers", "body", "timeout", "follow");

    /** A validated request: method upper-cased, headers in the caller's order. */
    public record Request(String method, String url, Map<String, String> headers, String body,
                          double timeoutSeconds, boolean follow) {}

    /** What the wire returned, before the response record is made. */
    public record Exchange(int status, String reason, List<Map.Entry<String, String>> headers, byte[] body) {}

    /**
     * The response record: status, reason, headers (lower-case names, the last
     * of a repeated name), body, and json (UNKNOWN when absent) or json_error.
     */
    public record Response(GbNumber status, String reason, Map<String, String> headers, String body,
                           Object json, String jsonError) {
        public Object header(String name) {
            Object value = headers.get(name);
            return value == null ? GbPrint.Missing.UNKNOWN : value;
        }
    }

    @FunctionalInterface
    public interface Transport {
        Exchange send(Request request) throws IOException;
    }

    private final Transport transport;

    public GbWebClient(Transport transport) {
        this.transport = transport;
    }

    public static GbWebClient jdk() {
        return new GbWebClient(new JdkTransport());
    }

    public Response get(String url) {
        validateUrl(url);
        return perform(new Request("GET", url, Map.of(), null, DEFAULT_TIMEOUT_SECONDS, true));
    }

    public Response post(String url, String body) {
        validateUrl(url);
        return perform(new Request("POST", url, Map.of(), body, DEFAULT_TIMEOUT_SECONDS, true));
    }

    /** webclient.request(record), validated in the source's order. */
    public Response request(Map<String, ?> record) {
        for (String field : record.keySet()) {
            if (!FIELDS.contains(field)) {
                throw new GbError("unknown webclient request field: " + field);
            }
        }
        if (!record.containsKey("url")) {
            throw new GbError("webclient.request requires a url field");
        }
        if (!(record.get("url") instanceof String url)) {
            throw new GbError("webclient request url must be a string");
        }
        validateUrl(url);
        Object method = record.containsKey("method") ? record.get("method") : "GET";
        if (!(method instanceof String m)) {
            throw new GbError("webclient request method must be a string");
        }
        if (!validToken(m)) {
            throw new GbError("webclient request method is invalid");
        }
        Map<String, String> headers = new LinkedHashMap<>();
        if (record.containsKey("headers")) {
            if (!(record.get("headers") instanceof Map<?, ?> given)) {
                throw new GbError("webclient request headers must be a record");
            }
            for (Map.Entry<?, ?> h : given.entrySet()) {
                String name = (String) h.getKey();
                if (!validToken(name)) {
                    throw new GbError("webclient request header name is invalid");
                }
                if (!(h.getValue() instanceof String value)) {
                    throw new GbError("webclient request header values must be strings");
                }
                if (value.indexOf('\r') >= 0 || value.indexOf('\n') >= 0) {
                    throw new GbError("webclient request header value is invalid");
                }
                headers.put(name, value);
            }
        }
        String body = null;
        if (record.containsKey("body")) {
            if (!(record.get("body") instanceof String b)) {
                throw new GbError("webclient request body must be a string");
            }
            body = b;
        }
        double timeout = DEFAULT_TIMEOUT_SECONDS;
        if (record.containsKey("timeout")) {
            Object t = record.get("timeout");
            double secs;
            if (t instanceof GbNumber n) {
                secs = n.doubleValue();
            } else if (t instanceof Number n) {
                secs = n.doubleValue();
            } else if (t instanceof GbDuration d) {
                secs = d.totalSeconds();
            } else {
                throw new GbError("webclient: the request's timeout is a number of seconds or a duration");
            }
            if (!(secs > 0) || secs > Long.MAX_VALUE / 1000.0) {
                throw new GbError("webclient: the request's timeout must be more than 0");
            }
            timeout = secs;
        }
        boolean follow = true;
        if (record.containsKey("follow")) {
            if (!(record.get("follow") instanceof Boolean f)) {
                throw new GbError("webclient request follow must be true or false");
            }
            follow = f;
        }
        return perform(new Request(m.toUpperCase(Locale.ROOT), url, headers, body, timeout, follow));
    }

    private Response perform(Request request) {
        Exchange exchange;
        try {
            exchange = transport.send(request);
        } catch (IOException e) {
            throw new GbError("webclient request failed: " + e.getMessage(), e);
        }
        Map<String, String> headers = new LinkedHashMap<>();
        for (Map.Entry<String, String> h : exchange.headers()) {
            headers.put(h.getKey().toLowerCase(Locale.ROOT), GbText.trim(h.getValue()));
        }
        String body = new String(exchange.body(), StandardCharsets.UTF_8);
        boolean saysJson = headers.getOrDefault("content-type", "").contains("json");
        Object json = GbPrint.Missing.UNKNOWN;
        String jsonError = null;
        if (exchange.body().length > 0) {
            GbCodec.JsonResult parsed = GbCodec.decodeJson(body);
            if (parsed.ok()) {
                json = parsed.value();
            } else if (saysJson) {
                jsonError = parsed.why();
            }
        } else if (saysJson) {
            jsonError = "the body is empty";
        }
        return new Response(GbNumber.integer(exchange.status()), exchange.reason(), headers, body, json, jsonError);
    }

    static void validateUrl(String url) {
        if (url.isEmpty()) {
            throw new GbError("webclient URL must not be empty");
        }
        String lower = url.toLowerCase(Locale.ROOT);
        if (!lower.startsWith("http://") && !lower.startsWith("https://")) {
            throw new GbError("webclient URL must use http:// or https://");
        }
        String authority = url.substring(lower.startsWith("https://") ? 8 : 7);
        if (authority.isEmpty() || authority.charAt(0) == '/' || url.matches("(?s).*[ \t\r\n].*")) {
            throw new GbError("webclient URL is malformed");
        }
    }

    static boolean validToken(String text) {
        if (text.isEmpty()) {
            return false;
        }
        for (int i = 0; i < text.length(); i++) {
            char ch = text.charAt(i);
            boolean ok = ch < 128 && Character.isLetterOrDigit(ch) || "!#$%&'*+-.^_`|~".indexOf(ch) >= 0;
            if (!ok) {
                return false;
            }
        }
        return true;
    }

    static final class JdkTransport implements Transport {
        @Override
        public Exchange send(Request request) throws IOException {
            long started = System.nanoTime();
            long millis = Math.max(1, (long) Math.ceil(request.timeoutSeconds() * 1000.0));
            var transfer = new Transfer(request, millis);
            var result = new FutureTask<>(transfer::send);
            startDaemon(result);
            try {
                long remaining = TimeUnit.MILLISECONDS.toNanos(millis) - (System.nanoTime() - started);
                return result.get(remaining, TimeUnit.NANOSECONDS);
            } catch (TimeoutException e) {
                if (result.cancel(true)) transfer.abort();
                throw new IOException("Timeout was reached", e);
            } catch (InterruptedException e) {
                if (result.cancel(true)) transfer.abort();
                Thread.currentThread().interrupt();
                throw new IOException("interrupted", e);
            } catch (ExecutionException e) {
                if (e.getCause() instanceof IOException io) throw io;
                if (e.getCause() instanceof RuntimeException runtime) throw runtime;
                if (e.getCause() instanceof Error error) throw error;
                throw new IOException(e.getCause());
            }
        }

        private static void startDaemon(Runnable action) {
            var thread = new Thread(action, "gbasic-webclient");
            thread.setDaemon(true);
            thread.start();
        }
    }

    private static final class Transfer {
        private final Request request;
        private final long millis;
        private volatile Runnable close;

        Transfer(Request request, long millis) {
            this.request = request;
            this.millis = millis;
        }

        void abort() {
            Runnable action = close;
            if (action != null) JdkTransport.startDaemon(action);
        }

        private void onCancel(Runnable action) throws IOException {
            close = action;
            if (Thread.currentThread().isInterrupted()) throw new IOException("interrupted");
        }

        Exchange send() throws IOException {
            if (request.body() != null && request.method().equals("GET")) {
                return sendWithoutReason();
            }
            HttpURLConnection connection = (HttpURLConnection) URI.create(request.url()).toURL().openConnection();
            try {
                try {
                    connection.setRequestMethod(request.method());
                } catch (ProtocolException unsupportedMethod) {
                    return sendWithoutReason();
                }
                onCancel(connection::disconnect);
                connection.setConnectTimeout((int) Math.min(millis, 10_000));
                connection.setReadTimeout((int) Math.min(millis, Integer.MAX_VALUE));
                connection.setInstanceFollowRedirects(request.follow());
                requestHeaders(request).forEach(connection::setRequestProperty);
                if (request.body() != null || request.method().equals("POST")) {
                    connection.setDoOutput(true);
                    try (var out = connection.getOutputStream()) {
                        if (request.body() != null) out.write(request.body().getBytes(StandardCharsets.UTF_8));
                    }
                }
                int status = connection.getResponseCode();
                if (status < 0) throw new IOException("invalid HTTP response");
                String reason = connection.getResponseMessage();
                List<Map.Entry<String, String>> headers = new ArrayList<>();
                for (int i = 1; connection.getHeaderFieldKey(i) != null; i++) {
                    headers.add(Map.entry(connection.getHeaderFieldKey(i), connection.getHeaderField(i)));
                }
                try (InputStream body = status >= 400 ? connection.getErrorStream() : connection.getInputStream()) {
                    return new Exchange(status, reason == null ? "" : reason, headers, readBody(body));
                }
            } catch (SocketTimeoutException e) {
                throw new IOException("Timeout was reached", e);
            } finally {
                connection.disconnect();
            }
        }

        private static Map<String, String> requestHeaders(Request request) {
            Map<String, String> headers = new LinkedHashMap<>(request.headers());
            if (headers.keySet().stream().noneMatch("User-Agent"::equalsIgnoreCase)) {
                headers.put("User-Agent", USER_AGENT);
            }
            boolean sendsBody = request.method().equals("POST") || request.body() != null;
            if (sendsBody && !request.method().equals("GET") && !request.method().equals("HEAD")
                    && headers.keySet().stream().noneMatch("Content-Type"::equalsIgnoreCase)) {
                headers.put("Content-Type", "application/x-www-form-urlencoded");
            }
            return headers;
        }

        private static byte[] readBody(InputStream body) throws IOException {
            if (body == null) return new byte[0];
            var bytes = new ByteArrayOutputStream();
            var buffer = new byte[8192];
            while (true) {
                if (Thread.currentThread().isInterrupted()) throw new IOException("interrupted");
                int count = body.read(buffer, 0, Math.min(buffer.length, MAX_RESPONSE_BYTES - bytes.size() + 1));
                if (count < 0) return bytes.toByteArray();
                if (count > MAX_RESPONSE_BYTES - bytes.size()) {
                    throw new GbError("webclient response exceeds the 32 MiB limit");
                }
                bytes.write(buffer, 0, count);
            }
        }

        private Exchange sendWithoutReason() throws IOException {
            HttpClient client = HttpClient.newBuilder()
                    .connectTimeout(Duration.ofMillis(Math.min(millis, 10_000)))
                    .followRedirects(request.follow() ? HttpClient.Redirect.NORMAL : HttpClient.Redirect.NEVER)
                    .build();
            HttpRequest.Builder builder = HttpRequest.newBuilder(URI.create(request.url()));
            requestHeaders(request).forEach(builder::header);
            HttpRequest.BodyPublisher publisher = request.body() == null
                    ? (request.method().equals("POST") ? HttpRequest.BodyPublishers.ofString("")
                            : HttpRequest.BodyPublishers.noBody())
                    : HttpRequest.BodyPublishers.ofString(request.body(), StandardCharsets.UTF_8);
            builder.method(request.method(), publisher);
            try {
                HttpResponse<InputStream> response = client.send(builder.build(),
                        HttpResponse.BodyHandlers.ofInputStream());
                byte[] body;
                try (InputStream stream = response.body()) {
                    onCancel(() -> {
                        try {
                            stream.close();
                        } catch (IOException ignored) {
                        }
                    });
                    body = readBody(stream);
                }
                List<Map.Entry<String, String>> headers = new ArrayList<>();
                response.headers().map().forEach((name, values) -> {
                    if (!name.startsWith(":")) {
                        headers.add(Map.entry(name, values.get(values.size() - 1)));
                    }
                });
                return new Exchange(response.statusCode(), "", headers, body);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new IOException("interrupted", e);
            }
        }
    }
}
