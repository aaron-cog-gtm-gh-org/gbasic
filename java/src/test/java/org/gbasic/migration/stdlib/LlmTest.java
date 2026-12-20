package org.gbasic.migration.stdlib;

import com.sun.net.httpserver.HttpServer;
import org.gbasic.migration.runtime.GbDuration;
import org.gbasic.migration.runtime.GbNumber;
import org.gbasic.migration.runtime.GoldenTestSupport;
import org.gbasic.migration.runtime.Money;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

import static org.gbasic.migration.runtime.GbPrint.Missing.NOTHING;
import static org.gbasic.migration.runtime.GbPrint.Missing.UNKNOWN;
import static org.gbasic.migration.stdlib.LlmValues.*;
import static org.junit.jupiter.api.Assertions.*;

class LlmTest {
    @Test
    void toolRoundLimitCannotBeZero() {
        refusal("with_max_tool_rounds expects at least 1", () -> Llm.withMaxToolRounds(LOCAL, 0));
    }

    private static final Map<String, Object> A = Llm.anthropic("claude-test", "k");
    private static final Map<String, Object> O = Llm.openai("gpt-test", "k");
    private static final Map<String, Object> LOCAL = Llm.local("http://localhost:11434", "gpt-test");
    private static final Path ROOT = Path.of(System.getProperty("gbasic.repo.root"));
    private static final List<?> HELLO = List.of(Llm.message("user", List.of(Llm.text("hello"))));
    @TempDir Path tmp;

    private static Map<String, Object> response(int status, Object headers, Object body) {
        return rec("status", status, "headers", headers, "body", body);
    }

    private static Map<String, Object> success(Object payload) { return response(200, Map.of(), encode(payload)); }
    private static Map<String, Object> openai(Object msg) {
        return rec("choices", List.of(rec("message", msg, "finish_reason", "stop")));
    }
    private static Map<String, Object> call(String id, String name, Object args) {
        return rec("id", id, "function", rec("name", name, "arguments", args));
    }
    private static Map<String, Object> replayFixture(Map<String, ?> m, Object payload) {
        return Llm.withTransport(m, (h, q) -> success(payload));
    }
    private static void refusal(String text, Runnable action) {
        assertTrue(assertThrows(IllegalArgumentException.class, action::run).getMessage().contains(text), text);
    }

    @Test void l2AndL8NativeWireAndUnicodeGolden() throws Exception {
        GoldenTestSupport.assertStdoutAgainst(ROOT.resolve("java/src/test/resources/llm-wire.stdout"), ignored -> {
            var msgs = List.of(Llm.message("user", List.of(Llm.text("é😀"))));
            System.out.println(Llm.request(A, "be brief", msgs).get("body"));
            System.out.println(Llm.request(LOCAL, "be brief", msgs).get("body"));
            var req = rec("a", "é😀", "raw", "skip", "z", UNKNOWN);
            System.out.println(Llm.canonicalRequest(A, req));
            System.out.println(Llm.fingerprint(A, req));
        });
    }

