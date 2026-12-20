package org.gbasic.migration.examples;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.gbasic.migration.runtime.GbCodec;
import org.gbasic.migration.stdlib.Llm;

import static org.gbasic.migration.runtime.GbPrint.Missing.NOTHING;
import static org.gbasic.migration.runtime.GbPrint.format;
import static org.gbasic.migration.runtime.GbPrint.print;

public final class LlmToolsTest {
    private static final String SYSTEM = "sys";
    private static final String ANTHROPIC = "claude-sonnet-4-6";
    private static final String OPENAI = "gpt-4o";
    private static final String FINAL = "Customer 42 is Ada Lovelace.";
    private static final String NAMING_TOOL = "I would call get_customer({id: 42}) now.";
    private static final String CUSTOMER = "get_customer";
    private static final String BALANCE = "get_balance";
    private static final List<Map<String, Object>> MESSAGES =
            List.of(record("role", "user", "content", "Who is customer 42?"));

    private LlmToolsTest() {}

    public static void main(String[] args) {
        var schema = record("type", "object", "properties", Map.of("id", Map.of("type", "integer")),
                "required", List.of("id"));
        Llm.ToolFunction getCustomer = a -> record("id", a.get("id"), "name", "Ada Lovelace");
        var tools = List.of(
                Llm.tool(CUSTOMER, "Retrieve a customer record", schema, getCustomer),
                Llm.tool(BALANCE, "Retrieve a balance", schema, a -> record("id", a.get("id"), "balance", 1200)),
                Llm.tool("explode", "Always fails", schema, a -> Llm.toolError("no such customer")),
                Llm.tool("unserializable", "Returns a live value", schema, a -> Map.of("fn", getCustomer)));
        var a = Llm.withTools(Llm.anthropic(ANTHROPIC, "sk-ant-test"), tools);
        var o = Llm.withTools(Llm.openai(OPENAI, "sk-oai-test"), tools);

        print("== tool definitions -> request payload (anthropic) ==");
        print(body(a, MESSAGES));
        print("== tool definitions -> request payload (openai) ==");
        print(body(o, MESSAGES));

        String anthOne = anthReply(ANTHROPIC, 10, 5, "tool_use", anthCall("toolu_1", CUSTOMER, Map.of("id", 42)));
        String oaiOne = oaiCalls(5, oaiCall("call_1", CUSTOMER, "{\"id\":42}"));

        print("== provider response -> normalized calls (anthropic) ==");
        var ra = chatScripted(a, anthOne);
        showCalls(Llm.toolCalls(ra));
        print("== provider response -> normalized calls (openai) ==");
        var ro = chatScripted(o, oaiOne);
        showCalls(Llm.toolCalls(ro));

        print("== tool results -> continuation payload (anthropic) ==");
        print(body(a, Llm.appendToolResults(a, MESSAGES, ra, Llm.executeTools(a, Llm.toolCalls(ra)))));
        print("== tool results -> continuation payload (openai) ==");
        print(body(o, Llm.appendToolResults(o, MESSAGES, ro, Llm.executeTools(o, Llm.toolCalls(ro)))));

        String anthFinal = anthReply(ANTHROPIC, 20, 6, "end_turn", record("type", "text", "text", FINAL));
        String oaiFinal = oaiReply(20, 6, "stop", record("role", "assistant", "content", FINAL));

        print("== run_tools: single call then final answer (anthropic) ==");
        showFinal(runScripted(a, anthOne, anthFinal));
        print("== run_tools: single call then final answer (openai) ==");
        showFinal(runScripted(o, oaiOne, oaiFinal));

        print("== multiple tool calls in one assistant turn (anthropic) ==");
        executeAndShow(a, anthReply(ANTHROPIC, 10, 9, "tool_use",
                anthCall("toolu_a", CUSTOMER, Map.of("id", 1)), anthCall("toolu_b", BALANCE, Map.of("id", 2))));
        print("== multiple tool calls in one assistant turn (openai) ==");
        executeAndShow(o, oaiCalls(9, oaiCall("call_a", CUSTOMER, "{\"id\":1}"),
                oaiCall("call_b", BALANCE, "{\"id\":2}")));

        print("== run_tools: two rounds then final (anthropic) ==");
        var two = runScripted(a, anthOne,
                anthReply(ANTHROPIC, 12, 5, "tool_use", anthCall("toolu_2", BALANCE, Map.of("id", 42))), anthFinal);
        showFinal(two);
        print("transcript turns=" + ((List<?>) two.get("messages")).size());

        print("== no tool calls: plain answer, zero rounds ==");
        var plain = runScripted(a, anthFinal);
        showFinal(plain);
        print("tool_calls=" + Llm.toolCalls(plain).size());

        print("== unknown tool ==");
        executeAndShow(a, failingAnthCall("toolu_x", "drop_tables", Map.of("id", 1)));
        print("== malformed tool arguments (openai: bad JSON string) ==");
        executeAndShow(o, oaiReply(1, 1, "tool_calls", record("role", "assistant", "content", NOTHING,
                "tool_calls", List.of(oaiCall("call_bad", CUSTOMER, "{id: 42}")))));
        print("== missing required field ==");
        executeAndShow(a, failingAnthCall("toolu_m", CUSTOMER, Map.of()));
        print("== wrong argument type ==");
        executeAndShow(a, failingAnthCall("toolu_w", CUSTOMER, Map.of("id", "forty-two")));
        print("== tool reports failure by returning { error: ... } ==");
        executeAndShow(a, failingAnthCall("toolu_e", "explode", Map.of("id", 7)));
        print("== unserializable tool result ==");
        executeAndShow(a, failingAnthCall("toolu_u", "unserializable", Map.of("id", 7)));

        print("== registry is the only authority: text naming a tool is not dispatched ==");
        var named = runScripted(a, anthReply("c", 1, 1, "end_turn", record("type", "text", "text", NAMING_TOOL)));
        print("tool_calls=" + Llm.toolCalls(named).size() + " text=" + format(named.get("text")));
    }

