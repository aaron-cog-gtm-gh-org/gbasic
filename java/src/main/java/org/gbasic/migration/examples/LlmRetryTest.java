package org.gbasic.migration.examples;

import java.util.List;
import java.util.Map;

import org.gbasic.migration.stdlib.Llm;

import static org.gbasic.migration.runtime.GbPrint.format;
import static org.gbasic.migration.runtime.GbPrint.print;

public final class LlmRetryTest {
    private LlmRetryTest() {}

    public static void main(String[] args) {
        var model = Llm.withTransport(Llm.anthropic("claude-sonnet-4-6", "sk-test"),
                (m, req) -> flaky((int) req.get("attempt")));
        model = Llm.withSleep(model, seconds -> print("backoff " + format(seconds) + "s"));

        var response = Llm.chat(model, "sys", List.of(Map.of("role", "user", "content", "go")));
        var usage = (Map<?, ?>) response.get("usage");
        print("result text: " + format(response.get("text")));
        print("usage in=" + format(usage.get("input")) + " out=" + format(usage.get("output")));
    }

    static Map<String, Object> flaky(int attempt) {
        return switch (attempt) {
            case 0 -> Map.of("status", 500, "headers", Map.of(), "body", "");
            case 1 -> Map.of("status", 503, "headers", Map.of("Retry-After", "5"), "body", "");
            default -> Map.of("status", 200, "headers", Map.of(), "body",
                    """
                    {"model":"claude-sonnet-4-6","content":[{"type":"text","text":"done"}],"usage":{"input_tokens":3,"output_tokens":2},"stop_reason":"end_turn"}\
                    """);
        };
    }
}
