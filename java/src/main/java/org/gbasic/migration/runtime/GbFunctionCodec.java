package org.gbasic.migration.runtime;

import java.io.ByteArrayOutputStream;
import java.nio.ByteBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;

/** The version 3 wire subset for functions, ordered records, text, and exact integers. */
public final class GbFunctionCodec {
    private static final byte[] HEADER = {'g', 'B', 'S', 3};
    private static final int NUMBER = 4;
    private static final int STRING = 5;
    private static final int RECORD = 7;
    private static final int FUNCTION = 14;
    private static final int EXACT_INTEGER = 1;
    private static final int MAX_DEPTH = 256;

    private final Map<GbFunction.Name, GbFunction> registry;

    public GbFunctionCodec(Map<GbFunction.Name, GbFunction> registry) {
        this.registry = Map.copyOf(registry);
    }

    public static final class FrameException extends IllegalArgumentException {
        private FrameException(String message) {
            super(message);
        }

        public int code() {
            return 1003;
        }
    }

    public byte[] serialize(Object value) {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        out.writeBytes(HEADER);
        writeValue(out, value, 0);
        return out.toByteArray();
    }

    public Object deserialize(Object value) {
        if (!(value instanceof byte[] bytes)) {
            throw new FrameException("deserialize: argument must be a string");
        }
        Reader in = new Reader(ByteBuffer.wrap(bytes));
        for (byte expected : HEADER) {
            if (!in.bytes.hasRemaining() || in.bytes.get() != expected) {
                throw new FrameException("deserialize: not a valid serialized value");
            }
        }
        Object result = readValue(in, 0);
        if (in.bytes.hasRemaining()) {
            throw corrupt();
        }
        return result;
    }

    private static void writeValue(ByteArrayOutputStream out, Object value, int depth) {
        if (depth > MAX_DEPTH) {
            throw new FrameException("serialize: value nested too deeply (possible cycle)");
        }
        if (value instanceof GbFunction fn) {
            if (fn.isBound()) {
                throw new FrameException("serialize: a function value carrying a bound"
                        + " context cannot be serialized -- the name would travel and the context would not");
            }
            out.write(FUNCTION);
            writeBlob(out, fn.name().function());
            String library = fn.name().library();
            out.write(library == null ? 0 : 1);
            if (library != null) {
                writeBlob(out, library);
            }
        } else if (value instanceof Map<?, ?> record) {
            out.write(RECORD);
            writeCount(out, record.size());
            record.forEach((key, item) -> {
                if (!(key instanceof String name)) {
                    throw new FrameException("serialize: record field names must be strings");
                }
                writeBlob(out, name);
                writeValue(out, item, depth + 1);
            });
        } else if (value instanceof String text) {
            out.write(STRING);
            writeBlob(out, text);
        } else if (value instanceof GbNumber number && number.kind() == GbNumber.Kind.INTEGER) {
            out.write(NUMBER);
            out.write(EXACT_INTEGER);
            long bits = number.exactValue().longValueExact();
            for (int i = 0; i < Long.BYTES; i++, bits >>>= 8) {
                out.write((int) bits);
            }
        } else {
            throw new FrameException("serialize: unsupported value in function codec");
        }
    }

    private Object readValue(Reader in, int depth) {
        if (depth > MAX_DEPTH) {
            throw corrupt();
        }
        return switch (in.octet()) {
            case FUNCTION -> {
                String name = in.blob();
                String library = in.octet() != 0 ? in.blob() : null;
                GbFunction fn = registry.get(new GbFunction.Name(name, library));
                if (fn == null || fn.isBound()) {
                    throw corrupt();
                }
                yield fn;
            }
            case RECORD -> {
                int count = in.count();
                Map<String, Object> record = new LinkedHashMap<>();
                for (int i = 0; i < count; i++) {
                    String name = in.blob();
                    Object field = readValue(in, depth + 1);
                    if (record.putIfAbsent(name, field) != null) {
                        throw corrupt();
                    }
                }
                yield record;
            }
            case STRING -> in.blob();
            case NUMBER -> {
                if (in.octet() != EXACT_INTEGER) {
                    throw corrupt();
                }
                long bits = 0;
                for (int i = 0; i < Long.BYTES; i++) {
                    bits |= (long) in.octet() << (8 * i);
                }
                yield GbNumber.integer(bits);
            }
            default -> throw corrupt();
        };
    }

    private static void writeBlob(ByteArrayOutputStream out, String text) {
        byte[] bytes = text.getBytes(StandardCharsets.UTF_8);
        writeCount(out, bytes.length);
        out.writeBytes(bytes);
    }

    private static void writeCount(ByteArrayOutputStream out, int count) {
        while (count >= 0x80) {
            out.write((count & 0x7f) | 0x80);
            count >>>= 7;
        }
        out.write(count);
    }

    private static FrameException corrupt() {
        return new FrameException("deserialize: corrupt or truncated serialized data");
    }

    private record Reader(ByteBuffer bytes) {
        int octet() {
            if (!bytes.hasRemaining()) {
                throw corrupt();
            }
            return Byte.toUnsignedInt(bytes.get());
        }

        int count() {
            long count = 0;
            for (int shift = 0; shift < Integer.SIZE; shift += 7) {
                int next = octet();
                count |= (long) (next & 0x7f) << shift;
                if (next < 0x80) {
                    if (count > bytes.remaining()) {
                        throw corrupt();
                    }
                    return (int) count;
                }
            }
            throw corrupt();
        }

        String blob() {
            byte[] text = new byte[count()];
            bytes.get(text);
            try {
                return StandardCharsets.UTF_8.newDecoder().decode(ByteBuffer.wrap(text)).toString();
            } catch (CharacterCodingException e) {
                throw corrupt();
            }
        }
    }
}
