package org.gbasic.migration.examples.adventure;

import org.gbasic.migration.runtime.GbConsole;
import org.gbasic.migration.runtime.GbOps;
import org.gbasic.migration.runtime.GbRuntimeException;

import java.io.InputStream;
import java.io.PrintStream;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Set;

public final class Adventure {
    private static final String SOURCE = "examples/adventure/adventure.bas";
    private static final Set<String> DIRECTIONS = Set.of("north", "south", "east", "west");
    private static final Map<String, Room> ROOMS = Map.of(
            "cellar", new Room("The cellar is cold and low. Stone steps lead north.", "", Map.of("north", "hall")),
            "hall", new Room("You are in a narrow hall. The cellar lies south, the library north, the kitchen east, and the garden west.",
                    "", Map.of("north", "library", "south", "cellar", "east", "kitchen", "west", "garden")),
            "library", new Room("The lamp glows over rows of dusty books. A study door stands east.",
                    "The library is too dark to read. Shelves loom like walls.", Map.of("south", "hall", "east", "study")),
            "kitchen", new Room("The kitchen smells of cold ashes. A back window looks toward the garden.",
                    "", Map.of("west", "hall")),
            "garden", new Room("Wet paths cross a moonlit garden. The hall is east.", "",
                    Map.of("north", "tunnel", "east", "hall")),
            "study", new Room("The study is cramped and dust-choked. A desk faces the library door to the west.",
                    "The study is black. You need a light to search it.", Map.of("west", "library")),
            "tunnel", new Room("A brick tunnel runs under the garden. Damp air moves from the north, but the passage has collapsed.",
                    "", Map.of("south", "garden")));

    private record Room(String description, String dark, Map<String, String> exits) {}

    private record Item(String name, Object location, String description, String readText, boolean needsLight) {
        Item at(Object to) {
            return new Item(name, to, description, readText, needsLight);
        }
    }

    private final GbConsole console;
    private final List<Item> items = new ArrayList<>(List.of(
            new Item("lamp", "cellar", "A brass lamp rests beside a cracked barrel.", "", false),
            new Item("brass key", "kitchen", "A brass key hangs from a nail by the stove.", "", false),
            new Item("note", "study", "A folded note lies on the desk.",
                    "The note says: The garden gate listens for brass, not force.", true)));
    private final List<String> inventory = new ArrayList<>();
    private Object location = "cellar";
    private boolean gateUnlocked;

    private Adventure(GbConsole console) {
        this.console = console;
    }

    public static void main(String[] args) {
        GbConsole.launch(() -> play(System.in, System.out));
    }

    public static void play(InputStream input, PrintStream output) {
        try {
            new Adventure(new GbConsole(input, output)).play();
        } catch (GbRuntimeException error) {
            throw error.addFrame(new GbRuntimeException.Frame("play", null, SOURCE, error.line(), error.column()))
                    .addCallerFrame(new GbRuntimeException.Frame("(top level)", null, SOURCE, 380, 1));
        }
    }

    private void play() {
        console.print("The Lantern Room");
        console.print("");
        describe();
        while (true) {
            String command = GbConsole.lower(console.trimmedInput(">", new GbOps.Site(SOURCE, 316, 9)));
            if (command.isEmpty()) {
                continue;
            }
            String[] words = command.split("\\s+");
            String verb = words[0];
            String noun = String.join(" ", Arrays.copyOfRange(words, 1, words.length));
            if (noun.equals("key")) {
                noun = "brass key";
            }
            switch (verb) {
                case "help" -> console.print("Commands: look, north, south, east, west, go north, take ITEM, drop ITEM, read ITEM, inventory, help, quit");
                case "look" -> describe();
                case "inventory" -> console.print(inventory.isEmpty() ? "You are carrying nothing."
                        : "You are carrying: " + String.join(", ", inventory));
                case "read" -> read(noun);
                case "take" -> take(noun);
                case "drop" -> drop(noun);
                case "quit" -> {
                    console.print("Goodbye.");
                    return;
                }
                default -> {
                    String direction = verb.equals("go") ? noun : DIRECTIONS.contains(verb) ? verb : "";
                    if (direction.isEmpty()) {
                        console.print("I do not understand that command.");
                    } else {
                        move(direction);
                    }
                }
            }
        }
    }

    private boolean hasLight() {
        return inventory.contains("lamp");
    }

    private void describe() {
        Room room = ROOMS.get(location);
        if (room == null) {
            console.print("You are nowhere.");
            return;
        }
        if (!room.dark().isEmpty() && !hasLight()) {
            console.print(room.dark());
            return;
        }
        console.print(room.description());
        if (location.equals("garden")) {
            console.print(gateUnlocked ? "The iron gate to the north stands open."
                    : "A locked iron gate blocks the path north.");
        }
        for (Item item : items) {
            if (item.location().equals(location) && (!item.needsLight() || hasLight())) {
                console.print(item.description());
            }
        }
    }

    private Item find(String name) {
        return items.stream().filter(item -> item.name().equals(name)).findFirst().orElse(null);
    }

    private void relocate(String name, Object destination) {
        items.replaceAll(item -> item.name().equals(name) ? item.at(destination) : item);
    }

    private void take(String name) {
        Item item = find(name);
        if (item == null) {
            console.print("You cannot take that.");
        } else if (!item.location().equals(location)) {
            console.print("You do not see a " + name + " here.");
        } else if (item.needsLight() && !hasLight()) {
            console.print("It is too dark to find the " + name + ".");
        } else {
            inventory.add(name);
            relocate(name, "inventory");
            console.print("Taken.");
        }
    }

    private void drop(String name) {
        if (!inventory.remove(name)) {
            console.print("You are not carrying that.");
        } else {
            relocate(name, location);
            console.print("Dropped.");
        }
    }

    private void read(String name) {
        Item item = find(name);
        if (item == null) {
            console.print("There is nothing useful to read.");
        } else if (!inventory.contains(name) && !item.location().equals(location)) {
            console.print("You do not see a " + name + " here.");
        } else if (item.needsLight() && !hasLight()) {
            console.print("It is too dark to read here.");
        } else {
            console.print(item.readText().isEmpty() ? "There is nothing useful to read." : item.readText());
        }
    }

    private void move(String direction) {
        Room room = ROOMS.get(location);
        Object next = room == null ? "" : switch (direction) {
            case "name" -> location;
            case "description" -> room.description();
            case "dark" -> room.dark();
            case "needs_light" -> !room.dark().isEmpty();
            default -> room.exits().getOrDefault(direction, "");
        };
        if (next.equals("")) {
            console.print(location.equals("tunnel") ? "The collapsed tunnel blocks the way."
                    : "You cannot go that way.");
            return;
        }
        if (location.equals("garden") && direction.equals("north") && !gateUnlocked) {
            if (!inventory.contains("brass key")) {
                console.print("The iron gate is locked.");
                return;
            }
            gateUnlocked = true;
            console.print("The brass key turns. The gate opens.");
        }
        location = next;
        describe();
    }
}
