package org.gbasic.migration.stdlib;

import org.gbasic.migration.runtime.GbNumber;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.gbasic.migration.runtime.GbPrint.Missing.UNKNOWN;
import static org.gbasic.migration.stdlib.LlmValues.*;

final class LlmTools {
    private LlmTools() {}

    static List<?> registry(Object tools) {
        if (!(tools instanceof List<?> list)) throw error("llm: with_tools expects an array of llm.tool definitions");
        Set<Object> seen = new HashSet<>();
        for (Object t : list) {
            check(t);
            Object name = field(t, "name");
            if (!seen.add(name)) throw error("llm: duplicate tool name '" + name + "'");
        }
        return list;
    }

    static void check(Object t) {
        if (!(t instanceof Map<?, ?>)) throw error("llm: tool definition must be a record (use llm.tool)");
        if (!(field(t, "name") instanceof String name) || !name.matches("[A-Za-z0-9_-]{1,64}")) {
            throw error("llm: tool name must be 1-64 chars of letters, digits, '_' or '-'");
        }
        if (!(field(t, "description") instanceof String)) throw error("llm: tool '" + name + "' needs a string description");
        if (!(field(t, "schema") instanceof Map<?, ?>)) throw error("llm: tool '" + name + "' needs a record parameter schema");
        if (!(field(t, "fn") instanceof Llm.ToolFunction)) throw error("llm: tool '" + name + "' needs a callable function value");
    }

    static List<?> toolsWire(Map<String, ?> m, List<?> tools) {
        List<Object> out = new ArrayList<>();
        for (Object t : tools) {
            Object name = field(t, "name"), desc = field(t, "description"), schema = field(t, "schema");
            out.add(Llm.isAnthropic(m) ? rec("name", name, "description", desc, "input_schema", schema)
                    : rec("type", "function", "function", rec("name", name, "description", desc, "parameters", schema)));
        }
        return out;
    }

    record Args(Object value, String message) {}

    static Args callArgs(Object raw) {
        if (raw instanceof Map<?, ?>) return new Args(raw, null);
        if (raw instanceof String s) {
            s = trim(s);
            if (s.isEmpty()) return new Args(Map.of(), null);
            if (!jsonValid(s)) return new Args(Map.of(), "malformed tool arguments (not valid JSON)");
            Object parsed = decode(s);
            if (parsed instanceof Map<?, ?>) return new Args(parsed, null);
        }
        if (absent(raw)) return new Args(Map.of(), null);
        return new Args(Map.of(), "tool arguments must be a JSON object");
    }

    private static Map<String, Object> normalized(Object id, Object name, Object raw) {
        Args a = callArgs(raw);
        return rec("id", id, "name", name, "arguments", a.value(), "error", a.message() == null ? UNKNOWN : a.message());
    }

    static List<?> extract(Map<String, ?> m, Object raw) {
        List<Object> calls = new ArrayList<>();
        if (Llm.isAnthropic(m)) {
            if (get(raw, "content") instanceof List<?> blocks) for (Object b : blocks) {
                if (eqCondition(get(b, "type"), "tool_use")) calls.add(normalized(get(b, "id"), get(b, "name"), get(b, "input")));
            }
        } else if (get(get(Llm.choice(raw), "message"), "tool_calls") instanceof List<?> tcs) {
            for (Object tc : tcs) {
                Object fn = get(tc, "function");
                calls.add(normalized(get(tc, "id"), get(fn, "name"), get(fn, "arguments")));
            }
        }
        return List.copyOf(calls);
    }

    private static boolean typeOk(Object v, String want) {
        return switch (want) {
            case "string" -> v instanceof String;
            case "boolean" -> v instanceof Boolean;
            case "array" -> v instanceof List<?>;
            case "object" -> v instanceof Map<?, ?>;
            case "number" -> numeric(v);
            case "integer" -> numeric(v) && integral(number(v));
            default -> true;
        };
    }