    @Test void l1ThroughL3SplitRequestAnswerAndProviderUsage() {
        var a = Llm.request(A, "", HELLO);
        assertEquals(List.of("method", "url", "headers", "body", "timeout"), List.copyOf(a.keySet()));
        assertEquals("POST", a.get("method"));
        assertEquals("https://api.anthropic.com/v1/messages", a.get("url"));
        assertEquals(rec("content-type", "application/json", "x-api-key", "k", "anthropic-version", "2023-06-01"), a.get("headers"));
        assertEquals("https://api.openai.com/v1/chat/completions", Llm.request(O, NOTHING, HELLO).get("url"));
        assertEquals("Bearer k", get(Llm.request(O, NOTHING, HELLO).get("headers"), "authorization"));
        assertEquals(UNKNOWN, get(Llm.request(LOCAL, NOTHING, HELLO).get("headers"), "authorization"));
        var payload = rec("model", "actual", "content", List.of(rec("type", "text", "text", "a"),
                rec("type", "thinking", "text", "hidden"), rec("type", "text", "text", "b")), "stop_reason", "end_turn",
                "usage", rec("input_tokens", 5, "output_tokens", 2, "cache_creation_input_tokens", NOTHING));
        var x = Llm.answer(A, success(payload));
        assertEquals(List.of("raw", "model", "text", "usage", "stop_reason", "tool_calls"), List.copyOf(x.keySet()));
        assertEquals("ab", x.get("text"));
        assertEquals("actual", x.get("model"));
        assertEquals("end_turn", x.get("stop_reason"));
        assertEquals(0, get(x.get("usage"), "cache_write"));
        var o = Llm.answer(O, success(rec("choices", List.of(rec("message", rec("content", NOTHING), "finish_reason", "length")),
                "usage", rec("prompt_tokens", 12, "completion_tokens", 2, "prompt_tokens_details", rec("cached_tokens", 8)))));
        assertEquals(NOTHING, o.get("text"));
        assertEquals("length", o.get("stop_reason"));
        assertEquals("4", str(get(o.get("usage"), "input")));
        assertEquals("8", str(get(o.get("usage"), "cache_read")));
        assertEquals(UNKNOWN, get(Llm.answer(A, success(rec("usage", List.of()))).get("usage"), "cache_read"));
        assertEquals("", Llm.answer(A, success(rec("content", List.of()))).get("text"));
        assertEquals(UNKNOWN, Llm.answer(O, success(Map.of())).get("text"));
        refusal("the response is a record", () -> Llm.answer(O, Map.of("status", 200)));
        refusal("decode", () -> Llm.answer(A, response(200, Map.of(), "")));
        var seen = new AtomicReference<Map<String, Object>>();
        var injected = Llm.withTransport(A, (m, req) -> { seen.set(req); return success(payload); });
        assertEquals(str(x), str(Llm.chat(injected, "", HELLO)));
        assertEquals(List.of("url", "headers", "body", "attempt", "fingerprint", "canonical"), List.copyOf(seen.get().keySet()));
        for (String k : List.of("url", "headers", "body")) assertEquals(a.get(k), seen.get().get(k));
        assertSame(UNKNOWN, A.get("transport"));
        var noKey = update(Llm.openai("gpt-test", ""), "env_var", "GBASIC_LLM_TEST_MISSING_KEY");
        refusal("set GBASIC_LLM_TEST_MISSING_KEY", () -> Llm.request(noKey, "", HELLO));
    }

    @Test void l4RetryAfterFallbackCapAndStructuredRefusals() {
        List<Double> delays = new ArrayList<>();
        var m = Llm.withSleep(update(A, "retries", 8), delays::add);
        m = Llm.withTransport(m, (h, req) -> {
            int n = (int) req.get("attempt");
            return switch (n) {
                case 0 -> response(429, Map.of("Retry-After", "07", "retry-after", "9"), "");
                case 1 -> response(503, Map.of("retry-after", "0"), "");
                case 2 -> response(500, Map.of("Retry-After", " 1", "retry-after", "7"), "");
                case 3 -> response(599, Map.of("Retry-After", 100), "");
                case 4, 5, 6, 7 -> response(502, NOTHING, "");
                default -> response(429, Map.of(), "{\"error\":{\"message\":\"slow\",\"type\":\"rate_limit\"}}");
            };
        });
        var model = m;
        var e = assertThrows(Llm.ProviderException.class, () -> Llm.chat(model, "", HELLO));
        assertEquals(List.of(7., 0., 4., 8., 16., 30., 30., 30.), delays);
        assertEquals("llm: request failed (HTTP 429) after 8 retries: slow", e.getMessage());
        assertEquals(List.of("message", "source", "status", "reason", "kind", "body"), List.copyOf(e.details().keySet()));
        assertEquals("rate_limit", e.details().get("kind"));
        e = assertThrows(Llm.ProviderException.class,
                () -> Llm.answer(A, response(403, Map.of(), "{\"error\":\"bad key\"}")));
        assertEquals("llm.answer: the model answered HTTP 403: bad key", e.getMessage());
        var fatal = Llm.withTransport(m, (h, req) -> response(201, Map.of(), "  " + "é".repeat(320) + " "));
        e = assertThrows(Llm.ProviderException.class, () -> Llm.chat(fatal, "", HELLO));
        assertEquals("é".repeat(300), e.details().get("reason"));
        assertEquals("", assertThrows(Llm.ProviderException.class, () -> Llm.answer(A, response(400, Map.of(), NOTHING))).details().get("reason"));
        var failure = new IllegalStateException("injected failure");
        assertSame(failure, assertThrows(IllegalStateException.class,
                () -> Llm.chat(Llm.withTransport(A, (h, q) -> { throw failure; }), "", HELLO)));
    }

