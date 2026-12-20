package org.gbasic.migration.examples;

import java.io.IOException;
import java.io.PrintStream;
import java.nio.channels.FileChannel;
import java.nio.channels.FileLock;
import java.nio.charset.StandardCharsets;
import java.nio.file.AccessDeniedException;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;

import org.gbasic.migration.runtime.GbError;
import org.gbasic.migration.runtime.GbErrorState;
import org.gbasic.migration.runtime.GbNumber;
import org.gbasic.migration.runtime.GbPrint;

/**
 * Port of {@code examples/error_test.gb}: {@code on error goto next}, {@code if error},
 * {@code error.*} details, a {@code goto label} handler, an error propagating out of a function,
 * and an error inside {@code with lock}. Relative paths resolve against {@code baseDir} (the
 * process working directory from {@link #main}), as the source runtime resolves them against its
 * working directory. Spec: docs/specs/error_test.md.
 */
public final class ErrorTest {
    static final String MISSING_FILE = "examples/no_such_error_file.txt";
    static final String LOCK_FILE = "examples/tmp_error_lock_test.txt";

    private final Path baseDir;
    private final PrintStream out;
    private final PrintStream err;
    private final GbErrorState error = new GbErrorState();

    public ErrorTest(Path baseDir, PrintStream out, PrintStream err) {
        this.baseDir = baseDir;
        this.out = out;
        this.err = err;
    }

    public static void main(String[] args) {
        new ErrorTest(Path.of(""), System.out, System.err).run();
    }

    public void run() {
        // :1 on error goto next -- each failing statement below is abandoned and the next one runs.
        next(() -> print(undefinedVariable("missing_value", 3, 1)));                  // :3
        if (error.check()) {                                                          // :4
            print(error.message());                                                   // :5
            print(error.line());                                                      // :6
            print(error.column());                                                    // :7
            print(error.code());                                                      // :8
            print(error.source());                                                    // :9
            error.clear();                                                            // :10
        }

        next(() -> divide(GbNumber.integer(1), GbNumber.integer(0), 13, 7));           // :13 x = 1 / 0
        if (error.check()) {                                                          // :14
            print(error.message());                                                   // :15
            error.clear();                                                            // :16
        }

        next(() -> undefinedFunction("missing_function", 19, 1));                     // :19
        if (error.check()) {                                                          // :20
            print(error.source());                                                    // :21
            error.clear();                                                            // :22
        }

        next(() -> print(read(MISSING_FILE, 26, 1)));                                 // :25-26
        if (error.check()) {                                                          // :27
            print(error.source());                                                    // :28
            error.clear();                                                            // :29
        }

        // :32 on error goto failed -- the error at :33 jumps to `failed:` (:36), skipping :34.
        try {
            raise("explicit failure", 33, 1);                                         // :33
            print("not reached");                                                     // :34
        } catch (GbError e) {
            error.jumped(e);
        }
        print(error.message());                                                       // :40
        if (error.check()) {                                                          // :41 the jump acknowledged it
            print("NOT PRINTED -- the jump acknowledged it");                         // :42
        }
        error.clear();                                                                // :44

        // :51 on error goto next
        next(() -> print(failer()));                                                  // :52
        if (error.check()) {                                                          // :53
            print("function error propagated");                                       // :54
            error.clear();                                                            // :55
        }

        next(() -> withLock(LOCK_FILE, () -> raise("locked failure", 60, 5)));        // :58-61
        if (error.check()) {                                                          // :62
            print(error.message());                                                   // :63
            error.clear();                                                            // :64
        }

        // :67 on error stop -- a further error would end the program; none is raised.
        print("done");                                                                // :68
    }

    /** :46-49: the division error leaves the function; {@code return 99} never runs. */
    static long failer() {
        divide(GbNumber.integer(1), GbNumber.integer(0), 47, 11);
        return 99;
    }

    private void next(Runnable statement) {
        try {
            statement.run();
        } catch (GbError e) {
            error.caught(e);
        }
    }

    private void print(Object value) {
        GbPrint.print(out, value);
    }

    /** The name is not bound anywhere in the source, so reading it is always refused (code 1001). */
    static Object undefinedVariable(String name, long line, long column) {
        throw new GbError("undefined variable: " + name, 1001, "undefined variable", line, column);
    }

    /** The name is neither a function, a library function nor a builtin (code 1003). */
    static void undefinedFunction(String name, long line, long column) {
        throw new GbError("undefined function: " + name + " -- no function, library function or builtin of that"
                + " name is in scope at this call (has_builtin(\"" + name + "\") asks without raising)",
                1003, "invalid function call", line, column);
    }

    /** gBASIC {@code /}: binary division, refused for a zero divisor (code 1002, source "division"). */
    static GbNumber divide(GbNumber left, GbNumber right, long line, long column) {
        try {
            return left.divide(right);
        } catch (ArithmeticException zero) {
            throw new GbError(zero.getMessage(), 1002, "division", line, column);
        }
    }

    /** {@code error "text"}: code 2000, source "explicit error". */
    static void raise(String message, long line, long column) {
        throw new GbError(message, 2000, "explicit error", line, column);
    }

    /** {@code read(f)}: the whole file as text, or a refusal naming the path and reason (code 1004). */
    String read(String path, long line, long column) {
        try {
            return new String(Files.readAllBytes(baseDir.resolve(path)), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new GbError("could not read file: " + path + " (" + reason(e) + ")", 1004, "file operation",
                    line, column);
        }
    }

    /**
     * {@code with lock(f) ... end with}: create the file if missing, hold an exclusive lock for the
     * body, release it afterwards (also when the body fails). When the file cannot be opened the
     * source runtime writes {@code path: reason} to stderr and skips the body without an error.
     */
    void withLock(String path, Runnable body) {
        FileChannel channel;
        try {
            channel = FileChannel.open(baseDir.resolve(path), StandardOpenOption.CREATE, StandardOpenOption.READ,
                    StandardOpenOption.WRITE);
        } catch (IOException e) {
            err.println(path + ": " + reason(e));
            return;
        }
        try (channel; FileLock ignored = channel.lock()) {
            body.run();
        } catch (IOException e) {
            err.println(path + ": " + reason(e));
        }
    }

    private static String reason(IOException e) {
        if (e instanceof NoSuchFileException) {
            return "No such file or directory";
        }
        if (e instanceof AccessDeniedException) {
            return "Permission denied";
        }
        return e.getMessage();
    }
}
