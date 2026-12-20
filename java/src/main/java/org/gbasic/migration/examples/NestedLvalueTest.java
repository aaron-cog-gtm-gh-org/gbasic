package org.gbasic.migration.examples;

import org.gbasic.migration.runtime.GbPrint;

import java.io.PrintStream;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class NestedLvalueTest {
    private NestedLvalueTest() {}

    public static void main(String[] args) {
        var inventory = new ArrayList<>(List.of("torch"));
        inventory.set(0, "lamp");
        GbPrint.print(inventory.get(0));

        var items = List.of(namedField("lamp", "location", "cellar"));
        int i = 0;
        items.get(i).put("location", "inventory");
        GbPrint.print(items.get(0).get("location"));

        var world = Map.of("rooms", List.of(namedField("Hall", "visited", false)));
        int index = 0;
        world.get("rooms").get(index).put("visited", true);
        printVisit(System.out, (Boolean) world.get("rooms").get(0).get("visited"));

        var player = Map.of("inventory", List.of(new LinkedHashMap<>(Map.of("name", "old key"))));
        int slot = 0;
        player.get("inventory").get(slot).put("name", "brass key");
        GbPrint.print(player.get("inventory").get(0).get("name"));

        String field = "name";
        player.get("inventory").get(slot).put(field, "silver key");
        GbPrint.print(player.get("inventory").get(0).get("name"));

        player.get("inventory").get(slot).put("name", trimmed("  gold key  "));
        GbPrint.print(player.get("inventory").get(0).get("name"));
    }

    static void printVisit(PrintStream out, boolean visited) {
        if (visited) {
            GbPrint.print(out, "visited");
        }
    }

    static String trimmed(String value) {
        int start = 0;
        int end = value.length();
        while (start < end && isByteWhitespace(value.charAt(start))) {
            start++;
        }
        while (end > start && isByteWhitespace(value.charAt(end - 1))) {
            end--;
        }
        return value.substring(start, end);
    }

    private static boolean isByteWhitespace(char ch) {
        return ch == ' ' || (ch >= '\t' && ch <= '\r');
    }

    private static Map<String, Object> namedField(String name, String field, Object value) {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("name", name);
        result.put(field, value);
        return result;
    }
}