    private static Object body(Map<String, ?> model, List<?> messages) {
        return Llm.request(model, SYSTEM, messages).get("body");
    }

    private static Map<String, Object> chatScripted(Map<String, ?> model, String body) {
        return Llm.chat(Llm.withTransport(model, scripted(body)), SYSTEM, MESSAGES);
    }

    private static Map<String, Object> runScripted(Map<String, ?> model, String... bodies) {
        return Llm.runTools(Llm.withTransport(model, scripted(bodies)), SYSTEM, MESSAGES);
    }

    static Llm.HttpTransport scripted(String... bodies) {
        return new Llm.HttpTransport() {
            private int i;

            @Override
            public Map<String, ?> send(Map<String, ?> model, Map<String, Object> request) {
                return Map.of("status", 200, "headers", Map.of(), "body", bodies[i++]);
            }
        };
    }

    private static void showCalls(List<?> calls) {
        for (Object call : calls) {
            var c = (Map<?, ?>) call;
            print("  id=" + format(c.get("id")) + " name=" + format(c.get("name"))
                    + " args=" + GbCodec.encode(c.get("arguments")));
        }
    }

    private static void executeAndShow(Map<String, ?> model, String payload) {
        for (var r : Llm.executeTools(model, Llm.toolCalls(chatScripted(model, payload)))) {
            print("  id=" + format(r.get("id")) + " name=" + format(r.get("name"))
                    + " is_error=" + format(r.get("is_error")) + " content=" + format(r.get("content")));
        }
    }

    private static void showFinal(Map<String, Object> response) {
        print("text=" + format(response.get("text")) + " rounds=" + format(response.get("rounds")));
    }

    private static Map<String, Object> anthCall(String id, String name, Map<String, ?> arguments) {
        return record("type", "tool_use", "id", id, "name", name, "input", arguments);
    }

    private static String failingAnthCall(String id, String name, Map<String, ?> arguments) {
        return anthReply("c", 1, 1, "tool_use", anthCall(id, name, arguments));
    }

    private static String anthReply(String model, int input, int output, String stop, Object... blocks) {
        return GbCodec.jsonEncode(record("model", model, "content", List.of(blocks),
                "usage", record("input_tokens", input, "output_tokens", output), "stop_reason", stop));
    }

    private static Map<String, Object> oaiCall(String id, String name, String arguments) {
        return record("id", id, "type", "function", "function", record("name", name, "arguments", arguments));
    }

    private static String oaiCalls(int output, Object... calls) {
        return oaiReply(10, output, "tool_calls",
                record("role", "assistant", "content", NOTHING, "tool_calls", List.of(calls)));
    }

    private static String oaiReply(int input, int output, String stop, Map<String, Object> message) {
        return GbCodec.jsonEncode(record("model", OPENAI,
                "choices", List.of(record("message", message, "finish_reason", stop)),
                "usage", record("prompt_tokens", input, "completion_tokens", output)));
    }

    private static Map<String, Object> record(Object... pairs) {
        var record = new LinkedHashMap<String, Object>();
        for (int i = 0; i < pairs.length; i += 2) {
            record.put((String) pairs[i], pairs[i + 1]);
        }
        return record;
    }
}