    @Test void l4AndL8RepoReplayOfflineAndMissingOrStaleFixture() throws Exception {
        var base = Llm.withVolatile(A, List.of("system"));
        Path fixtures = ROOT.resolve("tests/llm");
        var off = Llm.offline(base, fixtures.resolve("offline"));
        var m = Llm.replay(off, fixtures.resolve("replay"));
        assertEquals("Hi there.", Llm.chat(m, "today is 2199-01-01", HELLO).get("text"));
        var second = List.of(HELLO.get(0), Llm.message("assistant", List.of(Llm.text("Hi there."))),
                Llm.message("user", List.of(Llm.text("and again"))));
        assertEquals("Second answer.", Llm.chat(m, "", second).get("text"));
        assertEquals("the one fixed answer", Llm.chat(off, "", HELLO).get("text"));
        assertEquals("the one fixed answer", Llm.chat(off, "", second).get("text"));
        List<Double> delays = new ArrayList<>();
        assertEquals("the retry answer", Llm.chat(Llm.withSleep(Llm.replay(base, fixtures.resolve("retry")), delays::add), "", HELLO).get("text"));
        assertEquals(List.of(1.), delays);
        refusal("recorded for a different request", () -> Llm.chat(Llm.replay(base, fixtures.resolve("collide")), "", HELLO));
        refusal("attempt 0 (expected", () -> Llm.chat(Llm.replay(off, tmp), "", HELLO));
        refusal("offline fixture missing", () -> Llm.chat(Llm.offline(A, tmp), "", HELLO));
        assertEquals("injected", Llm.chat(replayFixture(Llm.replay(off, tmp),
                rec("content", List.of(rec("type", "text", "text", "injected")))), "", HELLO).get("text"));
        Path recorded = tmp.resolve("26e6eb38-0.json");
        Files.writeString(recorded, "[]");
        refusal("is not a record", () -> Llm.chat(Llm.replay(base, tmp), "", HELLO));
        Files.writeString(recorded, "{\"body\":{\"content\":[]}}");
        assertEquals("", Llm.chat(Llm.replay(base, tmp), "", HELLO).get("text"));
    }

    @Test void l5AndL6CanonicalMessagesRoundTripAndLegacyControls() {
        var mixed = Llm.message("assistant", List.of(Llm.text("a"), Llm.toolCall("i", "lookup", rec("n", 2)),
                Llm.text("b"), Llm.toolResult("i", "fail", true)));
        assertEquals("ab", Llm.textOf(mixed));
        assertEquals("[]", encode(Llm.toWire(O, List.of(Llm.message("user", List.of(Llm.text("")))))));
        assertEquals("[{\"role\":\"assistant\",\"content\":\"ab\",\"tool_calls\":[{\"id\":\"i\",\"type\":\"function\",\"function\":{\"name\":\"lookup\",\"arguments\":\"{\\\"n\\\":2}\"}}]},{\"role\":\"tool\",\"tool_call_id\":\"i\",\"content\":\"fail\"}]",
                encode(Llm.toWire(O, List.of(mixed))));
        assertEquals("[{\"role\":\"assistant\",\"content\":[{\"type\":\"text\",\"text\":\"a\"},{\"type\":\"tool_use\",\"id\":\"i\",\"name\":\"lookup\",\"input\":{\"n\":2}},{\"type\":\"text\",\"text\":\"b\"},{\"type\":\"tool_result\",\"tool_use_id\":\"i\",\"content\":\"fail\",\"is_error\":true}]}]",
                encode(Llm.toWire(A, List.of(mixed))));
        var raw = rec("role", "tool", "tool_call_id", "i", "content", List.of(1));
        assertEquals(List.of(raw), Llm.toWire(O, List.of(raw)));
        assertEquals("[1]", get(Llm.partsOf(raw).get(0), "content"));
        assertEquals(List.of(), Llm.partsOf(NOTHING));
        var blocks = List.of(rec("type", "tool_result", "tool_use_id", "i", "content", List.of(
                rec("type", "text", "text", "one"), rec("type", "text", "text", "two")), "is_error", false),
                rec("type", "text", "text", "hi"), rec("type", "tool_use", "id", "i", "input", rec()), rec("type", "ignore"));
        assertEquals("onetwo", get(Llm.partsOf(rec("role", "user", "content", blocks)).get(0), "content"));
        var transcript = Llm.fromResponse(A, rec("raw", rec("content", blocks)));
        assertEquals("hi", Llm.textOf(transcript));
        assertEquals(List.of(rec("role", "assistant", "content", blocks.subList(1, 3))), Llm.toWire(A, List.of(transcript)));
        var rawCall = call("i", "lookup", "{oops}");
        var open = Llm.fromResponse(O, rec("raw", openai(rec("role", "assistant", "content", "", "tool_calls", List.of(rawCall)))));
        assertEquals("malformed tool arguments (not valid JSON)", get(Llm.partsOf(open).get(0), "args_error"));
        assertEquals(List.of(rawCall), get(Llm.toWire(O, List.of(open)).get(0), "tool_calls"));
        refusal("needs a role", () -> Llm.message(UNKNOWN, List.of()));
        refusal("needs an array", () -> Llm.message("x", 1));
        refusal("must be a record", () -> Llm.message("x", List.of(1)));
        refusal("has no kind", () -> Llm.message("x", List.of(Map.of())));
        refusal("unknown part kind", () -> Llm.message("x", List.of(rec("kind", "other"))));
    }

