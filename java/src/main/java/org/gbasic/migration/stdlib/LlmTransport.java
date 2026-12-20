package org.gbasic.migration.stdlib;

import org.gbasic.migration.runtime.GbNumber;
import org.gbasic.migration.runtime.GbDuration;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletionStage;
import java.util.concurrent.Flow;

import static org.gbasic.migration.runtime.GbPrint.Missing.UNKNOWN;
import static org.gbasic.migration.stdlib.LlmValues.*;

final class LlmTransport {
    private static final int MAX_RESPONSE_BYTES = 32 * 1024 * 1024;
    private LlmTransport() {}

    private static final class Live {
        private static final HttpClient CLIENT = HttpClient.newBuilder().followRedirects(HttpClient.Redirect.NORMAL)
                .connectTimeout(Duration.ofSeconds(10)).build();
    }

    static Map<String, ?> send(Map<String, ?> m, String url, Map<String, Object> headers, String body, String canonical) {
        String fingerprint = Llm.hash(canonical);
        for (int attempt = 0; ; attempt++) {
            var req = rec("url", url, "headers", headers, "body", body, "attempt", attempt, "fingerprint", fingerprint, "canonical", canonical);
            Map<String, ?> resp = dispatch(m, req);
            Object status = field(resp, "status");
            if (eqCondition(status, 200)) return resp;
            if ((eqCondition(status, 429) || RulesData.truth(math(">=", status, 500)))
                    && RulesData.truth(math("<", attempt, field(m, "retries")))) {
                sleep(m, backoff(attempt, field(resp, "headers")));
            } else {
                Object raw = field(resp, "body");
                Reason why = reason(raw);
                throw new Llm.ProviderException("llm: request failed (HTTP " + str(status) + ") after " + attempt + " retries"
                        + (why.reason().isEmpty() ? "" : ": " + why.reason()), status, why.reason(), why.kind(), raw);
            }
        }
    }

    private static Map<String, ?> dispatch(Map<String, ?> m, Map<String, Object> req) {
        Object fn = field(m, "transport"), replay = field(m, "replay_dir"), offline = field(m, "offline_dir");
        if (fn != UNKNOWN) return ((Llm.HttpTransport) fn).send(m, req);
        if (replay != UNKNOWN) return replay(replay, req);
        if (offline != UNKNOWN) {
            String path = str(offline) + "/" + str(field(m, "format")) + "_response.json";
            return rec("status", 200, "headers", Map.of(), "body", read(path, "llm: offline fixture missing (expected " + path + ")"));
        }
        return http(m, req);
    }

    private static Map<String, Object> replay(Object dir, Map<String, Object> req) {
        String key = str(field(req, "fingerprint")), attempt = str(field(req, "attempt"));
        String path = str(dir) + "/" + key + "-" + attempt + ".json";
        Object recorded = decode(read(path, "llm: no recorded response for " + key + " attempt " + attempt
                + " (expected " + path + "); llm.fingerprint names the file"));
        if (!(recorded instanceof Map<?, ?>)) throw error("llm: recorded response " + path + " is not a record");
        if (has(recorded, "request") && !eqCondition(get(recorded, "request"), field(req, "canonical"))) {
            throw error("llm: fixture " + path + " was recorded for a different request "
                    + "(same key, different content -- a hash collision, or the fixture is stale)");
        }
        return rec("status", has(recorded, "status") ? field(recorded, "status") : 200,
                "headers", Map.of(), "body", encode(field(recorded, "body")));
    }

    private static String read(String path, String miss) {
        Path file = Path.of(path);
        if (!Files.exists(file)) throw error(miss);
        try {
            return String.join("\n", Files.readAllLines(file, StandardCharsets.UTF_8));
        } catch (IOException e) {
            throw new UncheckedIOException("llm: could not read " + path, e);
        }
    }