    private static boolean integral(GbNumber n) {
        if (n.kind() != GbNumber.Kind.INEXACT) return n.exactValue().stripTrailingZeros().scale() <= 0;
        double v = n.doubleValue();
        return Double.isFinite(v) && v == Math.floor(v);
    }

    private static String validate(Object schema, Object args) {
        if (get(schema, "required") instanceof List<?> req) for (Object name : req) {
            if (name instanceof String key && !has(args, key)) return "missing required field '" + key + "'";
        }
        if (get(schema, "properties") instanceof Map<?, ?> props) for (var p : props.entrySet()) {
            String name = (String) p.getKey();
            if (has(args, name) && get(p.getValue(), "type") instanceof String want && !typeOk(get(args, name), want)) {
                return "field '" + name + "' should be " + want;
            }
        }
        return "";
    }

    private static boolean serializable(Object v) {
        if (numeric(v) || absent(v) || v instanceof String || v instanceof Boolean) return true;
        if (v instanceof List<?> a) return a.stream().allMatch(LlmTools::serializable);
        if (v instanceof Map<?, ?> m) return m.values().stream().allMatch(LlmTools::serializable);
        return false;
    }

    private static Object find(Map<String, ?> m, Object name) {
        if (field(m, "tools") instanceof List<?> tools) for (Object t : tools) if (eqCondition(field(t, "name"), name)) return t;
        return UNKNOWN;
    }

    private static Map<String, Object> result(Object id, Object name, String content, boolean error) {
        return rec("id", id, "name", name, "content", content, "is_error", error);
    }

    @SuppressWarnings("unchecked")
    private static Map<String, Object> executeOne(Map<String, ?> m, Object c) {
        Object id = field(c, "id"), name = field(c, "name");
        if (get(c, "error") instanceof String e) return result(id, name, e, true);
        Object t = find(m, name);
        if (t == UNKNOWN) return result(id, name, "unknown tool '" + str(name) + "'", true);
        Object args = field(c, "arguments");
        String why = validate(field(t, "schema"), args);
        if (!why.isEmpty()) return result(id, name, "invalid arguments: " + why, true);
        Object v = ((Llm.ToolFunction) field(t, "fn")).apply((Map<String, Object>) snapshot(args));
        if (get(v, "error") instanceof String e) return result(id, name, e, true);
        if (!serializable(v)) return result(id, name, "tool result is not serializable", true);
        if (v instanceof String s) return result(id, name, s, false);
        try {
            return result(id, name, PersistJson.encode(v), false);
        } catch (PersistJson.Unencodable e) {
            return result(id, name, "null", false);
        }
    }

    static List<Map<String, Object>> execute(Map<String, ?> m, Object calls) {
        return array(calls).stream().map(c -> executeOne(m, c)).toList();
    }

    static Map<String, Object> anthropicResult(Object r) {
        var b = rec("type", "tool_result", "tool_use_id", field(r, "id"), "content", field(r, "content"));
        return RulesData.truth(field(r, "is_error")) ? update(b, "is_error", true) : b;
    }

    static Map<String, Object> openaiResult(Object r) {
        return rec("role", "tool", "tool_call_id", field(r, "id"), "content", field(r, "content"));
    }

    static List<?> appendResults(Map<String, ?> m, Object msgs, Object resp, Object results) {
        List<Object> out = new ArrayList<>(array(msgs));
        Object d = field(resp, "raw");
        if (Llm.isAnthropic(m)) {
            out.add(rec("role", "assistant", "content", dropUnknown(get(d, "content"))));
            out.add(rec("role", "user", "content", array(results).stream().map(LlmTools::anthropicResult).toList()));
        } else {
            out.add(dropUnknown(get(Llm.choice(d), "message")));
            for (Object r : array(results)) out.add(openaiResult(r));
        }
        return List.copyOf(out);
    }
}
