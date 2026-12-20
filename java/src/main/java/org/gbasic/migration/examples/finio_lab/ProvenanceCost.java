package org.gbasic.migration.examples.finio_lab;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.gbasic.migration.runtime.GbError;
import org.gbasic.migration.runtime.GbNumber;
import org.gbasic.migration.runtime.GbPrint;
import org.gbasic.migration.runtime.GbText;
import org.gbasic.migration.runtime.GbValues;

/**
 * examples/finio_lab/provenance_cost.bas: three ways to hold where each
 * NACHA field came from (per_value, per_record, on_demand), built and then
 * queried by one fixed-stride workload. Arguments: [mode] [file] [queries].
 * Offsets count characters, as the source's len() and mid() do.
 */
public final class ProvenanceCost {
    record Field(String concept, int offset, int length) {}

    record Location(long record, long byteOffset, long byteLength) {}

    record SourceValue(String raw, Location location, String format, String revision) {}

    record SemanticValue(String concept, String value, List<SourceValue> sources, List<String> transformations) {}

    record Row(Map<String, String> values, Location location, String format, String revision) {}

    record OnDemand(List<String> lines, List<Long> offsets) {}

    record Answer(String raw, long record, long byteOffset, long byteLength) {}

    private ProvenanceCost() {}

    public static void main(String[] args) {
        run(args, Path.of(""));
    }

    /** main(args); the source's `return 1` for an unknown mode is returned, not an exit status. */
    static int run(String[] args, Path workingDirectory) {
        String mode = "per_value";
        String path = "nacha.txt";
        GbNumber queries = GbNumber.integer(1000);
        if (args.length > 0) {
            mode = args[0];
        }
        if (args.length > 1) {
            path = args[1];
        }
        if (args.length > 2) {
            queries = GbValues.number(args[2]);
        }

        List<Field> layout = layout();
        String text = read(workingDirectory.resolve(path), path);
        String[] lines = text.split("\n", -1);

        List<String> detail = new ArrayList<>();
        List<Long> offsets = new ArrayList<>();
        long pos = 0;
        for (String ln : lines) {
            if (ln.startsWith("6") && GbText.len(ln) >= 94) {
                detail.add(ln);
                offsets.add(pos);
            }
            pos = pos + GbText.len(ln) + 1;
        }

        Object store;
        switch (mode) {
            case "per_value" -> store = buildPerValue(detail, offsets, layout);
            case "per_record" -> store = buildPerRecord(detail, offsets, layout);
            case "on_demand" -> store = buildOnDemand(detail, offsets, layout);
            default -> {
                GbPrint.print("unknown mode: " + mode);
                return 1;
            }
        }

        GbPrint.print("MODE " + mode);
        GbPrint.print("RECORDS " + detail.size());
        GbPrint.print("FIELDS " + layout.size());
        GbPrint.print("LOCATIONS " + (long) detail.size() * layout.size());
        GbPrint.print("BUILT");

        long answered = 0;
        long checksum = 0;
        long q = 0;
        int nrec = detail.size();
        int nfld = layout.size();
        while (GbNumber.integer(q).compare(queries) == GbNumber.Order.LESS) {
            int r = (int) mod(Math.multiplyExact(q, 7919L), nrec);
            int fidx = (int) mod(Math.multiplyExact(q, 31L), nfld);
            Answer got;
            if (mode.equals("per_value")) {
                got = queryPerValue(cast(store), r, fidx, nfld);
            } else if (mode.equals("per_record")) {
                got = queryPerRecord(cast(store), layout, r, fidx);
            } else {
                got = queryOnDemand((OnDemand) store, layout, r, fidx);
            }
            checksum = checksum + got.byteOffset();
            answered = answered + 1;
            q = q + 1;
        }
        GbPrint.print("QUERIED " + answered);
        GbPrint.print("CHECKSUM " + checksum);
        return 0;
    }

    @SuppressWarnings("unchecked")
    private static <T> List<T> cast(Object store) {
        return (List<T>) store;
    }

    static long mod(long a, long b) {
        if (b == 0) {
            throw new GbError("mod by zero");
        }
        return Math.floorMod(a, b);
    }

    static String read(Path file, String shown) {
        try {
            return Files.readString(file, StandardCharsets.UTF_8);
        } catch (NoSuchFileException e) {
            throw new GbError("could not read file: " + shown + " (No such file or directory)", e);
        } catch (IOException e) {
            throw new GbError("could not read file: " + shown + " (" + e.getMessage() + ")", e);
        }
    }

    /** provenance_cost.bas:111-123: the NACHA entry detail layout. */
    static List<Field> layout() {
        return List.of(
                new Field("record_type", 0, 1),
                new Field("transaction_code", 1, 2),
                new Field("receiving_dfi", 3, 8),
                new Field("check_digit", 11, 1),
                new Field("account_number", 12, 17),
                new Field("amount", 29, 10),
                new Field("individual_id", 39, 15),
                new Field("individual_name", 54, 22),
                new Field("discretionary", 76, 2),
                new Field("addenda_flag", 78, 1),
                new Field("trace_number", 79, 15));
    }

    /** :128-154 */
    static List<SemanticValue> buildPerValue(List<String> detail, List<Long> offsets, List<Field> layout) {
        List<SemanticValue> out = new ArrayList<>();
        for (int r = 0; r < detail.size(); r++) {
            String ln = detail.get(r);
            long base = offsets.get(r);
            for (Field spec : layout) {
                String raw = GbText.mid(ln, spec.offset(), spec.length());
                out.add(new SemanticValue(spec.concept(), GbText.trim(raw),
                        List.of(new SourceValue(raw, new Location(r, base + spec.offset(), spec.length()),
                                "nacha", "2021")),
                        List.of("trim")));
            }
        }
        return out;
    }

    /** :156-162 */
    static Answer queryPerValue(List<SemanticValue> store, int r, int fidx, int nfld) {
        SourceValue sv = store.get(r * nfld + fidx).sources().get(0);
        return new Answer(sv.raw(), sv.location().record(), sv.location().byteOffset(), sv.location().byteLength());
    }

    /** :167-190 */
    static List<Row> buildPerRecord(List<String> detail, List<Long> offsets, List<Field> layout) {
        List<Row> rows = new ArrayList<>();
        for (int r = 0; r < detail.size(); r++) {
            String ln = detail.get(r);
            Map<String, String> vals = new LinkedHashMap<>();
            for (Field spec : layout) {
                vals.put(spec.concept(), GbText.trim(GbText.mid(ln, spec.offset(), spec.length())));
            }
            rows.add(new Row(vals, new Location(r, offsets.get(r), 94), "nacha", "2021"));
        }
        return rows;
    }

    /** :192-199: raw is the TRIMMED value in this mode (it reads row.values). */
    static Answer queryPerRecord(List<Row> store, List<Field> layout, int r, int fidx) {
        Row row = store.get(r);
        Field spec = layout.get(fidx);
        return new Answer(row.values().get(spec.concept()), row.location().record(),
                row.location().byteOffset() + spec.offset(), spec.length());
    }

    /** :205-207 */
    static OnDemand buildOnDemand(List<String> detail, List<Long> offsets, List<Field> layout) {
        return new OnDemand(detail, offsets);
    }

    /** :209-216 */
    static Answer queryOnDemand(OnDemand store, List<Field> layout, int r, int fidx) {
        String ln = store.lines().get(r);
        Field spec = layout.get(fidx);
        return new Answer(GbText.mid(ln, spec.offset(), spec.length()), r,
                store.offsets().get(r) + spec.offset(), spec.length());
    }
}
