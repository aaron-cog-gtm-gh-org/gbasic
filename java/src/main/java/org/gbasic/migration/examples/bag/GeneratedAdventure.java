package org.gbasic.migration.examples.bag;

import org.gbasic.migration.runtime.GbConsole;
import org.gbasic.migration.runtime.GbNumber;
import org.gbasic.migration.runtime.GbOps;
import org.gbasic.migration.runtime.GbRuntimeException;

import java.io.InputStream;
import java.io.PrintStream;
import java.util.ArrayList;
import java.util.List;
import java.util.StringJoiner;

public final class GeneratedAdventure {
    private static final String SOURCE = "examples/bag/generated_adventure.bas";
    static final List<String> DIRECTIONS = List.of("north", "south", "east", "west", "up", "down");
    static final GbNumber ZERO = GbNumber.integer(0);

    public record Area(GbNumber id, String name, String description, List<GbNumber> exits) {
        public Area {
            exits = List.copyOf(exits);
        }

        GbNumber exit(String direction) {
            int index = DIRECTIONS.indexOf(direction);
            return index == -1 ? ZERO : exits.get(index);
        }

        Area withExit(String direction, GbNumber destination) {
            int index = DIRECTIONS.indexOf(direction);
            if (index == -1) {
                return this;
            }
            var updated = new ArrayList<>(exits);
            updated.set(index, destination);
            return new Area(id, name, description, updated);
        }
    }

    public record Item(GbNumber id, String name, String description, GbNumber location, boolean portable,
                       String examine, String useText) {
        Item at(GbNumber destination) {
            return new Item(id, name, description, destination, portable, examine, useText);
        }
    }

    public record Trigger(GbNumber itemId, GbNumber areaId, String action, GbNumber fromArea,
                          String direction, GbNumber toArea, String message) {}

    public record Project(String title, List<Area> areas, List<Item> items, List<Trigger> triggers) {
        public Project {
            areas = List.copyOf(areas);
            items = List.copyOf(items);
            triggers = List.copyOf(triggers);
        }
    }

    private final GbConsole console;
    private final List<Area> areas;
    private final List<Item> items;
    private final List<GbNumber> inventory = new ArrayList<>();
    private final Project project;
    private GbNumber location = GbNumber.integer(1);

    private GeneratedAdventure(Project project, GbConsole console) {
        this.project = project;
        this.console = console;
        areas = new ArrayList<>(project.areas());
        items = new ArrayList<>(project.items());
    }

    public static void main(String[] args) {
        GbConsole.launch(() -> play(demo(), System.in, System.out));
    }

    public static void play(Project project, InputStream input, PrintStream output) {
        try {
            new GeneratedAdventure(project, new GbConsole(input, output)).play();
        } catch (GbRuntimeException error) {
            throw error.addFrame(new GbRuntimeException.Frame("play", null, SOURCE, error.line(), error.column()))
                    .addCallerFrame(new GbRuntimeException.Frame("(top level)", null, SOURCE, 324, 1));
        }
    }

    public static Project demo() {
        GbNumber one = GbNumber.integer(1);
        GbNumber two = GbNumber.integer(2);
        GbNumber three = GbNumber.integer(3);
        return new Project("The Lantern Room", List.of(
                new Area(one, "Cellar", "A cold stone cellar.", List.of(two, ZERO, ZERO, ZERO, ZERO, ZERO)),
                new Area(two, "Garden", "A walled garden with a locked gate.", List.of(ZERO, one, ZERO, ZERO, ZERO, ZERO)),
                new Area(three, "Tunnel", "A low tunnel beyond the gate.", List.of(ZERO, two, ZERO, ZERO, ZERO, ZERO))),
                List.of(new Item(one, "brass key", "A brass key lies here.", one, true,
                        "The key is old but sturdy.", "")),
                List.of(new Trigger(one, two, "open", two, "north", three, "The key turns. The gate opens.")));
    }

