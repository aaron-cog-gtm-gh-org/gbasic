package org.gbasic.migration.stdlib;

import org.gbasic.migration.runtime.GbNumber;
import org.gbasic.migration.runtime.Money;
import org.gbasic.migration.runtime.GoldenTestSupport;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.gbasic.migration.runtime.GbPrint.Missing.NOTHING;
import static org.gbasic.migration.runtime.GbPrint.Missing.UNKNOWN;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PersistTest {
    @Test
    void persistReadDoesNotCreateMissingParentDirectory() {
        String path = root.resolve("not-created/value.json").toString();
        assertEquals("missing", Persist.readStatus(path).status());
        assertEquals(false, java.nio.file.Files.exists(root.resolve("not-created")));
    }

    @TempDir Path root;

    @Test
    void pA_directoryCreationAndAtomicReplacement() throws IOException {
        String dir = root + "/settings/state";
        String file = dir + "/app.json";
        assertEquals(new Persist.ReadStatus("missing", NOTHING, ""), Persist.readStatus(file));
        assertSame(NOTHING, Persist.ensureDir(dir));
        assertSame(NOTHING, Persist.ensureDir(dir));
        assertSame(NOTHING, Persist.writeAtomic(file, "old"));
        var value = new LinkedHashMap<String, Object>();
        value.put("exact", GbNumber.integer(9007199254740993L));
        value.put("fraction", GbNumber.parse("0.100000000000000001"));
        value.put("items", List.of(true, NOTHING, "a\0\t\b\"ä", Map.of()));
        assertSame(NOTHING, Persist.writeAtomic(file, value));
        assertEquals("{\"exact\":9007199254740993,\"fraction\":0.100000000000000001,"
                + "\"items\":[true,null,\"a\\u0000\\t\\u0008\\\"ä\",{}]}", Files.readString(Path.of(file)));
        var status = Persist.readStatus(file);
        assertEquals("loaded", status.status());
        assertEquals("", status.message());
        var record = (Map<?, ?>) status.value();
        assertEquals(List.of("exact", "fraction", "items"), new ArrayList<>(record.keySet()));
        var exact = (GbNumber) record.get("exact");
        assertEquals(GbNumber.Kind.INTEGER, exact.kind());
        assertEquals(9007199254740993L, exact.exactValue().longValueExact());
        var fraction = (GbNumber) record.get("fraction");
        assertEquals(GbNumber.Kind.DECIMAL, fraction.kind());
        assertEquals("0.100000000000000001", fraction.toString());
        assertEquals(value.get("items"), record.get("items"));
        assertFalse(Files.exists(Path.of(file + ".tmp")));
        var conflict = assertThrows(IOException.class, () -> Persist.ensureDir(file + "/nested"));
        assertEquals("could not create directory: " + file + " exists and is not a directory", conflict.getMessage());
        assertEquals("make_dir: the path is empty", assertThrows(IOException.class, () -> Persist.ensureDir("")).getMessage());
    }

    @Test
    void pB_preflightAndAtomicRefusals() throws IOException {
        String file = root + "/raw";
        Persist.writeTextAtomic(file, "{literal}\r\n\0ä");
        for (Object value : List.of(UNKNOWN, List.of(UNKNOWN), Money.of("USD", "1"), Double.NaN)) {
            var e = assertThrows(IllegalArgumentException.class, () -> Persist.writeAtomic(file, value));
            assertEquals("persist: value is not JSON-encodable for " + file, e.getMessage());
            assertFalse(Files.exists(Path.of(file + ".tmp")));
        }
        assertEquals("{literal}\r\n\0ä", Files.readString(Path.of(file)));
        Path target = Files.createDirectory(root.resolve("directory"));
        var rename = assertThrows(IOException.class, () -> Persist.writeTextAtomic(target.toString(), "scratch"));
        assertTrue(rename.getMessage().startsWith("could not atomically replace file: " + target + ".tmp -> " + target));
        assertEquals("scratch", Files.readString(Path.of(target + ".tmp")));
        assertTrue(Files.isDirectory(target));
        var write = assertThrows(IOException.class, () -> Persist.writeTextAtomic(root + "/missing/file", "x"));
        assertEquals("could not write file: " + root + "/missing/file.tmp (No such file or directory)", write.getMessage());
        assertFalse(Files.exists(root.resolve("missing")));
    }

    @Test
    void unsupportedBigDecimalsDoNotReplaceReadableState() throws IOException {
        String file = root.resolve("decimal.json").toString();
        Persist.writeAtomic(file, GbNumber.integer(123));
        for (String literal : List.of("1000000000000.00499949", "1E+309")) {
            BigDecimal value = new BigDecimal(literal);
            var refusal = assertThrows(IllegalArgumentException.class, () -> Persist.writeAtomic(file, value));
            assertEquals("persist: value is not JSON-encodable for " + file, refusal.getMessage());
            assertFalse(Files.exists(Path.of(file + ".tmp")));
            assertEquals("123", Files.readString(Path.of(file)));
            var status = Persist.readStatus(file);
            assertEquals("loaded", status.status());
            assertEquals(123L, ((GbNumber) status.value()).exactValue().longValueExact());
            assertEquals("", status.message());
        }
    }

    @Test
    void nativeDecimalLiteralRoundsBeforePersisting() throws IOException {
        String file = root.resolve("native-decimal.json").toString();
        var number = GbNumber.parse("1000000000000.00499949");
        assertEquals(GbNumber.Kind.INEXACT, number.kind());
        Persist.writeAtomic(file, number);
        assertEquals("1000000000000.005", Files.readString(Path.of(file)));
        var status = Persist.readStatus(file);
        assertEquals("loaded", status.status());
        assertEquals("1000000000000.005", status.value().toString());
        assertEquals("", status.message());
    }

    @Test
    void pC_statusGolden() throws IOException {
        var repo = Path.of(System.getProperty("gbasic.repo.root"));
        GoldenTestSupport.assertStdoutAgainst(repo.resolve("tests/persist/status.out"), args -> {
            try {
                System.out.println("-- missing");
                show("no file        ", Persist.readStatus(root + "/absent.json"));
                System.out.println("-- loaded");
                var good = new LinkedHashMap<String, Object>();
                good.put("schema_version", 1);
                good.put("name", "ws");
                good.put("n", 42);
                Persist.writeAtomic(root + "/good.json", good);
                show("written by us  ", Persist.readStatus(root + "/good.json"));
                System.out.println("-- corrupt: every way a store file can be broken");
                show("garbage        ", seed("c1", "{ this is not json ]"));
                show("truncated      ", seed("c2", "{\"a\":1"));
                show("empty file     ", seed("c3", ""));
                show("unterminated   ", seed("c4", "{\"a\":\"unterminated}"));
                show("trailing text  ", seed("c5", "{\"a\":1}trailing"));
                System.out.println("corrupt file still on disk bytes=" + Files.size(root.resolve("c1")));
            } catch (IOException e) {
                throw new UncheckedIOException(e);
            }
        });
    }

    @Test
    void pC_dialectAndReadDiagnostics() throws IOException {
        assertEquals(new Persist.ReadStatus("corrupt", NOTHING,
                "could not read file: " + root + " (Is a directory)"), Persist.readStatus(root.toString()));
        var warnings = new ArrayList<Integer>();
        Path bom = Files.writeString(root.resolve("unknown"), "\uFEFF unknown");
        assertEquals(new Persist.ReadStatus("loaded", UNKNOWN, ""), Persist.readStatus(bom.toString(), warnings::add));
        assertEquals(List.of(2132), warnings);
        assertEquals(new Persist.ReadStatus("loaded", NOTHING, ""), seed("nothing", "nothing"));
        assertEquals(new Persist.ReadStatus("loaded", true, ""), seed("flag", "true\0ignored in the dialect"));
        assertEquals("1", seed("plus", "+1").value().toString());
        assertEquals("16", seed("hex", "0x10").value().toString());
        assertEquals("-inf", seed("inf", "-inf").value().toString());
        assertEquals("🚀\0", seed("surrogate", "\"\\ud83d\\ude80\\u0000\"").value());
        assertEquals("expected ':' at byte 5 (line 1, column 6)", seed("colon", "{\"a\" 1}").message());
        assertEquals("the key \"é\" is written twice in one object at byte 10 (line 2, column 1)",
                seed("duplicate", "{\"é\": 1,\n\"é\": 0}").message());
        assertEquals("expected value at byte 3 (line 1, column 4)", seed("trailing-comma", "[1,]").message());
        assertEquals("invalid escape sequence at byte 3 (line 1, column 4)", seed("escape", "\"\\x\"").message());
        assertEquals("invalid number at byte 0 (line 1, column 1)", seed("overflow", "1e999").message());
        assertEquals("expected ',' or ']' at byte 3 (line 1, column 4)", seed("array-separator", "[1 2]").message());
        assertEquals("{\"é\": 1,\n\"é\": 0}", Files.readString(root.resolve("duplicate")));
        assertEquals("file modifier: a path cannot contain an interior NUL byte",
                assertThrows(IllegalArgumentException.class, () -> Persist.readStatus("bad\0path")).getMessage());
    }

    private Persist.ReadStatus seed(String name, String input) throws IOException {
        Path path = Files.writeString(root.resolve(name), input);
        return Persist.readStatus(path.toString());
    }

    private void show(String label, Persist.ReadStatus status) throws IOException {
        String line = label + " status=" + status.status();
        if (status.status().equals("loaded")) {
            Path display = root.resolve("display");
            Persist.writeAtomic(display.toString(), status.value());
            line += " value=" + Files.readString(display);
        }
        if (!status.message().isEmpty()) line += " message=<" + status.message() + ">";
        System.out.println(line);
    }
}
