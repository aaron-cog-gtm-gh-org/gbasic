package org.gbasic.migration.stdlib;

import org.gbasic.migration.runtime.GbDateTime;
import org.gbasic.migration.runtime.GbDuration;
import org.gbasic.migration.runtime.GbDurations;
import org.gbasic.migration.runtime.GbError;
import org.gbasic.migration.runtime.GbFs;
import org.gbasic.migration.runtime.GbNumber;
import org.gbasic.migration.runtime.GbPrint;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.AccessDeniedException;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.DirectoryIteratorException;
import java.nio.file.FileSystemException;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.NotDirectoryException;
import java.nio.file.Path;
import java.nio.file.attribute.BasicFileAttributes;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Semaphore;
import java.util.function.Consumer;

import static java.nio.charset.StandardCharsets.UTF_8;
import static java.nio.file.StandardCopyOption.ATOMIC_MOVE;
import static java.nio.file.StandardCopyOption.REPLACE_EXISTING;
import static java.nio.file.StandardOpenOption.APPEND;
import static java.nio.file.StandardOpenOption.CREATE;
import static org.gbasic.migration.runtime.GbPrint.Missing.NOTHING;
import static org.gbasic.migration.runtime.GbPrint.Missing.UNKNOWN;
import static org.gbasic.migration.runtime.GbValues.record;

public final class Intake {
    private static final String SOURCE = "stdlib/intake.bas";
    private static final int VERSION = 1;
    private static final int MAX_HASH = 268435456;
    private static final int GLOB_MAX_DEPTH = 256;
    private static final List<String> IDENTITIES = List.of("path", "stamp", "content", "path+content");
    private static final List<String> OPEN_OPTIONS = List.of("identity", "ready", "max_hash", "rebuild");
    private static final List<String> ARCHIVE_OPTIONS = List.of("to", "keep", "on_collision");
    private static final List<String> ASIDE_OPTIONS = List.of("to", "on_collision");
    private static final List<String> PURGE_OPTIONS = List.of("dry_run", "as_of");
    private static final List<String> ARCHIVE_FIELDS = List.of("archived_at", "archived_to", "keep_seconds", "purged_at");
    private static final ConcurrentHashMap<Path, Gate> GATES = new ConcurrentHashMap<>();

    private Intake() {}

    public static final class Ledger {
        private final Run run;
        private final Change change;
        private final long replayed;

        private Ledger(Run run, Change change, long replayed) {
            this.run = run;
            this.change = change;
            this.replayed = replayed;
        }

        public String path() { return run.path; }
        public String journal() { return run.path + ".journal"; }
        public int version() { return VERSION; }
        public String identity() { return run.identity; }
        public Object ready() { return run.ready; }
        public Object maxHash() { return run.maxHash; }
        public long replayed() { return replayed; }
        public Map<String, Object> taken() { return Collections.unmodifiableMap(new LinkedHashMap<>(run.rows(change))); }

        private Ledger updated(String id, Map<String, Object> row, boolean increment) {
            return new Ledger(run, run.update(change, id, frozen(row)), replayed + (increment ? 1 : 0));
        }
    }

    private record Change(Change previous, String id, Object row) {}

    private static final class Run {
        private final String path;
        private final String identity;
        private final Object ready;
        private final Object maxHash;
        private final Clock clock;
        private final Consumer<String> warnings;
        private final HeldLock lock;
        private final Map<String, Object> original;
        private Map<String, Object> current;
        private Change latest;

        Run(String path, Map<String, Object> opts, Clock clock, Consumer<String> warnings,
            HeldLock lock, Map<String, Object> original) {
            this.path = path;
            identity = (String) opts.get("identity");
            ready = opts.get("ready") instanceof Map<?, ?> r ? frozen(r) : opts.get("ready");
            maxHash = opts.getOrDefault("max_hash", MAX_HASH);
            this.clock = clock;
            this.warnings = warnings;
            this.lock = lock;
            this.original = original;
            current = new LinkedHashMap<>(original);
        }

        // The current view appends in constant time; a caller can still read or branch an older value.
        Map<String, Object> rows(Change view) {
            if (view == latest) return current;
            var trail = new ArrayDeque<Change>();
            for (Change c = view; c != null; c = c.previous()) trail.push(c);
            var result = new LinkedHashMap<>(original);
            for (Change c : trail) result.put(c.id(), c.row());
            return result;
        }

        Change update(Change previous, String id, Object row) {
            current = rows(previous);
            current.put(id, row);
            latest = new Change(previous, id, row);
            return latest;
        }
    }

    private static final class Gate {
        private final Semaphore permit = new Semaphore(1, true);
        private int users;
    }