    private void play() {
        console.print(project.title());
        console.print("");
        describe();
        while (true) {
            String command = GbConsole.lower(console.trimmedInput(">", new GbOps.Site(SOURCE, 166, 9)));
            if (command.isEmpty()) {
                continue;
            }
            String[] words = command.split("\\s+");
            String verb = words[0];
            String noun = words.length > 1 ? words[1] : "";
            if (words.length > 2) {
                noun += " " + words[2];
            }
            switch (verb) {
                case "help" -> console.print("Commands: look, north, south, east, west, up, down, go DIR, take ITEM, drop ITEM, examine ITEM, use ITEM, inventory, help, quit");
                case "look" -> describe();
                case "inventory" -> showInventory();
                case "take" -> take(findItem(noun));
                case "drop" -> drop(findItem(noun));
                case "examine" -> examine(findItem(noun));
                case "use" -> use(findItem(noun));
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

    static boolean equal(GbNumber a, GbNumber b) {
        return a.compare(b) == GbNumber.Order.EQUAL;
    }

    private Area findArea() {
        return areas.stream().filter(area -> equal(area.id(), location)).findFirst().orElse(null);
    }

    private Item findItem(String name) {
        return items.stream().filter(item -> item.name().equals(name)).findFirst().orElse(null);
    }

    private int inventoryIndex(GbNumber id) {
        for (int i = 0; i < inventory.size(); i++) {
            if (equal(inventory.get(i), id)) {
                return i;
            }
        }
        return -1;
    }

    private void relocate(GbNumber id, GbNumber destination) {
        items.replaceAll(item -> equal(item.id(), id) ? item.at(destination) : item);
    }

    private void describe() {
        Area area = findArea();
        if (area == null) {
            console.print("You are nowhere.");
            return;
        }
        console.print(area.name());
        console.print(area.description());
        for (Item item : items) {
            if (equal(item.location(), location)) {
                console.print(item.description());
            }
        }
    }

    private void showInventory() {
        if (inventory.isEmpty()) {
            console.print("You are carrying nothing.");
            return;
        }
        var names = new StringJoiner(", ");
        for (GbNumber id : inventory) {
            for (Item item : items) {
                if (equal(item.id(), id)) {
                    names.add(item.name());
                }
            }
        }
        console.print("You are carrying: " + names);
    }

    private void take(Item item) {
        if (item == null || !equal(item.location(), location) || !item.portable()) {
            console.print("You cannot take that.");
        } else {
            inventory.add(item.id());
            relocate(item.id(), GbNumber.integer(-1));
            console.print("Taken.");
        }
    }

    private void drop(Item item) {
        int index = item == null ? -1 : inventoryIndex(item.id());
        if (index == -1) {
            console.print("You are not carrying that.");
        } else {
            inventory.remove(index);
            relocate(item.id(), location);
            console.print("Dropped.");
        }
    }

    private void examine(Item item) {
        if (item == null) {
            console.print("You see nothing special.");
        } else if (!equal(item.location(), location) && inventoryIndex(item.id()) == -1) {
            console.print("You do not see that here.");
        } else {
            console.print(item.examine().isEmpty() ? "You see nothing special." : item.examine());
        }
    }

    private void use(Item item) {
        if (item == null) {
            console.print("You cannot use that.");
        } else if (inventoryIndex(item.id()) == -1) {
            console.print("You are not carrying that.");
        } else {
            boolean used = false;
            for (Trigger trigger : project.triggers()) {
                if (equal(item.id(), trigger.itemId()) && equal(location, trigger.areaId())) {
                    areas.replaceAll(area -> equal(area.id(), trigger.fromArea())
                            ? area.withExit(trigger.direction(), trigger.toArea()) : area);
                    console.print(trigger.message());
                    used = true;
                }
            }
            if (!used) {
                console.print(item.useText().isEmpty() ? "Nothing happens." : item.useText());
            }
        }
    }

    private void move(String direction) {
        Area area = findArea();
        if (area == null) {
            throw new IllegalArgumentException("indexing an array expected number but got nothing");
        }
        GbNumber next = area.exit(direction);
        if (equal(next, ZERO)) {
            console.print("You cannot go that way.");
        } else {
            location = next;
            describe();
        }
    }
}
