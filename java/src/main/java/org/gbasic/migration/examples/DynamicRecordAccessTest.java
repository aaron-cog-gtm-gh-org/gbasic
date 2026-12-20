package org.gbasic.migration.examples;

import org.gbasic.migration.runtime.GbPrint;
import org.gbasic.migration.runtime.GbPrint.Missing;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class DynamicRecordAccessTest {
    private DynamicRecordAccessTest() {}

    public static void main(String[] args) {
        Map<String, Object> room = room("Hall", "north", 2);
        room.put("south", 0);
        String direction = "north";
        GbPrint.print(readKey(room, direction));
        room.put(direction, 3);
        GbPrint.print(room.get("north"));
        GbPrint.print(readKey(room, "secret"));
        room.put("secret", 5);
        GbPrint.print(room.get("secret"));

        var areas = List.of(room("Hall", "east", 1), room("Cellar", "east", 0));
        int i = 0;
        direction = "east";
        GbPrint.print(readKey(areas.get(i), direction));
        writeRoomKey(areas, i, direction, 4);
        GbPrint.print(areas.get(0).get("east"));

        var world = Map.of("rooms", List.of(room("Hall", "north", 2), room("Cellar", "north", 0)));
        i = 0;
        writeRoomKey(world.get("rooms"), i, direction, 3);
        GbPrint.print(world.get("rooms").get(0).get("east"));
    }

    static Object readKey(Map<String, Object> record, String key) {
        return record.getOrDefault(key, Missing.UNKNOWN);
    }

    static void writeRoomKey(List<Map<String, Object>> rooms, int i, String key, Object value) {
        rooms.get(i).put(key, value);
    }

    private static Map<String, Object> room(String name, String direction, int destination) {
        Map<String, Object> room = new LinkedHashMap<>();
        room.put("name", name);
        room.put(direction, destination);
        return room;
    }
}