    private record HeldLock(Path key, Gate gate, GbFs.Lock file, boolean[] released) {
        void release() {
            synchronized (released) {
                if (released[0]) return;
                try {
                    file.close();
                } catch (IOException e) {
                    throw io(316, 9, e);
                } finally {
                    released[0] = true;
                    leave(key, gate);
                }
            }
        }
    }

    private static HeldLock lock(String name) {
        Path key;
        try {
            Path path = Path.of(name).toAbsolutePath();
            key = Files.exists(path) ? path.toRealPath() : path.getParent().toRealPath().resolve(path.getFileName());
        } catch (IOException e) {
            throw io(209, 9, e);
        }
        Gate gate = GATES.compute(key, (ignored, old) -> {
            Gate next = old == null ? new Gate() : old;
            next.users++;
            return next;
        });
        gate.permit.acquireUninterruptibly();
        try {
            return new HeldLock(key, gate, new GbFs(Path.of("")).lock(new GbFs.FileRef(name)), new boolean[1]);
        } catch (IOException e) {
            leave(key, gate);
            throw io(209, 9, e);
        }
    }

    private static void leave(Path key, Gate gate) {
        gate.permit.release();
        GATES.computeIfPresent(key, (ignored, current) -> --current.users == 0 ? null : current);
    }

    public static Ledger open(Object ledgerFile, Object options) {
        return open(ledgerFile, options, Clock.systemDefaultZone(), msg -> System.err.println(msg));
    }

    public static Ledger open(Object ledgerFile, Object options, Clock clock, Consumer<String> warnings) {
        var opts = openOptions(options);
        String path = pathText(ledgerFile);
        ensureParent(path, 196, 9);
        var held = lock(path + ".lock");
        try {
            var st = Persist.readStatus(path, code -> warnings.accept("warning: try_decode: the text begins with a UTF-8"
                    + " byte-order mark (EF BB BF, written by Windows tools before the first character);"
                    + " it was skipped at stdlib/persist.bas:129:9 [" + code + "]"));
            Map<String, Object> rows;
            switch (st.status()) {
                case "missing" -> rows = new LinkedHashMap<>();
                case "corrupt" -> {
                    if (!truth(opts.get("rebuild"))) {
                        throw error(219, 17, "intake.open: the ledger at " + path + " is corrupt (" + st.message()
                                + "). Nothing was read. Pass { rebuild: true } to start a new one, which will re-import every file the source still holds.");
                    }
                    rows = new LinkedHashMap<>();
                }
                default -> rows = stored(st.value(), opts, path);
            }
            long replayed = replay(path + ".journal", rows);
            return new Ledger(new Run(path, opts, clock, warnings, held, rows), null, replayed);
        } catch (RuntimeException e) {
            try {
                held.release();
            } catch (RuntimeException unlock) {
                e.addSuppressed(unlock);
            }
            throw e;
        }
    }

    private static Map<String, Object> openOptions(Object options) {
        if (!(options instanceof Map<?, ?>)) throw error(97, 13,
                "intake.open expects an options record, for example { identity: \"stamp\", ready: \"renamed\" }");
        var opts = map(options);
        keys("intake.open", opts, OPEN_OPTIONS, 103, 17);
        if (!opts.containsKey("identity")) throw error(109, 13, "intake.open: identity: is required, with no default."
                + " \"path\" -- the path alone, for a source that never reuses a name. \"stamp\" -- path, size and modified time, which the listing already carries, so it costs nothing."
                + " \"content\" -- sha256 of the bytes, for a sender who re-drops the same filename with new contents."
                + " Guessing re-imports silently or skips silently, and in ETL both look like success.");
        if (!(opts.get("identity") instanceof String id) || !IDENTITIES.contains(id)) throw error(120, 13, "intake.open: identity must be one of "
                + String.join(", ", IDENTITIES) + ", not " + text(opts.get("identity")));
        if (!opts.containsKey("ready")) throw error(138, 13, "intake.open: ready: is required, with no default."
                + " \"renamed\" -- the writer builds the file elsewhere and renames it in, so a file that is visible is whole."
                + " \"sentinel\" -- take x only once x.done appears. { stable_for: 30 seconds } -- unchanged for that long, which is a PROBABILITY and not a guarantee:"
                + " measured, a file's size held still across consecutive samples three times while it was still being written.");
        Object ready = opts.get("ready");
        if (ready instanceof String name) {
            if (!name.equals("renamed") && !name.equals("sentinel")) throw error(156, 17,
                    "intake.open: ready must be \"renamed\", \"sentinel\" or { stable_for: <duration> }, not " + name);
        } else if (ready instanceof Map<?, ?> r) {
            if (!r.containsKey("stable_for")) throw error(165, 17,
                    "intake.open: a ready record must carry stable_for:, for example { stable_for: 30 seconds }");
            if (!(r.get("stable_for") instanceof GbDuration)) throw error(171, 17,
                    "intake.open: stable_for must be a duration, for example 30 seconds or 5 minutes, not " + type(r.get("stable_for")));
        } else throw error(178, 9, "intake.open: ready must be \"renamed\", \"sentinel\" or { stable_for: <duration> }, not " + type(ready));
        return opts;
    }

