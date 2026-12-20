package org.gbasic.migration.stdlib;

import org.gbasic.migration.runtime.GbNumber;
import org.gbasic.migration.runtime.Money;

import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;

import static org.gbasic.migration.runtime.GbPrint.Missing.NOTHING;
import static org.gbasic.migration.runtime.GbPrint.Missing.UNKNOWN;
import static org.gbasic.migration.stdlib.LlmValues.*;

public final class Llm {
    private static final List<String> USAGE = List.of("input", "output", "cache_read", "cache_write");
    private static final List<String> PARTS = List.of("text", "tool_call", "tool_result");
    private Llm() {}

    @FunctionalInterface
    public interface HttpTransport {
        /** Receives the ordered retry request; returns status, headers and body. */
        Map<String, ?> send(Map<String, ?> model, Map<String, Object> request);
    }

    @FunctionalInterface
    public interface Sleeper { void sleep(double seconds); }

    @FunctionalInterface
    public interface ToolFunction {
        Object apply(Map<String, Object> arguments);

        /** Override with the source function name when replaying native tool fixtures. */
        default String replayName() { return "anonymous"; }
    }

    public static final class ProviderException extends IllegalArgumentException {
        private final Map<String, Object> details;

        ProviderException(String message, Object status, String reason, String kind, Object body) {
            super(message);
            details = rec("message", message, "source", "llm", "status", status, "reason", reason, "kind", kind, "body", body);
        }

        public Map<String, Object> details() { return details; }
    }

    private static Map<String, Object> handle(String format, Object url, Object model, Object key, boolean keyless, String env) {
        return rec("format", format, "base_url", url, "model", model, "key", key, "keyless", keyless, "env_var", env,
                "temperature", 0, "max_tokens", 1024, "timeout", 60, "retries", 3, "offline_dir", UNKNOWN,
                "replay_dir", UNKNOWN, "embed_model", UNKNOWN, "volatile", List.of(), "transport", UNKNOWN,
                "sleep_fn", UNKNOWN, "tools", UNKNOWN, "max_tool_rounds", 8, "prices", UNKNOWN);
    }

    public static Map<String, Object> anthropic(Object model, Object key) {
        return handle("anthropic", "https://api.anthropic.com", model, key, false, "ANTHROPIC_API_KEY");
    }
    public static Map<String, Object> openai(Object model, Object key) {
        return handle("openai", "https://api.openai.com", model, key, false, "OPENAI_API_KEY");
    }
    public static Map<String, Object> local(Object baseUrl, Object model) { return handle("openai", baseUrl, model, "", true, ""); }
    public static Map<String, Object> offline(Map<String, ?> m, Object dir) {
        return update(m, "offline_dir", dir instanceof Path p ? p.toString() : dir);
    }
    public static Map<String, Object> replay(Map<String, ?> m, Object dir) {
        return update(m, "replay_dir", dir instanceof Path p ? p.toString() : dir);
    }
    public static Map<String, Object> withTransport(Map<String, ?> m, HttpTransport fn) { return update(m, "transport", fn); }
    public static Map<String, Object> withSleep(Map<String, ?> m, Sleeper fn) { return update(m, "sleep_fn", fn); }
    public static Map<String, Object> withTools(Map<String, ?> m, Object tools) { return update(m, "tools", LlmTools.registry(tools)); }
    public static Map<String, Object> withMaxToolRounds(Map<String, ?> m, Object n) {
        if (!numeric(n)) throw error("llm: with_max_tool_rounds expects a number");
        if (dbl(n) < 1) throw error("llm: with_max_tool_rounds expects at least 1");
        return update(m, "max_tool_rounds", n);
    }
    public static Map<String, Object> withEmbedModel(Map<String, ?> m, Object name) {
        if (!(name instanceof String)) throw error("llm: with_embed_model expects a model name");
        return update(m, "embed_model", name);
    }
    public static Map<String, Object> withVolatile(Map<String, ?> m, Object paths) {
        if (!(paths instanceof List<?> list)) throw error("llm: with_volatile expects an array of dotted paths");
        if (list.stream().anyMatch(p -> !(p instanceof String))) throw error("llm: every volatile path must be a string");
        return update(m, "volatile", paths);
    }
    public static Map<String, Object> withPrices(Map<String, ?> m, Object prices) {
        if (!(prices instanceof Map<?, ?> table)) throw error("llm.with_prices expects a record of prices by model name, such as "
                + "{ \"claude-opus-5-5\": { input: {USD}5, output: {USD}25 } }");
        table.values().forEach(Llm::checkPrice);
        return update(m, "prices", prices);
    }

