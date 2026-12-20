package org.gbasic.migration.examples;

import java.io.IOException;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.AccessDeniedException;
import java.nio.file.FileSystemException;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;

import org.gbasic.migration.runtime.GbNumber;
import org.gbasic.migration.runtime.GbPrint;
import org.gbasic.migration.stdlib.Persist;

public final class PersistTest {
    static final String HOME = "/tmp/gbasic_persist_example";
    private static final String SOURCE = "examples/persist_test.bas";
    private static final String LIBRARY = "examples/../stdlib/persist.bas";

    private PersistTest() {}

    public static void main(String[] args) {
        int status = run(HOME, System.out, System.err);
        if (status != 0) {
            System.exit(status);
        }
    }

    /** examples/persist_test.bas:7-34 with the home directory of line 10 injectable for tests. */
    static int run(String home, PrintStream out, PrintStream err) {
        try {
            body(home, out);
            return 0;
        } catch (Failure failure) {
            GbPrint.print(err, "runtime error at " + failure.getMessage());
            return 1;
        }
    }

    private static void body(String home, PrintStream out) throws Failure {
        // examples/persist_test.bas:11 -> stdlib/persist.bas:44 make_dir(path, { parents: true })
        try {
            Persist.ensureDir(home);
        } catch (IOException e) {
            throw new Failure(LIBRARY + ":44:9: " + e.getMessage());
        }

        // examples/persist_test.bas:13-15
        Map<String, Object> settings = new LinkedHashMap<>();
        settings.put("schema_version", GbNumber.integer(1));
        settings.put("theme", "dark");
        settings.put("recent", GbNumber.integer(10));
        try {
            Persist.writeAtomic(home + "/settings.json", settings);
        } catch (IOException e) {
            throw atomicFailure(e, 59, 61);
        }
        Persist.ReadStatus st = Persist.readStatus(home + "/settings.json");
        Map<?, ?> value = (Map<?, ?>) st.value();
        GbPrint.print(out, "loaded status=" + st.status() + " theme=" + GbPrint.format(value.get("theme"))
                + " recent=" + GbPrint.format(value.get("recent")));

        // examples/persist_test.bas:18-19
        Persist.ReadStatus missing = Persist.readStatus(home + "/absent.json");
        GbPrint.print(out, "absent status=" + missing.status());

        // examples/persist_test.bas:22-25: a plain `write` (not atomic) of malformed JSON.
        String bad = home + "/broken.json";
        writeFile(bad, "{ this is not json ]", 23);
        Persist.ReadStatus corrupt = Persist.readStatus(home + "/broken.json");
        GbPrint.print(out, "corrupt status=" + corrupt.status() + " reported=" + !corrupt.message().isEmpty());

        // examples/persist_test.bas:28-33
        try {
            Persist.writeTextAtomic(home + "/notes.txt", "line one" + "\n");
        } catch (IOException e) {
            throw atomicFailure(e, 73, 75);
        }
        String back = readFile(home + "/notes.txt", 32);
        GbPrint.print(out, "text roundtrip=" + back.equals("line one" + "\n"));
    }

    /** stdlib/persist.bas:57-61 / 71-75: the scratch write fails at the `write` line, the rename at the next. */
    private static Failure atomicFailure(IOException e, int writeLine, int replaceLine) {
        int line = e.getMessage().startsWith("could not write file: ") ? writeLine : replaceLine;
        return new Failure(LIBRARY + ":" + line + ":9: " + e.getMessage());
    }

    static void writeFile(String path, String text, int line) throws Failure {
        try {
            Files.writeString(Path.of(path), text, StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new Failure(SOURCE + ":" + line + ":3: could not write file: " + path + " (" + reason(e) + ")");
        }
    }

    static String readFile(String path, int line) throws Failure {
        try {
            return Files.readString(Path.of(path), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new Failure(SOURCE + ":" + line + ":3: could not read file: " + path + " (" + reason(e) + ")");
        }
    }

    private static String reason(IOException e) {
        if (e instanceof NoSuchFileException) return "No such file or directory";
        if (e instanceof AccessDeniedException) return "Permission denied";
        if (e instanceof FileSystemException f && f.getReason() != null) return f.getReason();
        return e.getMessage();
    }

    static final class Failure extends Exception {
        private static final long serialVersionUID = 1L;

        Failure(String located) {
            super(located);
        }
    }
}
