package org.gbasic.migration.examples;

import java.util.List;
import java.util.Map;

import org.gbasic.migration.runtime.GbCodec;
import org.gbasic.migration.stdlib.Llm;

import static org.gbasic.migration.runtime.GbPrint.Missing.UNKNOWN;
import static org.gbasic.migration.runtime.GbPrint.format;
import static org.gbasic.migration.runtime.GbPrint.print;

public final class LlmAskJsonTest {
    private LlmAskJsonTest() {}

    public static void main(String[] args) {
        var base = Llm.anthropic("claude-sonnet-4-6", "sk-test");
        var clean = (Map<?, ?>) Llm.askJson(Llm.withTransport(base,
                (m, req) -> reply("{\"verdict\":\"buy\",\"score\":9}")), "sys", "give verdict");
        print("clean:  verdict=" + format(clean.get("verdict")) + " score=" + format(clean.get("score")));
        var fenced = (Map<?, ?>) Llm.askJson(Llm.withTransport(base,
                (m, req) -> reply("```json\n{\"verdict\":\"sell\",\"score\":2}\n```")), "sys", "give verdict");
        print("fenced: verdict=" + format(fenced.get("verdict")) + " score=" + format(fenced.get("score")));
        var retried = (Map<?, ?>) Llm.askJson(Llm.withTransport(base, (m, req) -> retryOk(req)), "sys", "give verdict");
        print("retry:  ok=" + format(retried.get("ok")) + " (parsed on the corrective retry)");
        Object bad = Llm.askJson(Llm.withTransport(base,
                (m, req) -> reply("I cannot comply, here is prose instead.")), "sys", "give verdict");
        print("garbage: is_unknown=" + (bad == UNKNOWN));
        var list = (List<?>) Llm.askJson(Llm.withTransport(base, (m, req) -> reply("[10, 20, 30]")), "sys", "give list");
        print("list:   count=" + list.size() + " first=" + format(list.get(0)));
    }

    static Map<String, Object> retryOk(Map<String, ?> request) {
        String body = (String) request.get("body");
        return reply(body.contains("not valid JSON") ? "{\"ok\":true}" : "Sure! here you go: {oops not json");
    }

    private static Map<String, Object> reply(String text) {
        String body = GbCodec.encode(Map.of("model", "claude-sonnet-4-6",
                "content", List.of(Map.of("type", "text", "text", text)),
                "usage", Map.of("input_tokens", 1, "output_tokens", 1), "stop_reason", "end_turn"));
        return Map.of("status", 200, "headers", Map.of(), "body", body);
    }
}