    static boolean isAnthropic(Map<String, ?> m) { return "anthropic".equals(field(m, "format")); }

    private static String resolveKey(Map<String, ?> m) {
        if (RulesData.truth(field(m, "keyless"))) return "";
        Object key = field(m, "key");
        if (nonempty(key)) return (String) key;
        String env = str(field(m, "env_var"));
        String found = System.getenv(env);
        if (found != null && !found.isEmpty()) return found;
        throw error("llm: no API key — pass one to llm." + str(field(m, "format")) + "() or set " + env);
    }

    private static String endpoint(Map<String, ?> m) {
        return str(field(m, "base_url")) + (isAnthropic(m) ? "/v1/messages" : "/v1/chat/completions");
    }

    private static Map<String, Object> headers(Map<String, ?> m, String key) {
        var h = row("content-type", "application/json");
        if (isAnthropic(m)) {
            h.put("x-api-key", key);
            h.put("anthropic-version", "2023-06-01");
        } else if (!key.isEmpty()) h.put("authorization", "Bearer " + key);
        return Collections.unmodifiableMap(h);
    }

    private static String body(Map<String, ?> m, Object system, Object messages, boolean counting) {
        var out = row("model", field(m, "model"));
        if (isAnthropic(m)) {
            if (!counting) {
                out.put("max_tokens", field(m, "max_tokens"));
                out.put("temperature", field(m, "temperature"));
            }
            if (nonempty(system)) out.put("system", system);
            out.put("messages", toWire(m, messages));
        } else {
            List<Object> turns = new ArrayList<>();
            if (nonempty(system)) turns.add(rec("role", "system", "content", system));
            turns.addAll(toWire(m, messages));
            out.put("temperature", field(m, "temperature"));
            out.put("max_tokens", field(m, "max_tokens"));
            out.put("messages", turns);
        }
        if (field(m, "tools") instanceof List<?> tools) out.put("tools", LlmTools.toolsWire(m, tools));
        return encode(out);
    }

    public static Map<String, Object> request(Map<String, ?> m, Object system, Object messages) {
        return rec("method", "POST", "url", endpoint(m), "headers", headers(m, resolveKey(m)),
                "body", body(m, system, messages, false), "timeout", field(m, "timeout"));
    }

    public static Map<String, Object> chat(Map<String, ?> m, Object system, Object messages) {
        String key = resolveKey(m), url = endpoint(m);
        var headers = headers(m, key);
        String body = body(m, system, messages, false);
        String canonical = canonicalRequest(m, conversation(m, system, messages, false));
        return answer(m, LlmTransport.send(m, url, headers, body, canonical));
    }

    private static Map<String, Object> conversation(Map<String, ?> m, Object system, Object messages, boolean count) {
        var out = row();
        if (count) out.put("count_tokens", true);
        out.putAll(row("model", field(m, "model"), "system", system, "messages", messages, "tools", field(m, "tools")));
        return out;
    }

    public static Map<String, Object> answer(Map<String, ?> m, Object response) {
        if (!has(response, "status") || !has(response, "body")) throw error("llm.answer: the response is a record with "
                + "\u0060status\u0060 and \u0060body\u0060, as webclient.request answers or { status: h.poll().status, body: h.read().body } from http");
        Object status = field(response, "status"), body = field(response, "body");
        if (!eqCondition(status, 200)) {
            var why = LlmTransport.reason(body);
            throw new ProviderException("llm.answer: the model answered HTTP " + str(status) + ": " + why.reason(),
                    status, why.reason(), why.kind(), body);
        }
        Object d = decode(body);
        Object ch = choice(d);
        boolean a = isAnthropic(m);
        Object text = a ? anthropicText(get(d, "content")) : get(get(ch, "message"), "content");
        var usage = usage(m, get(d, "usage"));
        var out = row("raw", d, "model", get(d, "model"), "text", text, "usage", usage,
                "stop_reason", a ? get(d, "stop_reason") : get(ch, "finish_reason"), "tool_calls", LlmTools.extract(m, d));
        if (field(m, "prices") instanceof Map<?, ?> table) out.put("cost", cost(usage, get(table, (String) field(m, "model"))));
        return Collections.unmodifiableMap(out);
    }

    static Object choice(Object raw) { return at(get(raw, "choices"), 0); }