    private static Map<String, Object> http(Map<String, ?> m, Map<String, Object> req) {
        Object timeout = field(m, "timeout");
        String label = "webclient: the request's timeout";
        double seconds;
        if (timeout instanceof GbDuration d) {
            if (12L * d.years() + d.months() != 0) throw error(label + " cannot be a month, which has no fixed length; give it in days or less");
            seconds = 604800L * d.weeks() + 86400L * d.days() + 3600L * d.hours() + 60L * d.minutes() + d.seconds();
        } else if (numeric(timeout) && Double.isFinite(dbl(timeout))) seconds = dbl(timeout);
        else throw error(label + " is a number of seconds or a duration (30 seconds)");
        if (seconds <= 0 || seconds > Long.MAX_VALUE / 1000.0) throw error(label + " must be more than 0");
        var builder = HttpRequest.newBuilder(URI.create(str(field(req, "url"))))
                .timeout(Duration.ofMillis(Math.max(1, (long) Math.ceil(seconds * 1000))))
                .POST(HttpRequest.BodyPublishers.ofString((String) field(req, "body")));
        ((Map<?, ?>) field(req, "headers")).forEach((name, value) -> builder.header((String) name, (String) value));
        try {
            var response = Live.CLIENT.send(builder.build(), info -> new BoundedBody());
            var headers = row();
            response.headers().map().forEach((name, values) -> headers.put(name, values.get(values.size() - 1)));
            return rec("status", response.statusCode(), "headers", headers, "body", response.body());
        } catch (IOException e) {
            for (Throwable cause = e; cause != null; cause = cause.getCause()) {
                if (cause instanceof ResponseTooLarge) throw error("webclient response exceeds the 32 MiB limit");
            }
            throw new UncheckedIOException("webclient request failed: " + e.getMessage(), e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("webclient: interrupted", e);
        }
    }

    private static final class ResponseTooLarge extends IOException {}

    private static final class BoundedBody implements HttpResponse.BodySubscriber<String> {
        private final HttpResponse.BodySubscriber<String> delegate = HttpResponse.BodySubscribers.ofString(StandardCharsets.UTF_8);
        private long size;
        private Flow.Subscription subscription;

        @Override public CompletionStage<String> getBody() { return delegate.getBody(); }
        @Override public void onSubscribe(Flow.Subscription value) {
            subscription = value;
            delegate.onSubscribe(value);
        }
        @Override public void onNext(List<ByteBuffer> buffers) {
            for (ByteBuffer buffer : buffers) size += buffer.remaining();
            if (size > MAX_RESPONSE_BYTES) {
                subscription.cancel();
                onError(new ResponseTooLarge());
            } else delegate.onNext(buffers);
        }
        @Override public void onError(Throwable throwable) { delegate.onError(throwable); }
        @Override public void onComplete() { delegate.onComplete(); }
    }

    private static void sleep(Map<String, ?> m, double seconds) {
        Object fn = field(m, "sleep_fn");
        if (fn != UNKNOWN) {
            ((Llm.Sleeper) fn).sleep(seconds);
            return;
        }
        try {
            Thread.sleep((long) (seconds * 1000));
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("llm: retry sleep interrupted", e);
        }
    }

    private static double backoff(int attempt, Object headers) {
        Object ra = get(headers, "Retry-After");
        if (ra == UNKNOWN) ra = get(headers, "retry-after");
        if (ra instanceof String s && s.matches("[0-9]+")) return GbNumber.parse(s).doubleValue();
        return Math.min(30, Math.scalb(1.0, attempt));
    }

    record Reason(String reason, String kind) {}

    static Reason reason(Object body) {
        if (absent(body)) return new Reason("", "");
        String text = trim(str(body));
        Object parsed;
        try {
            parsed = decode(text);
        } catch (IllegalArgumentException e) {
            parsed = UNKNOWN;
        }
        Object error = get(parsed, "error");
        String kind = has(error, "type") ? str(field(error, "type")) : "";
        String reason = error instanceof String s ? s : has(error, "message") ? str(field(error, "message")) : "";
        return new Reason(reason.isEmpty() ? left(text, 300) : reason, kind);
    }
}
