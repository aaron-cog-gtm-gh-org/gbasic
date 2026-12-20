package org.gbasic.migration.examples;

import java.io.UncheckedIOException;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.gbasic.migration.stdlib.Llm;

import static org.gbasic.migration.runtime.GbPrint.format;
import static org.gbasic.migration.runtime.GbPrint.print;

public final class LlmAdapterTest {
    private static final String FIXTURES = "examples/fixtures/llm";

    private LlmAdapterTest() {}

    public static void main(String[] args) {
        try {
            run(Path.of(FIXTURES));
        } catch (IllegalArgumentException | UncheckedIOException e) {
            String message = e.getMessage();
            String location = message.startsWith("llm: offline fixture missing")
                    ? " at examples/../stdlib/llm.bas:299:13" : "";
            print(System.err, "runtime error" + location + ": " + message);
            System.exit(1);
        }
    }

    static void run(Path fixtures) {
        var a = Llm.anthropic("claude-sonnet-4-6", "sk-ant-test");
        var o = Llm.openai("gpt-4o", "sk-oai-test");
        String system = "You are a forensic analyst.";
        var user = new LinkedHashMap<String, String>();
        user.put("role", "user");
        user.put("content", "Summarize the accruals.");
        var messages = List.of(user);

        print("== request built (anthropic) ==");
        print(Llm.request(a, system, messages).get("body"));
        print("== request built (openai) ==");
        print(Llm.request(o, system, messages).get("body"));

        a = Llm.offline(a, fixtures);
        o = Llm.offline(o, fixtures);
        var ra = Llm.chat(a, system, messages);
        var ro = Llm.chat(o, system, messages);

        print("== response parsed (anthropic) ==");
        printResponse(ra);
        print("== response parsed (openai) ==");
        printResponse(ro);

        print("== ask (90% case -> string) ==");
        print(Llm.ask(a, system, "Give me one line."));
    }

    private static void printResponse(Map<String, Object> response) {
        var usage = (Map<?, ?>) response.get("usage");
        print("text=" + format(response.get("text")));
        print("usage in=" + format(usage.get("input")) + " out=" + format(usage.get("output")));
        print("stop=" + format(response.get("stop_reason")) + " model=" + format(response.get("model")));
    }
}
