package org.gbasic.migration.examples.bag;

import org.gbasic.migration.examples.bag.GeneratedAdventure.Area;
import org.gbasic.migration.examples.bag.GeneratedAdventure.Item;
import org.gbasic.migration.examples.bag.GeneratedAdventure.Project;
import org.gbasic.migration.examples.bag.GeneratedAdventure.Trigger;
import org.gbasic.migration.runtime.GbConsole;
import org.gbasic.migration.runtime.GbNumber;
import org.gbasic.migration.runtime.GbPrint;

import java.io.IOException;
import java.io.InputStream;
import java.io.PrintStream;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.StringJoiner;
import java.util.regex.Pattern;

import static java.nio.charset.StandardCharsets.UTF_8;

public final class Bag {
    private static final String GENERATED_PATH = "examples/bag/generated_adventure.bas";
    private final GbConsole console;
    private final Path directory;
    private String title = "Untitled BAG Adventure";
    private final List<Area> areas = new ArrayList<>();
    private final List<Item> items = new ArrayList<>();
    private final List<Trigger> triggers = new ArrayList<>();

    private Bag(GbConsole console, Path directory) {
        this.console = console;
        this.directory = directory;
    }

    public static void main(String[] args) {
        run(System.in, System.out, Path.of(""));
    }

    public static void run(InputStream input, PrintStream output, Path directory) {
        new Bag(new GbConsole(input, output), directory).menu();
    }

    private void menu() {
        if (yes(ask("Load tiny demo project? y/n: "))) {
            replace(GeneratedAdventure.demo());
        }
        while (true) {
            console.print("");
            console.print("BAG: BASIC Adventure Generator");
            console.print("Project: " + title);
            console.print("""
                    1. Add area
                    2. List areas
                    3. Add item
                    4. List items
                    5. Add trigger
                    6. List triggers
                    7. Generate adventure
                    8. Quit
                    9. Save project
                    10. Load project""");
            switch (ask("Choice: ")) {
                case "1" -> addArea();
                case "2" -> listAreas();
                case "3" -> addItem();
                case "4" -> listItems();
                case "5" -> addTrigger();
                case "6" -> listTriggers();
                case "7" -> generate();
                case "8" -> {
                    console.print("Goodbye.");
                    return;
                }
                case "9" -> save();
                case "10" -> load();
                default -> console.print("Unknown choice.");
            }
        }
    }

    private String ask(String prompt) {
        return GbConsole.trim(console.input(prompt));
    }

    private GbNumber number(String prompt) {
        try {
            return GbNumber.parse(ask(prompt));
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("number modifier expects a valid number string", e);
        }
    }

    private static boolean yes(String answer) {
        String lowered = GbConsole.lower(answer);
        return lowered.equals("y") || lowered.equals("yes");
    }

    private void addArea() {
        GbNumber id = GbNumber.integer(areas.size() + 1);
        console.print("Adding area " + id);
        String name = ask("Name: ");
        String description = ask("Description: ");
        var exits = new ArrayList<GbNumber>();
        for (String direction : List.of("North", "South", "East", "West", "Up", "Down")) {
            exits.add(number(direction + " area id, 0 for none: "));
        }
        areas.add(new Area(id, name, description, exits));
        console.print("Area added.");
    }

    private void listAreas() {
        if (areas.isEmpty()) {
            console.print("No areas yet.");
        }
        for (Area area : areas) {
            console.print("[" + area.id() + "] " + area.name());
            console.print("    " + area.description());
            var exits = new StringJoiner("/");
            area.exits().forEach(value -> exits.add(value.toString()));
            console.print("    exits n/s/e/w/u/d: " + exits);
        }
    }

    private void addItem() {
        GbNumber id = GbNumber.integer(items.size() + 1);
        console.print("Adding item " + id);
        items.add(new Item(id, ask("Name: "), ask("Room description: "),
                number("Starting area id, 0 for nowhere: "), yes(ask("Portable? y/n: ")),
                ask("Examine text: "), ask("Use text: ")));
        console.print("Item added.");
    }

    private void listItems() {
        if (items.isEmpty()) {
            console.print("No items yet.");
        }
        for (Item item : items) {
            console.print("[" + item.id() + "] " + item.name() + " in area " + item.location());
            console.print("    " + item.description());
        }
    }

    private void addTrigger() {
        console.print("Adding trigger");
        triggers.add(new Trigger(number("Item id used: "), number("Area id where used: "),
                GbConsole.lower(ask("Action, open or close: ")), number("Exit from area id: "),
                GbConsole.lower(ask("Direction opened/closed: ")), number("Destination area id, 0 for closed: "),
                ask("Message: ")));
        console.print("Trigger added.");
    }

    private void listTriggers() {
        if (triggers.isEmpty()) {
            console.print("No triggers yet.");
        }
        for (int i = 0; i < triggers.size(); i++) {
            Trigger t = triggers.get(i);
            console.print("[" + (i + 1) + "] use item " + t.itemId() + " in area " + t.areaId() + " to " + t.action()
                    + " " + t.direction() + " from " + t.fromArea() + " to " + t.toArea());
            console.print("    " + t.message());
        }
    }