    private static Map<String, Object> stored(Object value, Map<String, Object> opts, String path) {
        if (!(value instanceof Map<?, ?> m) || !m.containsKey("taken")) throw error(255, 13,
                "intake.open: " + path + " is not an intake ledger (no taken: record). Nothing was read.");
        if (m.containsKey("version") && number(m.get("version"), 259, 55).compareTo(BigDecimal.ONE) > 0) throw error(260, 13,
                "intake.open: the ledger at " + path + " was written by a later version of intake (format "
                        + text(m.get("version")) + "; this one reads 1). Nothing was read.");
        if (m.containsKey("identity") && !m.get("identity").equals(opts.get("identity"))) throw error(267, 13,
                "intake.open: the ledger at " + path + " records its files by " + text(m.get("identity")) + " and this run declared "
                        + text(opts.get("identity")) + ". Two identity rules in one ledger cannot both be right, so nothing was read.");
        if (!(m.get("taken") instanceof Map<?, ?> rows)) throw fault(238, 9, "keys: argument must be a record");
        return new LinkedHashMap<>(frozen(rows));
    }

    private static long replay(String journal, Map<String, Object> rows) {
        Path path = Path.of(journal);
        if (!Files.exists(path)) return 0;
        try (var reader = Files.newBufferedReader(path, UTF_8)) {
            long n = 0;
            String line;
            while ((line = reader.readLine()) != null) {
                if (line.isEmpty()) continue;
                Map<String, Object> entry;
                try {
                    Object decoded = PersistJson.decode(line.getBytes(UTF_8));
                    if (!(decoded instanceof Map<?, ?>)) throw fault(289, 17, "field access requires a record");
                    entry = map(decoded);
                } catch (PersistJson.Malformed invalid) {
                    String message = invalid.getMessage();
                    throw fault(288, 17, "decode error: " + message.substring(0, message.lastIndexOf(" (line ")));
                }
                var row = record();
                for (String k : List.of("at", "path", "relative", "size", "modified", "meta")) row.put(k, field(entry, k, 603, 15));
                for (String k : ARCHIVE_FIELDS) row.put(k, entry.getOrDefault(k, NOTHING));
                if (entry.containsKey("content")) row.put("content", entry.get("content"));
                rows.put(text(field(entry, "id", 289, 27)), frozen(row));
                n++;
            }
            return n;
        } catch (IOException e) {
            throw io(286, 9, e);
        }
    }

    public static GbPrint.Missing close(Ledger led) {
        if (led.replayed > 0) {
            var rows = new LinkedHashMap<>(led.run.rows(led.change));
            replay(led.journal(), rows);
            try {
                Persist.writeAtomic(led.path(), record("version", VERSION, "identity", led.identity(), "taken", rows));
            } catch (IOException e) {
                throw io(323, 9, e);
            }
            deleteIfExists(led.journal(), 328, 13);
        }
        led.run.lock.release();
        return NOTHING;
    }

    public static List<Map<String, Object>> arrived(Ledger led, Object root, String pattern) {
        return scan(led, root, pattern, false);
    }

    public static List<Map<String, Object>> repeats(Ledger led, Object root, String pattern) {
        return scan(led, root, pattern, true);
    }

    private static List<Map<String, Object>> scan(Ledger led, Object root, String pattern, boolean repeats) {
        int line = repeats ? 469 : 436;
        String base = normalRoot(root);
        String[] parts = patternParts(pattern, line);
        var listed = new ArrayList<Map<String, Object>>();
        walk(led, parts, new ArrayList<>(), base, listed, line);
        listed.sort((a, b) -> Arrays.compareUnsigned(
                text(a.get("path")).getBytes(UTF_8), text(b.get("path")).getBytes(UTF_8)));
        var rows = led.run.rows(led.change);
        var result = new ArrayList<Map<String, Object>>();
        for (var entry : listed) {
            String path = text(entry.get("path"));
            if (!ready(led, entry, path)) continue;
            if (!Files.exists(Path.of(path))) {
                led.run.warnings.accept("warning: intake: " + path + " vanished during the scan"
                        + " -- skipped, not taken at " + SOURCE + ":545:13 [2100]");
                continue;
            }
            String id = identity(led, entry);
            boolean known = rows.containsKey(id);
            if (known != repeats) continue;
            entry.put("identity", id);
            if (repeats) {
                var row = map(rows.get(id));
                if (path.equals(row.get("path")) && field(row, "archived_at", 476, 63) == NOTHING
                        && field(row, "purged_at", 477, 41) == NOTHING) continue;
                entry.put("repeats", entry(led, row));
                if (led.identity().equals("path+content")) {
                    entry.put("same_content", row.containsKey("content") && digest(led, entry).equals(row.get("content")));
                }
            }
            result.add(entry);
        }
        return result;
    }