    @Test void l7EmbeddingsReorderAndRejectInvalidResponses() {
        var m = Llm.withEmbedModel(LOCAL, "embed");
        var input = List.of("one", "two");
        var r = Llm.withTransport(m, (h, req) -> {
            assertEquals("http://localhost:11434/v1/embeddings", req.get("url"));
            assertEquals("{\"model\":\"embed\",\"input\":[\"one\",\"two\"]}", req.get("body"));
            assertEquals("{input:[s3:one,s3:two],model:s5:embed}", req.get("canonical"));
            return response(200, Map.of(), "{\"data\":[{\"index\":1,\"embedding\":[0.5]},{\"index\":0,\"embedding\":[1,2]}]}");
        });
        assertEquals("[[1,2],[0.5]]", encode(Llm.embed(r, input)));
        assertEquals(GbNumber.Kind.DECIMAL, number(at(Llm.embed(r, input).get(1), 0)).kind());
        refusal("expects an array", () -> Llm.embed(m, "one"));
        refusal("nothing to embed", () -> Llm.embed(m, List.of()));
        refusal("expects strings", () -> Llm.embed(m, List.of(1)));
        refusal("no embeddings endpoint", () -> Llm.embed(A, input));
        refusal("needs an embedding model", () -> Llm.embed(LOCAL, input));
        refusal("expects a model name", () -> Llm.withEmbedModel(m, 5));
        for (var bad : List.of(
                rec("body", "?", "error", "was not JSON"),
                rec("body", "null", "error", "no data array"),
                rec("body", "{\"data\":[]}", "error", "asked for 2 embeddings and got 0"),
                rec("body", "{\"data\":[{},{}]}", "error", "carried no index"),
                rec("body", "{\"data\":[{\"index\":-1},{}]}", "error", "outside the batch"),
                rec("body", "{\"data\":[{\"index\":0},{}]}", "error", "not an array"),
                rec("body", "{\"data\":[{\"index\":0,\"embedding\":[]},{\"index\":0,\"embedding\":[]}]}", "error", "no embedding for one"))) {
            refusal((String) bad.get("error"), () -> Llm.embed(Llm.withTransport(m, (h, q) -> response(200, Map.of(), bad.get("body"))), input));
        }
    }

