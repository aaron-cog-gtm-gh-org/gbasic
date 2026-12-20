package org.gbasic.migration.runtime;

import java.io.ByteArrayOutputStream;
import java.nio.BufferUnderflowException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.StandardCharsets;
import java.time.DateTimeException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.gbasic.migration.runtime.GbPrint.Missing.NOTHING;
import static org.gbasic.migration.runtime.GbPrint.Missing.UNKNOWN;

/** gBS v3 codec for the values used by the standalone array and serialization examples. */
public final class GbSerialization {
    private static final int MAGIC_AND_VERSION = 0x67425303;
    private static final int MAX_DEPTH = 256;
    // include/serialize_tags.h
    private static final int NULL = 1, MISSING = 2, BOOL = 3, NUMBER = 4, STRING = 5,
            ARRAY = 6, RECORD = 7, DATETIME = 8, MONEY = 10;
    private static final int EXACT_INTEGER = 1;
    private static final int DAY_PRECISION = 3;
    private static final int USD_NUMERIC = 840;
    private static final Money.Unit USD = Money.Unit.iso("USD");

    private GbSerialization() {}

    /** The binary string uses one Latin-1 code unit per wire byte, including NUL. */
    public static String serialize(Object value) {
        var out = new ByteArrayOutputStream();
        out.writeBytes(new byte[]{'g', 'B', 'S', 3});
        writeValue(out, value, 0);
        return out.toString(StandardCharsets.ISO_8859_1);
    }

    public static Object deserialize(String packet) {
        if (!StandardCharsets.ISO_8859_1.newEncoder().canEncode(packet)) {
            throw new IllegalArgumentException("deserialize: expected a binary string");
        }
        var in = ByteBuffer.wrap(packet.getBytes(StandardCharsets.ISO_8859_1));
        if (in.remaining() < Integer.BYTES || in.getInt() != MAGIC_AND_VERSION) {
            throw new IllegalArgumentException("deserialize: expected a gBS version 3 frame");
        }
        in.order(ByteOrder.LITTLE_ENDIAN);
        try {
            Object value = readValue(in, 0);
            if (in.hasRemaining()) {
                throw corrupt();
            }
            return value;
        } catch (BufferUnderflowException | CharacterCodingException | DateTimeException e) {
            throw corrupt();
        }
    }

    public static List<Object> deserializeArray(String packet) {
        if (deserialize(packet) instanceof List<?> array) {
            return new ArrayList<>(array);
        }
        throw new IllegalArgumentException("deserialize: expected an array");
    }

    private static void writeValue(ByteArrayOutputStream out, Object value, int depth) {
        if (depth > MAX_DEPTH) {
            throw new IllegalArgumentException("serialize: value nested too deeply (possible cycle)");
        }
        if (value == NOTHING) {
            out.write(NULL);
        } else if (value == UNKNOWN) {
            out.write(MISSING);
        } else if (value instanceof Boolean flag) {
            out.write(BOOL);
            out.write(flag ? 1 : 0);
        } else if (value instanceof GbNumber n && n.kind() == GbNumber.Kind.INTEGER) {
            out.write(NUMBER);
            out.write(EXACT_INTEGER);
            writeLittleEndian(out, n.exactValue().longValueExact(), Long.BYTES);
        } else if (value instanceof String text) {
            out.write(STRING);
            writeText(out, text);
        } else if (value instanceof List<?> array) {
            out.write(ARRAY);
            writeCount(out, array.size());
            for (Object item : array) {
                writeValue(out, item, depth + 1);
            }
        } else if (value instanceof Map<?, ?> record) {
            out.write(RECORD);
            writeCount(out, record.size());
            for (var field : record.entrySet()) {
                if (!(field.getKey() instanceof String name)) {
                    throw new IllegalArgumentException("serialize: expected a text field name");
                }
                writeText(out, name);
                writeValue(out, field.getValue(), depth + 1);
            }
        } else if (value instanceof GbDateTime date && date.precision() == GbDateTime.Precision.DAY) {
            var fields = date.value();
            out.write(DATETIME);
            writeLittleEndian(out, fields.getYear(), Integer.BYTES);
            writeLittleEndian(out, fields.getMonthValue(), Integer.BYTES);
            writeLittleEndian(out, fields.getDayOfMonth(), Integer.BYTES);
            writeLittleEndian(out, 0, Integer.BYTES);
            writeLittleEndian(out, 0, Integer.BYTES);
            writeLittleEndian(out, 0, Integer.BYTES);
            out.write(0);
            out.write(DAY_PRECISION);
        } else if (value instanceof Money money && money.currency().equals(USD)) {
            out.write(MONEY);
            writeLittleEndian(out, money.units(), Long.BYTES);
            out.write(USD.minorDigits());
            writeLittleEndian(out, USD_NUMERIC, Short.BYTES);
            out.writeBytes(new byte[]{3, 'U', 'S', 'D'});
        } else {
            throw new IllegalArgumentException("serialize: value type not supported by the example codec");
        }
    }