    private static Object anthropicText(Object v) {
        if (!(v instanceof List<?> blocks)) return UNKNOWN;
        var text = new StringBuilder();
        for (Object b : blocks) if (eqCondition(get(b, "type"), "text")) text.append(str(get(b, "text")));
        return text.toString();
    }

    private static Map<String, Object> usage(Map<String, ?> m, Object u) {
        if (!(u instanceof Map<?, ?>)) return rec("input", UNKNOWN, "output", UNKNOWN, "cache_read", UNKNOWN, "cache_write", UNKNOWN);
        if (isAnthropic(m)) return rec("input", get(u, "input_tokens"), "output", get(u, "output_tokens"),
                "cache_read", countOrZero(u, "cache_read_input_tokens"), "cache_write", countOrZero(u, "cache_creation_input_tokens"));
        Object cached = countOrZero(get(u, "prompt_tokens_details"), "cached_tokens");
        return rec("input", math("-", get(u, "prompt_tokens"), cached), "output", get(u, "completion_tokens"),
                "cache_read", cached, "cache_write", 0);
    }

    private static Object countOrZero(Object u, String key) {
        Object v = get(u, key);
        return absent(v) ? 0 : v;
    }

    public static Object ask(Map<String, ?> m, Object system, Object prompt) {
        return chat(m, system, List.of(user(prompt))).get("text");
    }

    private static Map<String, Object> user(Object body) { return rec("role", "user", "content", body); }

    public static Object askJson(Map<String, ?> m, Object system, Object prompt) {
        Object reply = ask(m, system, prompt);
        Object parsed = parseOrUnknown(reply);
        if (parsed != UNKNOWN) return parsed;
        return parseOrUnknown(chat(m, system, List.of(user(prompt), rec("role", "assistant", "content", reply),
                user("Your previous reply was not valid JSON. Reply with ONLY the JSON value — no prose, no markdown fences."))).get("text"));
    }

    public static Object countTokens(Map<String, ?> m, Object system, Object messages) {
        if (!isAnthropic(m)) throw error("llm.count_tokens: only Anthropic's API counts a request's tokens; an OpenAI-style "
                + "endpoint has no count endpoint, so a request's tokens are known from its response's usage");
        String key = resolveKey(m);
        String data = body(m, system, messages, true);
        var r = LlmTransport.send(m, str(field(m, "base_url")) + "/v1/messages/count_tokens", headers(m, key), data,
                canonicalRequest(m, conversation(m, system, messages, true)));
        Object n = get(decode(field(r, "body")), "input_tokens");
        if (!numeric(n)) throw error("llm.count_tokens: the response gave no input_tokens");
        return n;
    }

    public static List<?> embed(Map<String, ?> m, Object texts) {
        if (!(texts instanceof List<?> batch)) throw error("llm: embed expects an array of texts (batch is the primitive; one text is [text])");
        if (batch.isEmpty()) throw error("llm: embed was given nothing to embed");
        if (batch.stream().anyMatch(t -> !(t instanceof String))) throw error("llm: embed expects strings");
        if (isAnthropic(m)) throw error("llm: Anthropic has no embeddings endpoint; use llm.openai or llm.local "
                + "(an OpenAI-compatible server) for embeddings");
        Object model = field(m, "embed_model");
        if (model == UNKNOWN) throw error("llm: embed needs an embedding model -- it is a different model from the chat one "
                + "(llm.with_embed_model(m, \"text-embedding-3-small\"))");
        String key = resolveKey(m);
        var req = rec("model", model, "input", texts);
        var r = LlmTransport.send(m, str(field(m, "base_url")) + "/v1/embeddings", headers(m, key), encode(req), canonicalRequest(m, req));
        Object parsed = parseOrUnknown(field(r, "body"));
        if (parsed == UNKNOWN) throw error("llm: the embeddings response was not JSON");
        if (!(get(parsed, "data") instanceof List<?> data)) throw error("llm: the embeddings response carried no data array");
        if (data.size() != batch.size()) throw error("llm: asked for " + batch.size() + " embeddings and got " + data.size());
        List<Object> out = new ArrayList<>(Collections.nCopies(batch.size(), UNKNOWN));
        for (Object row : data) {
            Object index = get(row, "index"), vector = get(row, "embedding");
            if (!numeric(index)) throw error("llm: an embeddings row carried no index, so its text cannot be identified");
            double i = dbl(index);
            if (i < 0 || i >= batch.size()) throw error("llm: an embeddings row claims index " + str(index) + ", outside the batch");
            if (!(vector instanceof List<?>)) throw error("llm: the embedding at index " + str(index) + " is not an array");
            out.set((int) i, vector);
        }
        if (out.contains(UNKNOWN)) throw error("llm: the provider returned no embedding for one of the texts");
        return List.copyOf(out);
    }