    @Test void l8CanonicalValuesAndDottedPaths() {
        var req = rec("z", NOTHING, "a", List.of(rec("raw", 8, "x", 1), "keep", true), "system", "vary", "k", UNKNOWN);
        assertEquals("{a:[{x:1},s4:keep,true],k:unknown,system:s4:vary,z:nothing}", Llm.canonicalRequest(A, req));
        var m = Llm.withVolatile(A, List.of("system", "a.0.x", "a.1", "z.x", "missing.x"));
        assertEquals("{a:[{},true],k:unknown,z:nothing}", Llm.canonicalRequest(m, req));
        assertEquals(Llm.fingerprint(A, rec("x", 1, "y", 2)), Llm.fingerprint(O, rec("y", 2, "raw", "opaque", "x", 1)));
        refusal("array of dotted paths", () -> Llm.withVolatile(A, "system"));
        refusal("must be a string", () -> Llm.withVolatile(A, List.of(1)));
        refusal("invalid numeric string", () -> Llm.canonicalRequest(Llm.withVolatile(A, List.of("a.nope")), req));
    }

    @Test void l9CostsUseExactMoneyAndSeparateUnknownFromNothing() {
        var usd = Money.of("USD", "3");
        var rate = rec("input", usd, "output", Money.of("USD", "15"), "cache_read", Money.of("USD", "0.3"));
        assertEquals(Money.of("USD", "0.0063"), Llm.cost(rec("input", 1000, "output", 200, "cache_read", 1000), rate));
        assertEquals(Money.of("USD", "0.000001"), Llm.cost(rec("input", 1, "output", 1),
                rec("input", Money.of("USD", "0.3"), "output", Money.of("USD", "0.3"))));
        assertEquals(Money.of("USD", "0"), Llm.cost(rec("input", NOTHING), rate));
        assertEquals(UNKNOWN, Llm.cost(Map.of(), Map.of()));
        assertEquals(UNKNOWN, Llm.cost("bad", UNKNOWN));
        assertEquals(UNKNOWN, Llm.cost(rec("input", UNKNOWN), rate));
        assertEquals(UNKNOWN, Llm.cost(rec("cache_write", 1), rate));
        assertEquals("{\"input\":unknown,\"output\":4,\"cache_read\":0,\"cache_write\":0}",
                str(Llm.addUsage(rec("input", UNKNOWN), rec("output", 4, "cache_read", NOTHING))));
        refusal("usage is a record", () -> Llm.cost(List.of(), rate));
        refusal("price is a record", () -> Llm.cost(Map.of(), NOTHING));
        refusal("unknown price", () -> Llm.cost(Map.of(), rec("other", usd)));
        refusal("must be money", () -> Llm.cost(Map.of(), rec("input", 3)));
        refusal("price is negative", () -> Llm.cost(Map.of(), rec("input", Money.of("USD", "-1"))));
        refusal("prices are in USD and EUR", () -> Llm.cost(Map.of(), rec("input", usd, "output", Money.of("EUR", "1"))));
        refusal("record of prices", () -> Llm.withPrices(A, List.of()));
        assertEquals(UNKNOWN, Llm.answer(Llm.withPrices(A, Map.of()), success(Map.of())).get("cost"));
        assertEquals(Money.of("USD", "0.000003"), Llm.answer(Llm.withPrices(A, rec("claude-test", rate)),
                success(rec("model", "elsewhere", "usage", rec("input_tokens", 1, "output_tokens", 0)))).get("cost"));
    }

    @Test void l10TokenCountingHasDistinctKeyAndNoSamplingFields() {
        var m = Llm.withTransport(A, (h, q) -> {
            assertEquals("https://api.anthropic.com/v1/messages/count_tokens", q.get("url"));
            assertEquals("{\"model\":\"claude-test\",\"system\":\"be brief\",\"messages\":[{\"role\":\"user\",\"content\":[{\"type\":\"text\",\"text\":\"hello\"}]}]}",
                    q.get("body"));
            assertTrue(((String) q.get("canonical")).startsWith("{count_tokens:true,"));
            return success(rec("input_tokens", 20));
        });
        assertEquals("20", str(Llm.countTokens(m, "be brief", HELLO)));
        refusal("only Anthropic", () -> Llm.countTokens(O, "", HELLO));
        refusal("no input_tokens", () -> Llm.countTokens(replayFixture(A, Map.of()), "", HELLO));
    }

