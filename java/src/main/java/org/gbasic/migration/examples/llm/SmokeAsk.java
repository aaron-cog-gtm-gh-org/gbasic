package org.gbasic.migration.examples.llm;

import java.io.PrintStream;
import java.io.UncheckedIOException;
import java.net.ConnectException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.UnaryOperator;

import org.gbasic.migration.runtime.GbPrint;
import org.gbasic.migration.stdlib.Llm;

import static org.gbasic.migration.runtime.GbPrint.Missing.UNKNOWN;

public final class SmokeAsk {
    private static final String SOURCE = "examples/llm/../../stdlib/llm.bas:";
    private static final String SYSTEM = "You are a terse financial analyst. Answer in one sentence.";
    private static final String PROMPT =
            "In plain terms, why is a sudden jump in a company's receivables relative to sales a red flag?";

    private SmokeAsk() {}

    public static void main(String[] args) {
        int status = run(args, System.out, System.err, UnaryOperator.identity());
        if (status != 0) System.exit(status);
    }

    static int run(String[] args, PrintStream out, PrintStream err,
                   UnaryOperator<Map<String, Object>> configure) {
        String which = args.length == 0 ? "anthropic" : args[0];
        var model = configure.apply(switch (which) {
            case "openai" -> Llm.openai("gpt-4o", UNKNOWN);
            case "local" -> Llm.local("http://localhost:11434", "llama3.3:70b");
            default -> Llm.anthropic("claude-sonnet-4-6", UNKNOWN);
        });
        try {
            GbPrint.print(out, "== ask (" + which + ") ==");
            GbPrint.print(out, Llm.ask(model, SYSTEM, PROMPT));
            GbPrint.print(out, "== chat (full response record) ==");
            var user = new LinkedHashMap<String, String>();
            user.put("role", "user");
            user.put("content", PROMPT);
            var response = Llm.chat(model, SYSTEM, List.of(user));
            var usage = (Map<?, ?>) response.get("usage");
            GbPrint.print(out, "text : " + GbPrint.format(response.get("text")));
            GbPrint.print(out, "usage: in=" + GbPrint.format(usage.get("input"))
                    + " out=" + GbPrint.format(usage.get("output")));
            GbPrint.print(out, "stop : " + GbPrint.format(response.get("stop_reason"))
                    + "  model: " + GbPrint.format(response.get("model")));
            return 0;
        } catch (Llm.ProviderException e) {
            GbPrint.print(err, "runtime error at " + SOURCE + "444:21: " + e.getMessage());
        } catch (UncheckedIOException e) {
            String message = e.getMessage();
            if (which.equals("local") && e.getCause() instanceof ConnectException) {
                message = "webclient request failed: Failed to connect to localhost port 11434"
                        + " after 0 ms: Connection refused";
            }
            GbPrint.print(err, "runtime error at " + SOURCE + "290:9: " + message);
        } catch (IllegalArgumentException | IllegalStateException e) {
            String message = e.getMessage();
            if (message != null && message.startsWith("llm: no API key")) {
                GbPrint.print(err, "runtime error at " + SOURCE + "157:9: " + message);
            } else if (message != null && message.startsWith("decode error: ")) {
                GbPrint.print(err, "runtime error at " + SOURCE + "239:9: " + message);
            } else {
                GbPrint.print(err, "runtime error: " + message);
            }
        }
        return 1;
    }
}
