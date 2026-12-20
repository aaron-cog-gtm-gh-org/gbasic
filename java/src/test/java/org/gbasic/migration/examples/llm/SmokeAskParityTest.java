package org.gbasic.migration.examples.llm;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import org.gbasic.migration.stdlib.Llm;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SmokeAskParityTest {
    @TempDir Path tmp;

    @ParameterizedTest
    @CsvSource({"default,anthropic", "OpenAI,anthropic", "openai,openai"})
    void smV01AndV02RemoteSelectionFailsWithoutKeys(String arg, String provider) throws Exception {
        // examples/llm/smoke_ask.bas:13–32, stdlib/llm.bas:146–158
        var command = new ArrayList<>(List.of(Path.of(System.getProperty("java.home"), "bin", "java").toString(),
                "-cp", Path.of(System.getProperty("gbasic.repo.root"), "java", "target", "classes").toString(),
                SmokeAsk.class.getName()));
        if (!arg.equals("default")) command.addAll(List.of(arg, "ignored"));
        var stdout = tmp.resolve("stdout");
        var stderr = tmp.resolve("stderr");
        var builder = new ProcessBuilder(command).redirectOutput(stdout.toFile()).redirectError(stderr.toFile());
        for (String key : List.of("ANTHROPIC_API_KEY", "OPENAI_API_KEY",
                "JAVA_TOOL_OPTIONS", "JDK_JAVA_OPTIONS", "_JAVA_OPTIONS")) {
            builder.environment().remove(key);
        }
        var child = builder.start();
        try {
            assertTrue(child.waitFor(15, TimeUnit.SECONDS), "CLI did not exit");
            assertEquals(1, child.exitValue());
        } finally {
            child.destroyForcibly();
        }

        assertEquals("== ask (" + (arg.equals("default") ? "anthropic" : arg) + ") ==\n", Files.readString(stdout));
        String env = provider.equals("openai") ? "OPENAI_API_KEY" : "ANTHROPIC_API_KEY";
        assertEquals("runtime error at examples/llm/../../stdlib/llm.bas:157:9: llm: no API key — pass one to llm."
                + provider + "() or set " + env + "\n", Files.readString(stderr));
    }

    @Test
    void smV03LocalPrintsAskAndSeparateChat() {
        // examples/llm/smoke_ask.bas:21–22,28–38
        var stdout = new ByteArrayOutputStream();
        var stderr = new ByteArrayOutputStream();
        var bodies = new ArrayList<>();
        var calls = new AtomicInteger();
        try (var out = new PrintStream(stdout, true, StandardCharsets.UTF_8);
             var err = new PrintStream(stderr, true, StandardCharsets.UTF_8)) {
            assertEquals(0, SmokeAsk.run(new String[]{"local"}, out, err, model ->
                    Llm.withTransport(model, (m, req) -> {
                        assertEquals("http://localhost:11434/v1/chat/completions", req.get("url"));
                        assertFalse(((Map<?, ?>) req.get("headers")).containsKey("authorization"));
                        bodies.add(req.get("body"));
                        String text = calls.getAndIncrement() == 0 ? "first" : "second";
                        String body = """
                                {"model":"llama3.3:70b","choices":[{"message":{"content":"%s"},"finish_reason":"stop"}],"usage":{"prompt_tokens":4,"completion_tokens":2}}
                                """.formatted(text);
                        return Map.of("status", 200, "headers", Map.of(), "body", body);
                    })));
        }
        assertEquals(2, calls.get());
        assertEquals(bodies.get(0), bodies.get(1));
        assertEquals("""
                == ask (local) ==
                first
                == chat (full response record) ==
                text : second
                usage: in=4 out=2
                stop : stop  model: llama3.3:70b
                """, stdout.toString(StandardCharsets.UTF_8));
        assertEquals("", stderr.toString(StandardCharsets.UTF_8));
    }
}