    @Test void l11StrictJsonCorrectsOnceAndKeepsNothing() {
        var count = new AtomicInteger();
        var m = Llm.withTransport(O, (h, q) -> {
            if (count.getAndIncrement() == 0) return success(openai(rec("content", "{\"x\":01}")));
            Object msgs = get(decode(q.get("body")), "messages");
            assertEquals("{\"x\":01}", get(at(msgs, 1), "content"));
            assertEquals("Your previous reply was not valid JSON. Reply with ONLY the JSON value — no prose, no markdown fences.",
                    get(at(msgs, 2), "content"));
            return success(openai(rec("content", " \n\u0060\u0060\u0060json\n{\"x\":[null,true,-1.25e2]}\n\u0060\u0060\u0060 followed by prose")));
        });
        var parsed = Llm.askJson(m, "", "answer");
        assertEquals(NOTHING, at(get(parsed, "x"), 0));
        assertEquals(true, at(get(parsed, "x"), 1));
        assertEquals(2, count.get());
        assertEquals(NOTHING, Llm.askJson(replayFixture(O, openai(rec("content", "null"))), "", "answer"));
        for (String invalid : List.of("true false", "{x:1}", "[1,]", "{\"x\":}", "\"\\q\"", "\"\\uabc\"", "1.", "2e+", "+1")) {
            assertEquals(UNKNOWN, Llm.askJson(replayFixture(O, openai(rec("content", invalid))), "", "answer"), invalid);
        }
    }

    @Test void l12AndL13ToolRegistrationNormalizationAndExecution() {
        var schema = rec("required", List.of("n", 8), "properties", rec("n", rec("type", "integer"), "flag", rec("type", "boolean")));
        var tool = Llm.tool("look-up_2", "Lookup", schema, args -> rec("echo", args.get("n"), "empty", NOTHING));
        var m = Llm.withTools(O, List.of(tool,
                Llm.tool("controlled", "", rec(), args -> Llm.toolError("unavailable")),
                Llm.tool("unsupported", "", rec(), args -> Money.of("USD", "1")),
                Llm.tool("missing", "", rec(), args -> rec("u", UNKNOWN)),
                Llm.tool("text", "", rec(), args -> "plain")));
        var advertised = get(decode(Llm.request(m, "", HELLO).get("body")), "tools");
        assertEquals(encode(rec("type", "function", "function", rec("name", "look-up_2", "description", "Lookup", "parameters", schema))),
                encode(at(advertised, 0)));
        var aw = get(decode(Llm.request(Llm.withTools(A, List.of(tool)), "", HELLO).get("body")), "tools");
        assertEquals(List.of("name", "description", "input_schema"), List.copyOf(((Map<?, ?>) at(aw, 0)).keySet()));
        refusal("expects an array", () -> Llm.withTools(O, 1));
        refusal("must be a record", () -> Llm.withTools(O, List.of(1)));
        refusal("duplicate tool name", () -> Llm.withTools(O, List.of(tool, tool)));
        refusal("1-64 chars", () -> Llm.tool("x!".repeat(33), "", rec(), (Object) 1));
        refusal("string description", () -> Llm.tool("x", 1, rec(), (Object) 1));
        refusal("record parameter schema", () -> Llm.tool("x", "", 1, (Object) 1));
        refusal("callable function value", () -> Llm.tool("x", "", rec(), (Object) 1));
        var p = openai(rec("tool_calls", List.of(call("1", "look-up_2", "{\"n\":3.0,\"flag\":true}"), call("2", "look-up_2", "\""),
                call("3", "look-up_2", "[]"), call("4", "never", Map.of()), call("5", "look-up_2", " "),
                call("6", "look-up_2", "{\"n\":3.5}"), call("7", "look-up_2", "{\"n\":3,\"flag\":0}"),
                call("8", "controlled", NOTHING), call("9", "unsupported", rec()), call("10", "missing", rec()), call("11", "text", rec()))));
        var calls = Llm.toolCalls(Llm.answer(m, success(p)));
        var out = Llm.executeTools(m, calls);
        assertEquals(List.of("{\"echo\":3,\"empty\":null}", "malformed tool arguments (not valid JSON)", "tool arguments must be a JSON object",
                "unknown tool 'never'", "invalid arguments: missing required field 'n'", "invalid arguments: field 'n' should be integer",
                "invalid arguments: field 'flag' should be boolean", "unavailable", "tool result is not serializable", "null", "plain"),
                out.stream().map(r -> r.get("content")).toList());
        assertEquals(List.of(false, true, true, true, true, true, true, true, true, false, false), out.stream().map(r -> r.get("is_error")).toList());
        assertEquals(List.of("id", "name", "content", "is_error"), List.copyOf(out.get(0).keySet()));
        assertEquals(List.of(), Llm.toolCalls(NOTHING));
        assertEquals(List.of(), Llm.executeTools(m, List.of()));
    }

