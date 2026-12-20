package org.gbasic.migration.examples;

import java.io.IOException;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.time.Clock;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.gbasic.migration.runtime.GbCodec;
import org.gbasic.migration.runtime.GbFiles;
import org.gbasic.migration.runtime.GbPrint;
import org.gbasic.migration.stdlib.Persist;

import static org.gbasic.migration.runtime.GbPrint.Missing.NOTHING;
import static org.gbasic.migration.runtime.GbPrint.Missing.UNKNOWN;

public final class PersistStoreTest {
    private static final String SOURCE = "examples/persist_store_test.bas";
    private static final String DEFAULT_DIR = "/tmp/gbasic_stu_store";

    private final PrintStream out;
    private final PrintStream err;
    private final Clock clock;
    private final String dir;

    private PersistStoreTest(PrintStream out, PrintStream err, Clock clock, String dir) {
        this.out = out;
        this.err = err;
        this.clock = clock;
        this.dir = dir;
    }

    public static void main(String[] args) {
        int status = run(args, DEFAULT_DIR, System.out, System.err, Clock.systemUTC());
        if (status != 0) {
            System.exit(status);
        }
    }

    static int run(String[] args, String defaultDir, PrintStream out, PrintStream err, Clock clock) {
        String mode = args.length > 0 ? args[0] : "";
        String dir = args.length > 1 ? args[1] : defaultDir;
        try {
            PersistExampleIo.ensureDir(dir);
            var driver = new PersistStoreTest(out, err, clock, dir);
            switch (mode) {
                case "status" -> driver.status();
                case "dialect" -> driver.dialect();
                case "roundtrip" -> driver.roundtrip();
                case "speed" -> driver.speed();
                default -> { }
            }
            return 0;
        } catch (IOException e) {
            GbPrint.print(err, e.getMessage());
            return 1;
        }
    }

    private void status() throws IOException {
        print("-- missing");
        show("no file        ", read("absent.json"));

        print("-- loaded");
        write("good.json", record("schema_version", 1, "name", "ws", "n", 42));
        show("written by us  ", read("good.json"));

        print("-- corrupt: every way a store file can be broken");
        putAndShow("c1.json", "{ this is not json ]", "garbage        ", 57);
        putAndShow("c2.json", "{\"a\":1", "truncated      ", 59);
        putAndShow("c3.json", "", "empty file     ", 61);
        putAndShow("c4.json", "{\"a\":\"unterminated}", "unterminated   ", 63);
        putAndShow("c5.json", "{\"a\":1}trailing", "trailing text  ", 65);
        print("corrupt file still on disk bytes=" + new GbFiles(Path.of("."), SOURCE, 48)
                .fileSize(path("c1.json"), 72));
    }

    private void dialect() throws IOException {
        print("-- gBASIC dialect (hand-edited store)");
        putAndShow("d1.json", "{\"a\":nothing}", "bare nothing   ", 83);
        putAndShow("d2.json", "{\"a\":unknown}", "bare unknown   ", 85);
        putAndShow("d3.json", "{\"a\":+1}", "leading plus   ", 87);
        write("d4.json", record("a", NOTHING, "b", 1));
        byte[] raw = new GbFiles(Path.of("."), SOURCE, 25).read(path("d4.json"), 95);
        print("we write      " + new String(raw, StandardCharsets.UTF_8));
        print("refuses unknown=" + !GbCodec.jsonEncodable(record("a", UNKNOWN)));
    }

