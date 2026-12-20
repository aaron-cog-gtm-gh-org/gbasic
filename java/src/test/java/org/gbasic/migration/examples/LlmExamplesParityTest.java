package org.gbasic.migration.examples;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;

import org.gbasic.migration.runtime.GbCodec;
import org.gbasic.migration.stdlib.Llm;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import static org.gbasic.migration.runtime.GbPrint.format;
import static org.gbasic.migration.runtime.GoldenTestSupport.assertStdout;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LlmExamplesParityTest {
    @TempDir Path tmp;
    private final Path root = Path.of(System.getProperty("gbasic.repo.root")).toAbsolutePath().normalize();

    @Test
    void adV01BothAdaptersUseTrackedFixtures() throws Exception {
        golden("llm_adapter_test", LlmAdapterTest.class,
                ignored -> LlmAdapterTest.run(root.resolve("examples/fixtures/llm")));
    }

    @Test
    void adV02MissingFixtureStopsAfterRequestBodies() throws Exception {
        var result = run(LlmAdapterTest.class, tmp);
        var firstFourLines = Files.readAllLines(root.resolve("examples/llm_adapter_test.out")).subList(0, 4);
        assertEquals(String.join("\n", firstFourLines) + "\n", result.out());
        assertEquals("runtime error at examples/../stdlib/llm.bas:299:13: llm: offline fixture missing "
                + "(expected examples/fixtures/llm/anthropic_response.json)\n", result.err());
        assertEquals(1, result.status());
    }

    @Test
    void jsV01StructuredOutput() throws Exception {
        golden("llm_ask_json_test", LlmAskJsonTest.class, LlmAskJsonTest::main);
    }

    @Test
    void jsV02CorrectiveInstructionDeterminesFixtureReply() {
        // examples/llm_ask_json_test.bas:59–65
        var model = Llm.anthropic("claude-sonnet-4-6", "sk-test");
        for (String[] vector : List.of(new String[]{"NOT valid JSON", "Sure! here you go: {oops not json"},
                new String[]{"previous reply was not valid JSON", "{\"ok\":true}"})) {
            var reply = LlmAskJsonTest.retryOk(Map.of("body", vector[0]));
            assertEquals(200, reply.get("status"));
            assertEquals(vector[1], Llm.answer(model, reply).get("text"));
        }
    }

    @Test
    void rtV01RetryAndBackoff() throws Exception {
        golden("llm_retry_test", LlmRetryTest.class, LlmRetryTest::main);
    }

    @Test
    void rtV02AttemptIndexDeterminesStatusAndRetryAfter() {
        // examples/llm_retry_test.bas:19–30
        assertEquals(Map.of("status", 500, "headers", Map.of(), "body", ""), LlmRetryTest.flaky(0));
        assertEquals(Map.of("status", 503, "headers", Map.of("Retry-After", "5"), "body", ""), LlmRetryTest.flaky(1));
        var finalReply = LlmRetryTest.flaky(2);
        assertEquals(200, finalReply.get("status"));
        assertEquals(Map.of(), finalReply.get("headers"));
        assertEquals("done", Llm.answer(Llm.anthropic("claude-sonnet-4-6", "sk-test"), finalReply).get("text"));
    }

    @Test
    void tlV01ToolMessagesAndControlledFailures() throws Exception {
        golden("llm_tools_test", LlmToolsTest.class, LlmToolsTest::main);
    }

    @Test
    void tlV02ScriptStartsOverAndAdvancesOneBodyPerCall() {
        // examples/llm_tools_test.bas:131–152,170–184,206–209
        var model = Llm.anthropic("claude-sonnet-4-6", "sk-test");
        var tool = Llm.tool("get_customer", "Retrieve a customer record", Map.of(), a -> Map.of("id", a.get("id")));
        var balance = Llm.tool("get_balance", "Retrieve a balance", Map.of(), a -> Map.of("balance", 1200));
        model = Llm.withTools(model, List.of(tool, balance));
        String first = toolReply("toolu_1", "get_customer");
        String second = toolReply("toolu_2", "get_balance");
        String last = textReply("Customer 42 is Ada Lovelace.");
        var messages = List.of(Map.of("role", "user", "content", "Who is customer 42?"));
        var result = Llm.runTools(Llm.withTransport(model, LlmToolsTest.scripted(first, second, last)), "sys", messages);
        assertEquals("2", format(result.get("rounds")));
        assertEquals(5, ((List<?>) result.get("messages")).size());
        assertEquals("Customer 42 is Ada Lovelace.", result.get("text"));

        String prose = "I would call get_customer({id: 42}) now.";
        result = Llm.runTools(Llm.withTransport(model, LlmToolsTest.scripted(textReply(prose))), "sys", messages);
        assertEquals("0", format(result.get("rounds")));
        assertEquals(List.of(), Llm.toolCalls(result));
        assertEquals(prose, result.get("text"));
    }

    private static String toolReply(String id, String name) {
        return GbCodec.jsonEncode(Map.of("model", "claude-sonnet-4-6", "stop_reason", "tool_use",
                "content", List.of(Map.of("type", "tool_use", "id", id, "name", name, "input", Map.of("id", 42)))));
    }

    private static String textReply(String text) {
        return GbCodec.jsonEncode(Map.of("model", "claude-sonnet-4-6", "stop_reason", "end_turn",
                "content", List.of(Map.of("type", "text", "text", text))));
    }

    private void golden(String filename, Class<?> entry, Consumer<String[]> main) throws Exception {
        var result = run(entry, root, "ignored");
        assertEquals(0, result.status(), result::err);
        assertEquals("", result.err());
        assertStdout("examples/" + filename + ".bas", ignored -> System.out.writeBytes(result.stdout()));
        assertStdout("examples/" + filename + ".bas", main, "ignored");
    }

    private CliResult run(Class<?> entry, Path directory, String... args) throws Exception {
        var command = new ArrayList<>(List.of(Path.of(System.getProperty("java.home"), "bin", "java").toString(),
                "-cp", root.resolve("java/target/classes").toString(), entry.getName()));
        command.addAll(List.of(args));
        Path stdout = tmp.resolve("stdout");
        Path stderr = tmp.resolve("stderr");
        var builder = new ProcessBuilder(command).directory(directory.toFile())
                .redirectOutput(stdout.toFile()).redirectError(stderr.toFile());
        for (String key : List.of("JAVA_TOOL_OPTIONS", "JDK_JAVA_OPTIONS", "_JAVA_OPTIONS")) {
            builder.environment().remove(key);
        }
        var child = builder.start();
        try {
            assertTrue(child.waitFor(15, TimeUnit.SECONDS), "CLI did not exit");
            return new CliResult(child.exitValue(), Files.readAllBytes(stdout), Files.readString(stderr));
        } finally {
            child.destroyForcibly();
        }
    }

    private record CliResult(int status, byte[] stdout, String err) {
        String out() {
            return new String(stdout, StandardCharsets.UTF_8);
        }
    }
}