    public static Map<String, Object> text(Object text) { return rec("kind", "text", "text", text, "raw", UNKNOWN); }
    public static Map<String, Object> toolCall(Object id, Object name, Object args) {
        return rec("kind", "tool_call", "id", id, "name", name, "args", snapshot(args), "raw", UNKNOWN);
    }
    public static Map<String, Object> toolResult(Object id, Object content, Object isError) {
        return rec("kind", "tool_result", "id", id, "content", snapshot(content), "is_error", isError, "raw", UNKNOWN);
    }
    public static Map<String, Object> message(Object role, Object parts) {
        if (!(role instanceof String)) throw error("llm: a message needs a role");
        if (!(parts instanceof List<?> list)) throw error("llm: message '" + role
                + "' needs an array of parts (use llm.text, llm.tool_call, llm.tool_result)");
        for (Object p : list) {
            if (!(p instanceof Map<?, ?>)) throw error("llm: every part of message '" + role + "' must be a record");
            if (!has(p, "kind")) throw error("llm: a part of message '" + role + "' has no kind");
            Object k = field(p, "kind");
            if (k == UNKNOWN) throw error("unknown cannot be used as a condition");
            if (!PARTS.contains(k)) throw error("llm: unknown part kind '" + str(k) + "'; use text, tool_call or tool_result");
        }
        return rec("role", role, "parts", snapshot(parts));
    }

    public static List<?> partsOf(Object msg) {
        if (get(msg, "parts") instanceof List<?> parts) return parts;
        if (!(msg instanceof Map<?, ?>)) return List.of();
        Object c = get(msg, "content");
        if (eqCondition(get(msg, "role"), "tool")) return List.of(update(toolResult(get(msg, "tool_call_id"),
                c instanceof String ? c : encode(c), false), "raw", msg));
        List<Object> out = new ArrayList<>();
        if (nonempty(c)) out.add(text(c));
        if (c instanceof List<?> a) for (Object b : a) {
            Object type = get(b, "type");
            if (type == UNKNOWN) throw error("unknown cannot be used as a condition");
            switch (str(type)) {
                case "text" -> out.add(rec("kind", "text", "text", get(b, "text"), "raw", b));
                case "tool_use" -> out.add(anthropicCall(b));
                case "tool_result" -> {
                    Object content = get(b, "content");
                    if (content instanceof List<?>) content = anthropicText(content);
                    Object isError = get(b, "is_error");
                    out.add(rec("kind", "tool_result", "id", get(b, "tool_use_id"), "content", content,
                            "is_error", isError == UNKNOWN ? UNKNOWN : Boolean.TRUE.equals(isError) || eqNum(isError, 1), "raw", b));
                }
                default -> { }
            }
        }
        addOpenaiCalls(out, get(msg, "tool_calls"));
        return List.copyOf(out);
    }

    private static Map<String, Object> anthropicCall(Object b) {
        return rec("kind", "tool_call", "id", get(b, "id"), "name", get(b, "name"), "args", get(b, "input"), "raw", b);
    }

    private static void addOpenaiCalls(List<Object> parts, Object calls) {
        if (calls instanceof List<?> list) for (Object call : list) {
            Object fn = get(call, "function");
            var args = LlmTools.callArgs(get(fn, "arguments"));
            var p = rec("kind", "tool_call", "id", get(call, "id"), "name", get(fn, "name"), "args", args.value(), "raw", call);
            parts.add(args.message() == null ? p : update(p, "args_error", args.message()));
        }
    }

    public static String textOf(Object msg) {
        var out = new StringBuilder();
        for (Object p : partsOf(msg)) if ("text".equals(field(p, "kind"))) out.append(str(field(p, "text")));
        return out.toString();
    }

    public static List<?> toWire(Map<String, ?> m, Object messages) {
        List<Object> out = new ArrayList<>();
        for (Object msg : array(messages)) {
            if (!(get(msg, "parts") instanceof List<?> parts)) out.add(msg);
            else if (isAnthropic(m)) out.add(rec("role", field(msg, "role"), "content", parts.stream().map(Llm::wirePart).toList()));
            else wireOpenai(msg, parts, out);
        }
        return List.copyOf(out);
    }