    private void roundtrip() throws IOException {
        var samples = List.of(
                record("schema_version", 1, "active_workspace", "ws-1", "next_ws", 2),
                record("schema_version", 1, "id", "ws-1", "name", "member analytics",
                        "projects", List.of(record("id", "proj-1", "name", "A", "path", "/p/a")),
                        "nav", record("selected_path", "/p/a/main.bas", "expanded", List.of("/p/a/src"))),
                record("schema_version", 1, "window", record("width", 1024, "height", 768, "maximized", true),
                        "recent_files", List.of("/a.bas", "/b.bas")),
                record("schema_version", 1, "unicode", "héllo → wörld ✓", "escaped", "q\" b\\ n\n t\t"),
                record("schema_version", 1, "deep",
                        record("a", record("b", record("c", record("d", List.of(1, 2, record("e", "f"))))))));
        for (int i = 0; i < samples.size(); i++) {
            String file = "rt" + i + ".json";
            var sample = samples.get(i);
            write(file, sample);
            var st = read(file);
            boolean same = st.status().equals("loaded") && GbCodec.jsonEncode(st.value()).equals(GbCodec.jsonEncode(sample));
            print("sample " + i + " status=" + st.status() + " identical=" + same);
        }
    }

    private void speed() throws IOException {
        var results = new ArrayList<Map<String, Object>>();
        for (int s = 1; s <= 12; s++) {
            for (int r = 0; r < 20; r++) {
                results.add(record(
                        "result_id", "res-" + results.size(), "section_id", "sec-" + s,
                        "section_fingerprint", "771125435:882236546",
                        "section_kind", "statements", "section_name", NOTHING,
                        "started_epoch", 1785289530 + r, "finished_epoch", 1785289531 + r,
                        "duration_seconds", 1, "outcome", "finished", "exit_code", 0, "signal", 0,
                        "success", true, "reason", "", "message", "", "split_out", "marked",
                        "split_err", "unavailable", "split_reason", "",
                        "captures", record("out_prefix", 4, "out_target", 2, "err_prefix", 0, "err_target", 0),
                        "truncated", List.of(), "attribution", List.of(), "run_seq", r + 1));
            }
        }
        write("big.json", record("schema_version", 1, "doc_path", "/proj/big.bas",
                "next_result", results.size() + 1, "results", results));
        print("index_bytes_over_100k=" + (new GbFiles(Path.of("."), SOURCE, 38)
                .fileSize(path("big.json"), 156) > 100000));
        print("records=" + results.size());

        long start = clock.instant().getEpochSecond();
        var st = read("big.json");
        long elapsed = clock.instant().getEpochSecond() - start;
        var stored = (Map<?, ?>) st.value();
        print("status=" + st.status() + " restored=" + ((List<?>) stored.get("results")).size());
        print("open_under_5s=" + (elapsed < 5));
    }

    private void show(String label, Persist.ReadStatus st) {
        String line = label + " status=" + st.status();
        if (st.status().equals("loaded")) {
            line += " value=" + (GbCodec.jsonEncodable(st.value())
                    ? GbCodec.jsonEncode(st.value()) : "(holds a value JSON cannot express)");
        }
        if (!st.message().isEmpty()) {
            line += " message=<" + st.message() + ">";
        }
        print(line);
    }

    private void putAndShow(String file, String text, String label, int callerLine) throws IOException {
        try {
            new GbFiles(Path.of("."), SOURCE, 3).write(path(file), text, 30);
        } catch (IOException failure) {
            throw new IOException(failure.getMessage() + "\n  in put  " + SOURCE + ":30:3"
                    + "\n  in main  " + SOURCE + ":" + callerLine + ":5", failure);
        }
        show(label, read(file));
    }

    private Persist.ReadStatus read(String file) {
        return Persist.readStatus(path(file), code -> GbPrint.print(err,
                "warning: try_decode: the text begins with a UTF-8 byte-order mark (EF BB BF, written by Windows tools "
                        + "before the first character); it was skipped at examples/../stdlib/persist.bas:129:9 [" + code + "]"));
    }

    private void write(String file, Object value) throws IOException {
        PersistExampleIo.writeAtomic(path(file), value);
    }

    private String path(String file) {
        return dir + "/" + file;
    }

    private void print(String line) {
        GbPrint.print(out, line);
    }

    private static Map<String, Object> record(Object... fields) {
        var value = new LinkedHashMap<String, Object>();
        for (int i = 0; i < fields.length; i += 2) {
            value.put((String) fields[i], fields[i + 1]);
        }
        return value;
    }
}