    private void generate() {
        try (var engine = Bag.class.getResourceAsStream("engine.bas.txt")) {
            StringBuilder source = new StringBuilder(new String(engine.readAllBytes(), UTF_8));
            source.append("\nfunction build_areas()\n    areas = []\n");
            for (Area area : areas) {
                source.append("    append(areas, make_area(").append(area.id()).append(", ")
                        .append(quote(area.name())).append(", ").append(quote(area.description()));
                area.exits().forEach(value -> source.append(", ").append(value));
                source.append("))\n");
            }
            source.append("    return areas\nend function\n\nfunction build_items()\n    items = []\n");
            for (Item item : items) {
                appendCall(source, "items", "item", item.id(), quote(item.name()), quote(item.description()),
                        item.location(), item.portable(), quote(item.examine()), quote(item.useText()));
            }
            source.append("    return items\nend function\n\nfunction build_triggers()\n    triggers = []\n");
            for (Trigger t : triggers) {
                appendCall(source, "triggers", "trigger", t.itemId(), t.areaId(), quote(t.action()),
                        t.fromArea(), quote(t.direction()), t.toArea(), quote(t.message()));
            }
            source.append("    return triggers\nend function\n\nplay(").append(quote(title))
                    .append(", build_areas(), build_items(), build_triggers())\n");
            Files.writeString(directory.resolve(GENERATED_PATH), source, UTF_8);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        console.print("Generated " + GENERATED_PATH);
        console.print("Project: " + title);
    }

    private static void appendCall(StringBuilder source, String list, String kind, Object... args) {
        var values = new StringJoiner(", ");
        for (Object arg : args) {
            values.add(arg.toString());
        }
        source.append("    append(").append(list).append(", make_").append(kind).append('(').append(values).append("))\n");
    }

    private static String quote(String value) {
        String rendered = GbPrint.format(List.of(value));
        return rendered.substring(1, rendered.length() - 1);
    }

    private static Map<String, Object> record(Object... fields) {
        var result = new LinkedHashMap<String, Object>();
        for (int i = 0; i < fields.length; i += 2) {
            result.put((String) fields[i], fields[i + 1]);
        }
        return result;
    }

    private void save() {
        String file = ask("Save filename (.bag suggested): ");
        if (file.isEmpty()) {
            console.print("Save cancelled.");
            return;
        }
        var records = areas.stream().map(area -> {
            Map<String, Object> fields = record("id", area.id(), "name", area.name(), "description", area.description());
            for (int i = 0; i < GeneratedAdventure.DIRECTIONS.size(); i++) {
                fields.put(GeneratedAdventure.DIRECTIONS.get(i), area.exits().get(i));
            }
            return fields;
        }).toList();
        var itemRecords = items.stream().map(item -> record("id", item.id(), "name", item.name(),
                "description", item.description(), "location", item.location(), "portable", item.portable(),
                "examine", item.examine(), "use_text", item.useText())).toList();
        var triggerRecords = triggers.stream().map(t -> record("item_id", t.itemId(), "area_id", t.areaId(),
                "action", t.action(), "from_area", t.fromArea(), "direction", t.direction(),
                "to_area", t.toArea(), "message", t.message())).toList();
        try {
            Files.writeString(directory.resolve(file), GbPrint.format(record("title", title, "areas", records,
                    "items", itemRecords, "triggers", triggerRecords)), UTF_8);
            console.print("Saved project to " + file);
        } catch (IOException | IllegalArgumentException e) {
            console.print("Could not save project: could not write file: " + file + " (" + reason(e) + ")");
        }
    }

    private static String reason(Exception e) {
        return e instanceof NoSuchFileException ? "No such file or directory" : e.getMessage();
    }

    private void load() {
        String file = ask("Load filename (.bag suggested): ");
        if (file.isEmpty()) {
            console.print("Load cancelled.");
            return;
        }
        try {
            Object decoded = new ProjectText(Files.readString(directory.resolve(file), UTF_8)).parse();
            Map<?, ?> value = (Map<?, ?>) decoded;
            var loadedAreas = new ArrayList<Area>();
            for (Object row : (List<?>) value.get("areas")) {
                Map<?, ?> a = (Map<?, ?>) row;
                loadedAreas.add(new Area((GbNumber) a.get("id"), (String) a.get("name"),
                        (String) a.get("description"),
                        GeneratedAdventure.DIRECTIONS.stream().map(key -> (GbNumber) a.get(key)).toList()));
            }
            var loadedItems = new ArrayList<Item>();
            for (Object row : (List<?>) value.get("items")) {
                Map<?, ?> i = (Map<?, ?>) row;
                loadedItems.add(new Item((GbNumber) i.get("id"), (String) i.get("name"), (String) i.get("description"),
                        (GbNumber) i.get("location"), (Boolean) i.get("portable"), (String) i.get("examine"),
                        (String) i.get("use_text")));
            }
            var loadedTriggers = new ArrayList<Trigger>();
            for (Object row : (List<?>) value.get("triggers")) {
                Map<?, ?> t = (Map<?, ?>) row;
                loadedTriggers.add(new Trigger((GbNumber) t.get("item_id"), (GbNumber) t.get("area_id"),
                        (String) t.get("action"), (GbNumber) t.get("from_area"), (String) t.get("direction"),
                        (GbNumber) t.get("to_area"), (String) t.get("message")));
            }
            replace(new Project((String) value.get("title"), loadedAreas, loadedItems, loadedTriggers));
            console.print("Loaded project from " + file);
            console.print("Project: " + title);
        } catch (IOException e) {
            console.print("Could not load project: could not read file: " + file + " (" + reason(e) + ")");
        } catch (IllegalArgumentException | ClassCastException | NullPointerException e) {
            console.print("Could not load project: " + e.getMessage());
        }
    }

    private void replace(Project project) {
        title = project.title();
        areas.clear();
        areas.addAll(project.areas());
        items.clear();
        items.addAll(project.items());
        triggers.clear();
        triggers.addAll(project.triggers());
    }

    private static final class ProjectText {
        private static final Pattern NUMBER =
                Pattern.compile("[+-]?(?:[0-9]+(?:\\.[0-9]*)?|\\.[0-9]+)(?:[eE][+-]?[0-9]+)?");
        private final String text;
        private int at;

        ProjectText(String text) {
            this.text = text;
            at = text.startsWith("\ufeff") ? 1 : 0;
        }

        Object parse() {
            Object result = value(0);
            if (peek() != -1) {
                throw invalid("unexpected trailing text");
            }
            return result;
        }

        private int peek() {
            while (at < text.length() && " \t\n\r\f\u000b".indexOf(text.charAt(at)) != -1) {
                at++;
            }
            return at == text.length() ? -1 : text.charAt(at);
        }

        private boolean take(char c) {
            if (peek() != c) {
                return false;
            }
            at++;
            return true;
        }

        private void require(char c) {
            if (!take(c)) {
                throw invalid("expected '" + c + "'");
            }
        }

        private Object value(int depth) {
            if (depth >= 256) {
                throw invalid("maximum nesting depth exceeded");
            }
            return switch (peek()) {
                case '{' -> object(depth + 1);
                case '[' -> array(depth + 1);
                case '"' -> string();
                default -> scalar();
            };
        }

        private Map<String, Object> object(int depth) {
            var fields = new LinkedHashMap<String, Object>();
            require('{');
            if (!take('}')) {
                do {
                    String key = string();
                    if (fields.containsKey(key)) {
                        throw invalid("the key " + quote(key) + " is written twice in one object");
                    }
                    require(':');
                    fields.put(key, value(depth));
                } while (take(','));
                require('}');
            }
            return fields;
        }

        private List<Object> array(int depth) {
            var values = new ArrayList<>();
            require('[');
            if (!take(']')) {
                do {
                    values.add(value(depth));
                } while (take(','));
                require(']');
            }
            return values;
        }

        private Object scalar() {
            for (String token : List.of("true", "false", "nothing", "null", "unknown", "inf", "-inf", "nan", "-nan")) {
                if (text.startsWith(token, at)) {
                    at += token.length();
                    return switch (token) {
                        case "true" -> true;
                        case "false" -> false;
                        case "nothing", "null" -> GbPrint.Missing.NOTHING;
                        case "unknown" -> GbPrint.Missing.UNKNOWN;
                        case "inf" -> GbNumber.inexact(Double.POSITIVE_INFINITY);
                        case "-inf" -> GbNumber.inexact(Double.NEGATIVE_INFINITY);
                        default -> GbNumber.inexact(Double.NaN);
                    };
                }
            }
            var match = NUMBER.matcher(text).region(at, text.length());
            if (!match.lookingAt()) {
                throw invalid("expected value");
            }
            at = match.end();
            return GbNumber.parse(match.group());
        }

        private String string() {
            require('"');
            var result = new StringBuilder();
            while (at < text.length()) {
                char c = text.charAt(at++);
                if (c == '"') {
                    return result.toString();
                }
                if (c == '\\') {
                    if (at == text.length()) {
                        break;
                    }
                    c = switch (text.charAt(at++)) {
                        case '"', '\\', '/' -> text.charAt(at - 1);
                        case 'n' -> '\n';
                        case 'r' -> '\r';
                        case 't' -> '\t';
                        case 'b' -> '\b';
                        case 'f' -> '\f';
                        case 'u' -> unicode();
                        default -> throw invalid("invalid escape sequence");
                    };
                }
                result.append(c);
            }
            throw invalid("unterminated string");
        }

        private char unicode() {
            if (at + 4 > text.length()) {
                throw invalid("invalid Unicode escape");
            }
            try {
                char c = (char) Integer.parseInt(text.substring(at, at + 4), 16);
                at += 4;
                return c;
            } catch (NumberFormatException e) {
                throw invalid("invalid Unicode escape");
            }
        }

        private IllegalArgumentException invalid(String reason) {
            return new IllegalArgumentException("decode error: " + reason + " at byte "
                    + text.substring(0, at).getBytes(UTF_8).length);
        }
    }
}