    private static void writeLittleEndian(ByteArrayOutputStream out, long value, int bytes) {
        for (int i = 0; i < bytes; i++) {
            out.write((int) (value >>> (i * 8)));
        }
    }

    private static void writeText(ByteArrayOutputStream out, String text) {
        byte[] bytes = text.getBytes(StandardCharsets.UTF_8);
        writeCount(out, bytes.length);
        out.writeBytes(bytes);
    }

    private static void writeCount(ByteArrayOutputStream out, int count) {
        while (count >= 128) {
            out.write((count & 127) | 128);
            count >>>= 7;
        }
        out.write(count);
    }

    private static Object readValue(ByteBuffer in, int depth) throws CharacterCodingException {
        if (depth > MAX_DEPTH) {
            throw corrupt();
        }
        return switch (in.get()) {
            case NULL -> NOTHING;
            case MISSING -> UNKNOWN;
            case BOOL -> readBoolean(in);
            case NUMBER -> {
                if (in.get() != EXACT_INTEGER) {
                    throw corrupt();
                }
                yield GbNumber.integer(in.getLong());
            }
            case STRING -> readText(in);
            case ARRAY -> {
                int size = readCount(in);
                List<Object> array = new ArrayList<>();
                for (int i = 0; i < size; i++) {
                    array.add(readValue(in, depth + 1));
                }
                yield array;
            }
            case RECORD -> {
                int size = readCount(in);
                Map<String, Object> record = new LinkedHashMap<>();
                for (int i = 0; i < size; i++) {
                    String key = readText(in);
                    record.put(key, readValue(in, depth + 1));
                }
                yield record;
            }
            case DATETIME -> readDate(in);
            case MONEY -> readMoney(in);
            default -> throw corrupt();
        };
    }

    private static boolean readBoolean(ByteBuffer in) {
        return switch (in.get()) {
            case 0 -> false;
            case 1 -> true;
            default -> throw corrupt();
        };
    }

    private static GbDateTime readDate(ByteBuffer in) {
        var date = LocalDate.of(in.getInt(), in.getInt(), in.getInt());
        if (in.getInt() != 0 || in.getInt() != 0 || in.getInt() != 0
                || in.get() != 0 || in.get() != DAY_PRECISION) {
            throw corrupt();
        }
        return GbDateTime.date(date, GbDateTime.Precision.DAY);
    }

    private static Money readMoney(ByteBuffer in) {
        long units = in.getLong();
        if (in.get() != USD.minorDigits() || in.getShort() != USD_NUMERIC
                || in.get() != 3 || in.get() != 'U' || in.get() != 'S' || in.get() != 'D') {
            throw corrupt();
        }
        return new Money(USD, units);
    }

    private static int readCount(ByteBuffer in) {
        long count = 0;
        for (int shift = 0; shift <= 28; shift += 7) {
            int next = Byte.toUnsignedInt(in.get());
            count |= (long) (next & 127) << shift;
            if (next < 128) {
                if (count > in.remaining()) {
                    throw corrupt();
                }
                return (int) count;
            }
        }
        throw corrupt();
    }

    private static String readText(ByteBuffer in) throws CharacterCodingException {
        byte[] bytes = new byte[readCount(in)];
        in.get(bytes);
        return StandardCharsets.UTF_8.newDecoder().decode(ByteBuffer.wrap(bytes)).toString();
    }

    private static IllegalArgumentException corrupt() {
        return new IllegalArgumentException("deserialize: corrupt, truncated or unsupported serialized data");
    }
}