    private static boolean ready(Ledger led, Map<String, Object> entry, String path) {
        if (led.ready().equals("renamed")) return true;
        if (led.ready().equals("sentinel")) return Files.exists(Path.of(path + ".done"));
        if (entry.get("modified") == UNKNOWN) return false;
        var cutoff = date(led, now(led)).plus(GbDurations.negate((GbDuration) map(led.ready()).get("stable_for")));
        return ((GbDateTime) entry.get("modified")).compareTo(cutoff) <= 0;
    }

    private static String identity(Ledger led, Map<String, Object> entry) {
        return switch (led.identity()) {
            case "path" -> "path:" + field(entry, "path", 362, 31);
            case "stamp" -> {
                Object modified = field(entry, "modified", 370, 31);
                yield "stamp:" + field(entry, "path", 369, 17) + ":" + text(field(entry, "size", 369, 43)) + ":"
                        + (modified == UNKNOWN ? "?" : epoch(led, (GbDateTime) modified));
            }
            case "path+content" -> "pathc:" + field(entry, "path", 384, 32);
            default -> "sha256:" + digest(led, entry);
        };
    }

    private static String digest(Ledger led, Map<String, Object> entry) {
        String path = text(field(entry, "path", 400, 19));
        Object size = field(entry, "size", 391, 12);
        if (number(size, 391, 23).compareTo(number(led.maxHash(), 391, 23)) > 0) {
            throw error(392, 13, "intake: " + path + " is " + text(size) + " bytes and identity \"" + led.identity()
                    + "\" reads the whole file (just over twice the file in memory, measured). The bound here is "
                    + text(led.maxHash()) + " bytes. Use identity \"stamp\", or raise max_hash: if this machine has the memory.");
        }
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(Files.readAllBytes(Path.of(path))));
        } catch (IOException e) {
            throw error(401, 9, "could not read file: " + path + " (" + reason(e) + ")");
        } catch (NoSuchAlgorithmException impossible) {
            throw new AssertionError(impossible);
        }
    }

    private static String[] patternParts(String pattern, int line) {
        String normalized = java.io.File.separatorChar == '\\' ? pattern.replace('\\', '/') : pattern;
        if (normalized.isEmpty()) throw fault(line, 9, "files: the pattern is empty; omit it to list every entry");
        if (normalized.startsWith("/") || normalized.matches("^[A-Za-z]:.*")) throw fault(line, 9,
                "files: the pattern is relative to the directory, so it may not begin with '/' or a drive: " + pattern);
        var parts = normalized.split("/", -1);
        for (String part : parts) {
            if (part.isEmpty()) throw fault(line, 9, "files: the pattern has an empty segment: " + pattern);
            if (part.equals(".") || part.equals("..")) throw fault(line, 9,
                    "files: the pattern may not contain '.' or '..': " + pattern);
        }
        if (parts.length > GLOB_MAX_DEPTH) throw fault(line, 9, "files: the pattern is deeper than " + GLOB_MAX_DEPTH + " segments");
        return parts;
    }

    private static void walk(Ledger led, String[] pattern, List<String> segments, String root,
                             List<Map<String, Object>> out, int line) {
        try (var children = Files.newDirectoryStream(Path.of(root))) {
            for (Path child : children) {
                String name = child.getFileName().toString();
                String path = GbFs.joinPath(root, name);
                segments.add(name);
                BasicFileAttributes stat;
                try {
                    stat = Files.readAttributes(child, BasicFileAttributes.class);
                } catch (IOException ignored) {
                    stat = null;
                }
                if (stat != null && stat.isDirectory()) {
                    if (!Files.isSymbolicLink(child) && segments.size() < GLOB_MAX_DEPTH && glob(pattern, segments, true)) {
                        walk(led, pattern, segments, path, out, line);
                    }
                } else if (glob(pattern, segments, false)) {
                    out.add(record("name", name, "path", path,
                            "type", stat == null ? "unknown" : stat.isRegularFile() ? "file" : "other",
                            "size", stat == null ? UNKNOWN : stat.size(),
                            "modified", stat == null ? UNKNOWN : date(led, stat.lastModifiedTime().toInstant().getEpochSecond()),
                            "relative", String.join("/", segments)));
                }
                segments.remove(segments.size() - 1);
            }
        } catch (IOException | DirectoryIteratorException failure) {
            IOException e = failure instanceof IOException x ? x : ((DirectoryIteratorException) failure).getCause();
            String message = "files could not read directory: " + root + " (" + reason(e) + ")";
            if (segments.isEmpty()) throw error(line, 9, message);
            led.run.warnings.accept("warning: " + message + " at " + SOURCE + ":" + line + ":9 [2113]");
        }
    }

    private static boolean glob(String[] pattern, List<String> segments, boolean prefix) {
        boolean[] next = new boolean[segments.size() + 1];
        next[segments.size()] = !prefix;
        for (int p = pattern.length - 1; p >= 0; p--) {
            boolean[] row = new boolean[next.length];
            row[segments.size()] = prefix || pattern[p].equals("**") && next[segments.size()];
            for (int s = segments.size() - 1; s >= 0; s--) {
                String segment = segments.get(s);
                row[s] = pattern[p].equals("**")
                        ? next[s] || !segment.startsWith(".") && row[s + 1]
                        : next[s + 1] && segment(pattern[p], segment);
            }
            next = row;
        }
        return next[0];
    }

    private static boolean segment(String pattern, String name) {
        if (name.startsWith(".") && !pattern.startsWith(".")) return false;
        byte[] pat = pattern.getBytes(UTF_8), text = name.getBytes(UTF_8);
        int p = 0, t = 0, star = -1, mark = 0;
        while (t < text.length) {
            if (p < pat.length) {
                if (pat[p] == '*') {
                    star = ++p;
                    mark = t;
                    continue;
                }
                int after = pat[p] == '[' ? bracket(pat, p, text[t]) : -1;
                if (after > 0 || after < 0 && (pat[p] == '?' || pat[p] == text[t])) {
                    p = after > 0 ? after : p + 1;
                    t++;
                    continue;
                }
            }
            if (star < 0) return false;
            p = star;
            t = ++mark;
        }
        while (p < pat.length && pat[p] == '*') p++;
        return p == pat.length;
    }

    private static int bracket(byte[] pattern, int at, byte value) {
        int i = at + 1;
        boolean negate = i < pattern.length && (pattern[i] == '!' || pattern[i] == '^');
        if (negate) i++;
        boolean matched = false, first = true;
        while (i < pattern.length && (pattern[i] != ']' || first)) {
            first = false;
            if (i + 2 < pattern.length && pattern[i + 1] == '-' && pattern[i + 2] != ']') {
                int v = Byte.toUnsignedInt(value);
                matched |= Byte.toUnsignedInt(pattern[i]) <= v && v <= Byte.toUnsignedInt(pattern[i + 2]);
                i += 3;
            } else {
                matched |= pattern[i++] == value;
            }
        }
        if (i == pattern.length) return -1;
        return matched != negate ? i + 1 : 0;
    }

    public static Ledger taken(Ledger led, Object entry, Object meta) {
        var e = keyedEntry(entry, "identity", 558, 13, "intake.taken expects an entry from intake.arrived"
                + " (it carries the identity that scan computed). Passing a bare path would make this recompute it,"
                + " which under identity \"content\" means hashing every file twice.");
        try {
            PersistJson.encode(meta);
        } catch (PersistJson.Unencodable invalid) {
            throw error(566, 13, "intake.taken: meta must be representable as JSON -- numbers, text, booleans, nothing, arrays and records."
                    + " A datetime or a duration is refused; store to_epoch(when) and seconds instead, which is what this library does with its own times.");
        }
        Object modified = field(e, "modified", 577, 49);
        var row = record("at", now(led), "path", field(e, "path", 574, 25), "relative", field(e, "relative", 575, 29),
                "size", field(e, "size", 576, 25), "modified", modified == UNKNOWN ? NOTHING : epoch(led, (GbDateTime) modified),
                "meta", meta, "archived_at", NOTHING, "archived_to", NOTHING, "keep_seconds", NOTHING, "purged_at", NOTHING);
        if (led.identity().equals("path+content")) row.put("content", digest(led, e));
        String id = text(e.get("identity"));
        journal(led, id, row);
        return led.updated(id, row, true);
    }

    private static void journal(Ledger led, String id, Map<String, Object> row) {
        var value = record("id", id);
        value.putAll(row);
        try {
            Files.writeString(Path.of(led.journal()), PersistJson.encode(value) + "\n", UTF_8, CREATE, APPEND);
        } catch (IOException e) {
            throw io(630, 9, e);
        }
    }

    public static String setAside(Object entry, Object options) {
        var e = keyedEntry(entry, "repeats", 502, 13, "intake.set_aside expects an entry from intake.repeats."
                + " A file that has not been taken is taken or left where it is; one that has is archived with intake.archive.");
        if (!(options instanceof Map<?, ?> m) || !m.containsKey("to")) throw error(509, 13,
                "intake.set_aside expects { to: {dir}\"...\" }, the directory the repeat is moved into.");
        var opts = map(options);
        keys("intake.set_aside", opts, ASIDE_OPTIONS, 515, 17);
        boolean replace = replace(opts, "intake.set_aside", 523, 17);
        String target = GbFs.joinPath(normalRoot(opts.get("to")), field(e, "relative", 531, 39));
        move("intake.set_aside", text(field(e, "path", 800, 24)), target, replace);
        return target;
    }

    public static Ledger archive(Ledger led, Object entry, Object options) {
        String who = "intake.archive";
        if (!(options instanceof Map<?, ?>)) throw error(649, 13,
                "intake.archive expects an options record, for example { to: {dir}\"/data/archive\", keep: 180 days }");
        var opts = map(options);
        keys(who, opts, ARCHIVE_OPTIONS, 656, 17);
        if (!opts.containsKey("to")) throw error(663, 13, "intake.archive: to: is required -- the directory"
                + " the file is moved into. Its tree is mirrored from the directory that was scanned, so 2026/Q1/vendor.xlsx lands under 2026/Q1.");
        if (!opts.containsKey("keep")) throw error(670, 13, "intake.archive: keep: is required -- how long the"
                + " archived file is kept, as a duration, for example 180 days. `purge` reads it from the"
                + " entry, so retention travels with the file and two feeds into one archive may differ.");
        if (!(opts.get("keep") instanceof GbDuration keep)) throw error(678, 13,
                "intake.archive: keep: must be a duration, for example 180 days or 12 hours, not "
                        + type(opts.get("keep")) + ". A bare number has no unit, which is the mistake a duration literal makes impossible.");
        boolean replace = replace(opts, who, 689, 13);
        var e = keyedEntry(entry, "identity", 728, 13, "intake.archive expects an entry from intake.arrived.");
        String id = text(e.get("identity"));
        var rows = led.run.rows(led.change);
        String path = text(field(e, "path", 733, 57));
        if (!rows.containsKey(id)) throw error(733, 13, "intake.archive: " + path + " has not been taken yet."
                + " Call intake.taken first: purge will not delete anything the ledger does not record as archived, and an archive"
                + " with no entry behind it has nothing to record it in.");
        if (GbDurations.months(keep) != 0) throw error(859, 13, "intake.archive: keep: " + keep
                + " has no fixed length, because months and years vary. Say it in days, hours, minutes or seconds -- 180 days rather than 6 months.");
        long seconds = GbDurations.totalSeconds(keep);
        var row = new LinkedHashMap<>(map(rows.get(id)));
        if (field(row, "archived_at", 750, 16) != NOTHING) throw error(751, 13, "intake.archive: " + path
                + " was already archived to " + text(row.get("archived_to"))
                + ". Archiving twice would move a file that is no longer there and overwrite the record of where it went.");
        String target = GbFs.joinPath(normalRoot(opts.get("to")), field(e, "relative", 760, 40));
        move(who, path, target, replace);
        row.put("archived_at", now(led));
        row.put("archived_to", target);
        row.put("keep_seconds", seconds);
        journal(led, id, row);
        return led.updated(id, row, true);
    }

    private static boolean replace(Map<String, Object> opts, String who, int line, int col) {
        Object value = opts.getOrDefault("on_collision", "refuse");
        if (value.equals("replace")) return true;
        if (value.equals("refuse")) return false;
        throw error(line, col, who + ": on_collision must be \"refuse\" (the default) or \"replace\", not " + text(value));
    }

    private static void move(String who, String source, String target, boolean replace) {
        Path from = Path.of(source), to = Path.of(target);
        if (!replace && Files.exists(to)) {
            String doing = who.equals("intake.archive") ? "archiving" : "setting aside";
            throw error(793, 13, who + ": " + target + " already exists, so " + doing + " " + source
                    + " would overwrite it. Pass { on_collision: \"replace\" } to say that is what you want.");
        }
        if (!Files.exists(from)) throw error(802, 13, who + ": " + source
                + " is no longer there. Nothing was moved and the ledger is unchanged.");
        long before = fileSize(from, 807);
        ensureParent(target, 808, 9);
        try {
            Files.move(from, to, ATOMIC_MOVE, REPLACE_EXISTING);
            return;
        } catch (IOException failure) {
            if (!(failure instanceof AtomicMoveNotSupportedException f)
                    || !"Invalid cross-device link".equals(f.getReason())) {
                throw error(816, 17, who + ": could not move " + source + " to " + target
                        + " (could not atomically replace file: " + source + " -> " + target
                        + " (" + reason(failure) + ")). Nothing was moved.");
            }
        }
        try {
            Files.copy(from, to, REPLACE_EXISTING);
        } catch (IOException e) {
            throw io(823, 13, e);
        }
        long after = fileSize(to, 825);
        if (after != before) throw error(827, 17, who + ": " + target + " is " + after + " bytes where "
                + source + " is " + before + ". The original has NOT been removed.");
        deleteIfExists(source, 833, 13);
    }

    private static long fileSize(Path path, int line) {
        try {
            return new GbFs(Path.of("")).fileSize(new GbFs.FileRef(path.toString()));
        } catch (IOException e) {
            throw io(line, line == 807 ? 9 : 13, e);
        }
    }

    public static Map<String, Object> purge(Ledger led) { return purge(led, NOTHING); }

    public static Map<String, Object> purge(Ledger led, Object options) {
        if (options == NOTHING) options = Map.of();
        if (!(options instanceof Map<?, ?>)) throw error(889, 13,
                "intake.purge expects an options record, for example { dry_run: false }");
        var opts = map(options);
        keys("intake.purge", opts, PURGE_OPTIONS, 895, 17);
        Object flag = opts.getOrDefault("dry_run", true);
        if (!(flag instanceof Boolean dry)) throw error(904, 17,
                "intake.purge: dry_run must be true or false, not " + type(flag));
        long moment = now(led);
        Object asOf = opts.getOrDefault("as_of", date(led, moment));
        if (!(asOf instanceof GbDateTime dt)) throw error(915, 17,
                "intake.purge: as_of must be a datetime, not " + type(asOf));
        if (dt.timeOnly()) throw fault(921, 18,
                "to_epoch: a time-only value has no date and cannot be placed on the timeline");
        BigDecimal cutoff = BigDecimal.valueOf(epoch(led, dt));
        var rows = led.run.rows(led.change);
        var items = new ArrayList<Map<String, Object>>();
        long bytes = 0, purged = 0;
        for (var entry : rows.entrySet()) {
            String id = entry.getKey();
            var row = map(entry.getValue());
            Object archivedAt = field(row, "archived_at", 945, 20);
            if (archivedAt == NOTHING || field(row, "purged_at", 945, 51) != NOTHING) continue;
            BigDecimal archived = number(archivedAt, 946, 36);
            if (archived.add(number(field(row, "keep_seconds", 946, 41), 946, 36)).compareTo(cutoff) > 0) continue;
            bytes += number(row.get("size"), 948, 53).longValueExact();
            Object target = row.get("archived_to");
            items.add(record("identity", id, "archived_to", target, "relative", row.get("relative"),
                    "size", row.get("size"), "archived", date(led, archived.longValueExact())));
            if (!dry) {
                deleteIfExists(text(target), 957, 29);
                var next = new LinkedHashMap<>(row);
                next.put("purged_at", now(led));
                next.put("meta", Map.of());
                journal(led, id, next);
                led = led.updated(id, next, false);
                purged++;
            }
        }
        return record("dry_run", dry, "considered", rows.size(), "due", items.size(), "purged", purged,
                "bytes", bytes, "items", items, "ledger", led);
    }

    public static boolean seen(Ledger led, Map<String, Object> entry) {
        String id = entry.containsKey("identity") ? text(entry.get("identity")) : identity(led, entry);
        return led.run.rows(led.change).containsKey(id);
    }

    public static int countTaken(Ledger led) { return led.run.rows(led.change).size(); }

    public static Object entryFor(Ledger led, String id) {
        var rows = led.run.rows(led.change);
        return rows.containsKey(id) ? entry(led, map(rows.get(id))) : NOTHING;
    }

    private static Map<String, Object> entry(Ledger led, Map<String, Object> row) {
        var out = record("path", field(row, "path", 1001, 25), "relative", field(row, "relative", 1001, 43),
                "size", field(row, "size", 1001, 60), "meta", field(row, "meta", 1002, 25),
                "at", date(led, number(field(row, "at", 1002, 47), 1002, 42).longValueExact()),
                "archived_to", field(row, "archived_to", 1003, 32),
                "archived", UNKNOWN, "keep", UNKNOWN, "purged", UNKNOWN);
        out.put("modified", projectedDate(led, field(row, "modified", 1005, 14)));
        out.put("archived", projectedDate(led, field(row, "archived_at", 1013, 14)));
        out.put("purged", projectedDate(led, field(row, "purged_at", 1016, 14)));
        Object keep = field(row, "keep_seconds", 1019, 14);
        if (keep != NOTHING) out.put("keep", GbDuration.exactSeconds(number(keep, 1024, 35).longValueExact()));
        return out;
    }

    private static Object projectedDate(Ledger led, Object epoch) {
        return epoch == NOTHING ? UNKNOWN : date(led, number(epoch, 1008, 27).longValueExact());
    }

    private static long now(Ledger led) { return led.run.clock.instant().getEpochSecond(); }

    private static GbDateTime date(Ledger led, long epoch) {
        return GbDateTime.utc(Instant.ofEpochSecond(epoch));
    }

    private static long epoch(Ledger led, GbDateTime dt) {
        return dt.value().toEpochSecond(ZoneOffset.UTC);
    }

    private static String normalRoot(Object path) { return GbFs.directoryName(GbFs.joinPath(pathText(path), "x")); }

    private static String pathText(Object path) {
        if (path instanceof Path p) return p.toString();
        if (path instanceof GbFs.DirRef d) return d.path();
        if (path instanceof GbFs.FileRef f) return f.path();
        return text(path);
    }

    private static void ensureParent(String path, int line, int col) {
        try {
            Persist.ensureDir(GbFs.directoryName(path));
        } catch (IOException e) {
            throw io(line, col, e);
        }
    }

    private static void deleteIfExists(String name, int line, int column) {
        Path path = Path.of(name);
        if (!Files.exists(path)) return;
        try {
            if (Files.isDirectory(path) && !Files.isSymbolicLink(path)) throw new IOException("could not delete file: "
                    + name + " (Is a directory)");
            Files.delete(path);
        } catch (IOException e) {
            throw io(line, column, e);
        }
    }

    private static void keys(String who, Map<String, Object> opts, List<String> allowed, int line, int col) {
        for (String key : opts.keySet()) {
            if (!allowed.contains(key)) throw error(line, col,
                    who + ": unknown option '" + key + "'. Known options: " + String.join(", ", allowed));
        }
    }

    private static Map<String, Object> keyedEntry(Object value, String key, int line, int col, String message) {
        if (!(value instanceof Map<?, ?> map) || !map.containsKey(key)) throw error(line, col, message);
        return map(value);
    }

    private static Object field(Map<String, Object> row, String key, int line, int column) {
        if (!row.containsKey(key)) throw fault(line, column, "record has no field '" + key + "'");
        return row.get(key);
    }

    private static BigDecimal number(Object value, int line, int col) {
        if (value instanceof BigDecimal n) return n;
        if (value instanceof Integer n) return BigDecimal.valueOf(n);
        if (value instanceof Long n) return BigDecimal.valueOf(n);
        if (value instanceof GbNumber n) {
            if (n.kind() != GbNumber.Kind.INEXACT) return n.exactValue();
            try {
                return new BigDecimal(n.toString());
            } catch (NumberFormatException ignored) { }
        }
        throw fault(line, col, "comparison requires numbers");
    }

    private static String type(Object value) {
        if (value == NOTHING) return "nothing";
        if (value == UNKNOWN) return "unknown";
        if (value instanceof String) return "string";
        if (value instanceof Boolean) return "boolean";
        if (value instanceof Number || value instanceof GbNumber) return "number";
        if (value instanceof Map<?, ?>) return "record";
        if (value instanceof List<?>) return "array";
        if (value instanceof GbDateTime) return "datetime";
        if (value instanceof GbDuration) return "duration";
        return value == null ? "nothing" : value.getClass().getSimpleName();
    }

    private static boolean truth(Object value) {
        if (value == null || value == NOTHING) return false;
        if (value == UNKNOWN) throw fault(216, 13, "unknown cannot be used as a condition");
        if (value instanceof Boolean b) return b;
        if (value instanceof String s) return !s.isEmpty();
        if (value instanceof Map<?, ?> m) return !m.isEmpty();
        if (value instanceof List<?> l) return !l.isEmpty();
        if (value instanceof Number || value instanceof GbNumber) return number(value, 216, 13).signum() != 0;
        if (value instanceof GbDuration d) return !d.equals(GbDuration.exactSeconds(0));
        return true;
    }

    private static String text(Object value) { return value == null ? "nothing" : GbPrint.format(value); }

    @SuppressWarnings("unchecked")
    private static Map<String, Object> map(Object value) { return (Map<String, Object>) value; }

    private static Map<String, Object> frozen(Map<?, ?> value) {
        var copy = new LinkedHashMap<String, Object>();
        value.forEach((key, item) -> copy.put((String) key, freeze(item)));
        return Collections.unmodifiableMap(copy);
    }

    private static Object freeze(Object value) {
        if (value instanceof Map<?, ?> fields) return frozen(fields);
        if (value instanceof List<?> items) return items.stream().map(Intake::freeze).toList();
        return value;
    }

    private static String reason(IOException e) {
        if (e instanceof NoSuchFileException) return "No such file or directory";
        if (e instanceof AccessDeniedException) return "Permission denied";
        if (e instanceof NotDirectoryException) return "Not a directory";
        if (e instanceof FileSystemException f && f.getReason() != null) return f.getReason();
        return e.getMessage();
    }

    private static GbError io(int line, int col, IOException error) { return error(line, col, reason(error)); }

    private static GbError error(int line, int col, String message) {
        return new GbError(message, 1004, SOURCE, line, col);
    }

    private static GbError fault(int line, int col, String message) {
        return new GbError(message, 1003, SOURCE, line, col);
    }
}