    private static Object wirePart(Object p) {
        Object raw = field(p, "raw");
        if (raw instanceof Map<?, ?>) return raw;
        return switch (str(field(p, "kind"))) {
            case "text" -> rec("type", "text", "text", field(p, "text"));
            case "tool_call" -> rec("type", "tool_use", "id", field(p, "id"), "name", field(p, "name"), "input", field(p, "args"));
            default -> LlmTools.anthropicResult(p);
        };
    }

    private static void wireOpenai(Object msg, List<?> parts, List<Object> out) {
        var said = new StringBuilder();
        List<Object> calls = new ArrayList<>(), results = new ArrayList<>();
        for (Object p : parts) switch (str(field(p, "kind"))) {
            case "text" -> said.append(str(field(p, "text")));
            case "tool_call" -> {
                Object raw = field(p, "raw");
                calls.add(raw instanceof Map<?, ?> ? raw : rec("id", field(p, "id"), "type", "function",
                        "function", rec("name", field(p, "name"), "arguments", encode(field(p, "args")))));
            }
            case "tool_result" -> results.add(LlmTools.openaiResult(p));
            default -> { }
        }
        if (!said.isEmpty() || !calls.isEmpty()) {
            var head = rec("role", field(msg, "role"), "content", said.toString());
            out.add(calls.isEmpty() ? head : update(head, "tool_calls", calls));
        }
        out.addAll(results);
    }

    public static Map<String, Object> fromResponse(Map<String, ?> m, Object response) {
        List<Object> out = new ArrayList<>();
        Object raw = field(response, "raw");
        if (isAnthropic(m)) {
            if (get(raw, "content") instanceof List<?> list) for (Object b : list) {
                Object type = get(b, "type");
                if (eqCondition(type, "text")) out.add(rec("kind", "text", "text", get(b, "text"), "raw", b));
                if (eqCondition(type, "tool_use")) out.add(anthropicCall(b));
            }
        } else {
            Object msg = get(choice(raw), "message"), content = get(msg, "content");
            if (nonempty(content)) out.add(text(content));
            addOpenaiCalls(out, get(msg, "tool_calls"));
        }
        return rec("role", "assistant", "parts", List.copyOf(out));
    }

    public static String canonicalRequest(Map<String, ?> m, Object request) {
        Object v = request;
        if (field(m, "volatile") instanceof List<?> list) for (Object path : list) {
            v = strip(v, str(path).split("\\.", -1), 0);
        }
        var out = new StringBuilder();
        canonical(v, out);
        return out.toString();
    }

    private static Object strip(Object v, String[] segs, int i) {
        String seg = segs[i];
        boolean last = i == segs.length - 1;
        if (v instanceof Map<?, ?> m && m.containsKey(seg)) {
            var out = row();
            m.forEach((k, item) -> {
                if (!seg.equals(k)) out.put((String) k, item);
                else if (!last) out.put(seg, strip(item, segs, i + 1));
            });
            return out;
        }
        if (v instanceof List<?> a) {
            double n;
            try { n = GbNumber.parse(trim(seg)).doubleValue(); }
            catch (NumberFormatException e) { throw error("number conversion failed: invalid numeric string"); }
            List<Object> out = new ArrayList<>();
            for (int j = 0; j < a.size(); j++) {
                if (j != n) out.add(a.get(j));
                else if (!last) out.add(strip(a.get(j), segs, i + 1));
            }
            return out;
        }
        return v;
    }

    private static void canonical(Object v, StringBuilder out) {
        if (v instanceof Map<?, ?> m) {
            out.append('{');
            boolean first = true;
            var keys = m.keySet().stream().map(String.class::cast).filter(k -> !k.equals("raw"))
                    .sorted((a, b) -> Arrays.compareUnsigned(a.getBytes(StandardCharsets.UTF_8), b.getBytes(StandardCharsets.UTF_8))).toList();
            for (String key : keys) {
                if (!first) out.append(',');
                out.append(key).append(':');
                canonical(m.get(key), out);
                first = false;
            }
            out.append('}');
        } else if (v instanceof List<?> a) {
            out.append('[');
            for (int i = 0; i < a.size(); i++) {
                if (i != 0) out.append(',');
                canonical(a.get(i), out);
            }
            out.append(']');
        } else if (v instanceof String s) out.append('s').append(length(s)).append(':').append(s);
        else out.append(str(v));
    }