    @Test void l14ToolLoopKeepsOrderAndCapsBeforeCallingToolAgain() {
        var runs = new AtomicInteger();
        var tool = Llm.tool("look", "", rec(), args -> { runs.incrementAndGet(); return "answer"; });
        for (var handle : List.of(A, O)) {
            boolean anth = Llm.isAnthropic(handle);
            Object trigger = anth ? rec("content", List.of(rec("type", "tool_use", "id", "i", "name", "look", "input", rec())))
                    : openai(rec("role", "assistant", "content", NOTHING, "tool_calls", List.of(call("i", "look", "{}"))));
            Object finalReply = anth ? rec("content", List.of(rec("type", "text", "text", "done"))) : openai(rec("content", "done"));
            var requests = new AtomicInteger();
            var m = Llm.withTransport(Llm.withTools(handle, List.of(tool)), (h, q) -> {
                if (requests.getAndIncrement() == 0) return success(trigger);
                var turns = array(get(decode(q.get("body")), "messages"));
                assertEquals("assistant", get(turns.get(1), "role"));
                assertEquals(anth ? "user" : "tool", get(turns.get(2), "role"));
                assertEquals("answer", anth ? get(at(get(turns.get(2), "content"), 0), "content") : get(turns.get(2), "content"));
                return success(finalReply);
            });
            var out = Llm.runTools(m, "", HELLO);
            assertEquals("done", out.get("text"));
            assertEquals(1, out.get("rounds"));
            assertEquals(3, array(out.get("messages")).size());
        }
        var looping = Llm.withMaxToolRounds(replayFixture(Llm.withTools(O, List.of(tool)),
                openai(rec("role", "assistant", "content", NOTHING, "tool_calls", List.of(call("i", "look", "{}"))))), 1);
        refusal("exceeded 1 rounds", () -> Llm.runTools(looping, "", HELLO));
        assertEquals(3, runs.get());
        assertEquals(0, Llm.runTools(replayFixture(O, openai(rec("content", ""))), "", List.of()).get("rounds"));
        refusal("expects a number", () -> Llm.withMaxToolRounds(O, "1"));
        refusal("at least 1", () -> Llm.withMaxToolRounds(O, 0));
    }

    @Test void l4DefaultJdkTransportUsesLoopbackHttp() throws Exception {
        var captured = new AtomicReference<List<String>>();
        var server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/v1/chat/completions", exchange -> {
            try (exchange) {
                byte[] body = exchange.getRequestBody().readAllBytes();
                if (new String(body, StandardCharsets.UTF_8).contains("too large")) {
                    exchange.sendResponseHeaders(200, 0);
                    byte[] chunk = new byte[1024 * 1024];
                    for (int i = 0; i < 33; i++) exchange.getResponseBody().write(chunk);
                    return;
                }
                captured.set(List.of(exchange.getRequestMethod(), exchange.getRequestHeaders().getFirst("content-type"),
                        new String(body, StandardCharsets.UTF_8)));
                byte[] reply = "{\"choices\":[{\"message\":{\"content\":\"local answer\"}}]}".getBytes(StandardCharsets.UTF_8);
                exchange.sendResponseHeaders(200, reply.length);
                exchange.getResponseBody().write(reply);
            }
        });
        server.start();
        try {
            var local = Llm.local("http://127.0.0.1:" + server.getAddress().getPort(), "test");
            assertEquals("local answer", Llm.ask(update(local, "timeout", new GbDuration(0, 0, 0, 0, 0, 0, 10)), "", "hello"));
            assertEquals(List.of("POST", "application/json", "{\"model\":\"test\",\"temperature\":0,\"max_tokens\":1024,\"messages\":[{\"role\":\"user\",\"content\":\"hello\"}]}"),
                    captured.get());
            refusal("exceeds the 32 MiB limit", () -> Llm.ask(local, "", "too large"));
            refusal("timeout must be more than 0", () -> Llm.ask(update(local, "timeout", 0), "", "hello"));
        } finally {
            server.stop(0);
        }
    }
}