    public static String fingerprint(Map<String, ?> m, Object request) { return hash(canonicalRequest(m, request)); }

    static String hash(String canonical) {
        int h = 0x811c9dc5;
        byte[] bytes = canonical.getBytes(StandardCharsets.UTF_8);
        // stdlib/llm.bas:974-989 uses a character count to bound its byte walk.
        int n = length(canonical);
        for (int i = 0; i < n; i++) h = (h ^ (bytes[i] & 255)) * 0x01000193;
        return String.format("%08x", h);
    }

    private static void checkPrice(Object price) {
        if (!(price instanceof Map<?, ?> rates)) throw error("llm.cost: a price is a record of money per million tokens, such as "
                + "{ input: {USD}3, output: {USD}15 }, not " + kind(price));
        String currency = null;
        for (var rate : rates.entrySet()) {
            Object k = rate.getKey(), v = rate.getValue();
            if (!USAGE.contains(k)) throw error("llm.cost: unknown price '" + k + "' (the prices are: input, output, cache_read, cache_write)");
            if (!(v instanceof Money m)) throw error("llm.cost: the " + k + " price must be money per million tokens, such as {USD}3, not " + kind(v));
            if (m.units() < 0) throw error("llm.cost: the " + k + " price is negative");
            if (currency == null) currency = m.currency().code();
            else if (!currency.equals(m.currency().code())) throw error("llm.cost: the prices are in " + currency + " and "
                    + m.currency().code() + "; a price is in one currency");
        }
    }

    public static Object cost(Object usage, Object price) {
        if (price == UNKNOWN) return UNKNOWN;
        checkPrice(price);
        if (!(usage instanceof Map<?, ?>)) throw error("llm.cost: usage is a record { input, output, cache_read, cache_write }, not " + kind(usage));
        Object total = UNKNOWN;
        for (String k : USAGE) {
            if (has(usage, k) && get(usage, k) == UNKNOWN) return UNKNOWN;
            Object n = countOrZero(usage, k);
            if (eqCondition(n, 0)) continue;
            Object rate = get(price, k);
            if (rate == UNKNOWN) return UNKNOWN;
            Object part = math("*", rate, n);
            total = total == UNKNOWN ? part : math("+", total, part);
        }
        if (total != UNKNOWN) return math("/", total, 1000000);
        var values = ((Map<?, ?>) price).values();
        return values.isEmpty() ? UNKNOWN : math("*", values.iterator().next(), 0);
    }

    public static Map<String, Object> addUsage(Object a, Object b) {
        var out = row();
        for (String k : USAGE) {
            Object x = get(a, k), y = get(b, k);
            out.put(k, math("+", !has(a, k) || x == NOTHING ? 0 : x, !has(b, k) || y == NOTHING ? 0 : y));
        }
        return Collections.unmodifiableMap(out);
    }

    public static Map<String, Object> tool(Object name, Object description, Object schema, ToolFunction fn) {
        return tool(name, description, schema, (Object) fn);
    }
    public static Map<String, Object> tool(Object name, Object description, Object schema, Object fn) {
        var t = rec("name", name, "description", description, "schema", snapshot(schema), "fn", fn);
        LlmTools.check(t);
        return t;
    }
    public static Map<String, Object> toolError(Object message) { return rec("error", message); }
    public static List<?> toolCalls(Object response) {
        return get(response, "tool_calls") instanceof List<?> calls ? calls : List.of();
    }
    public static List<Map<String, Object>> executeTools(Map<String, ?> m, Object calls) { return LlmTools.execute(m, calls); }
    public static List<?> appendToolResults(Map<String, ?> m, Object msgs, Object resp, Object results) {
        return LlmTools.appendResults(m, msgs, resp, results);
    }
    public static Map<String, Object> runTools(Map<String, ?> m, Object system, Object messages) {
        List<?> msgs = List.copyOf(array(messages));
        int rounds = 0;
        while (true) {
            var r = chat(m, system, msgs);
            var calls = toolCalls(r);
            if (calls.isEmpty()) return update(update(r, "rounds", rounds), "messages", msgs);
            Object cap = field(m, "max_tool_rounds");
            if (rounds >= dbl(cap)) throw error("llm: tool loop exceeded " + str(cap) + " rounds");
            msgs = appendToolResults(m, msgs, r, executeTools(m, calls));
            rounds++;
        }
    }
}
