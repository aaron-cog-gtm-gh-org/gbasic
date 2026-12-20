package org.gbasic.migration.examples;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import org.gbasic.migration.runtime.GbError;
import org.gbasic.migration.runtime.GoldenTestSupport;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * Source: examples/error_test.gb; oracle: examples/error_test.out (produced with the working
 * directory at the repository root, where examples/ exists); spec: docs/specs/error_test.md.
 */
class ErrorTestTest {
    @TempDir Path tmp;

    private String[] run(Path base) {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        ByteArrayOutputStream err = new ByteArrayOutputStream();
        new ErrorTest(base, new PrintStream(out, true, StandardCharsets.UTF_8),
                new PrintStream(err, true, StandardCharsets.UTF_8)).run();
        return new String[] {out.toString(StandardCharsets.UTF_8), err.toString(StandardCharsets.UTF_8)};
    }

    @Test
    void golden() throws Exception { // ERROR-R01..R10 with examples/ present and no missing file
        Files.createDirectories(tmp.resolve("examples"));
        GoldenTestSupport.assertStdout("examples/error_test.gb",
                args -> new ErrorTest(tmp, System.out, System.err).run());
        assertTrue(Files.isRegularFile(tmp.resolve(ErrorTest.LOCK_FILE)), "with lock creates the lock file");
    }

    @Test
    void v01GoldenStderrIsEmpty() throws Exception {
        Files.createDirectories(tmp.resolve("examples"));
        assertEquals("", run(tmp)[1]);
    }

    @Test
    void v02ReadableFileIsPrintedAndNoError() throws Exception { // ERROR-R05 success path
        Files.createDirectories(tmp.resolve("examples"));
        Files.writeString(tmp.resolve(ErrorTest.MISSING_FILE), "hello");
        String out = run(tmp)[0];
        assertTrue(out.contains("invalid function call\nhello\nexplicit failure\n"), out);
    }

    @Test
    void v03LockWithoutDirectorySkipsBody() { // ERROR-R09 open failure: perror on stderr, no error
        String[] result = run(tmp);
        assertEquals("undefined variable: missing_value\n3\n1\n1001\nundefined variable\ndivision by zero\n"
                + "invalid function call\nfile operation\nexplicit failure\nfunction error propagated\ndone\n",
                result[0]);
        assertEquals("examples/tmp_error_lock_test.txt: No such file or directory" + System.lineSeparator(),
                result[1]);
    }

    @Test
    void v04ErrorFieldsOfEachRaise() { // located errors cited in the spec
        GbError e = assertThrows(GbError.class, () -> ErrorTest.undefinedVariable("missing_value", 3, 1));
        assertEquals("undefined variable: missing_value", e.getMessage());
        assertEquals(1001, e.code());
        e = assertThrows(GbError.class, ErrorTest::failer);
        assertEquals("division by zero", e.getMessage());
        assertEquals(1002, e.code());
        assertEquals("division", e.source());
        assertEquals(47, e.line());
        assertEquals(11, e.column());
        e = assertThrows(GbError.class, () -> ErrorTest.undefinedFunction("missing_function", 19, 1));
        assertEquals("undefined function: missing_function -- no function, library function or builtin of that"
                + " name is in scope at this call (has_builtin(\"missing_function\") asks without raising)",
                e.getMessage());
        assertEquals("invalid function call", e.source());
        e = assertThrows(GbError.class, () -> ErrorTest.raise("explicit failure", 33, 1));
        assertEquals(2000, e.code());
        assertEquals("explicit error", e.source());
        ErrorTest port = new ErrorTest(tmp, System.out, System.err);
        e = assertThrows(GbError.class, () -> port.read(ErrorTest.MISSING_FILE, 26, 1));
        assertEquals("could not read file: examples/no_such_error_file.txt (No such file or directory)",
                e.getMessage());
        assertEquals(1004, e.code());
        assertEquals("file operation", e.source());
    }

    @Test
    void v05LockIsReleasedWhenTheBodyFails() throws Exception {
        Files.createDirectories(tmp.resolve("examples"));
        ErrorTest port = new ErrorTest(tmp, System.out, System.err);
        assertThrows(GbError.class, () -> port.withLock(ErrorTest.LOCK_FILE, () -> ErrorTest.raise("x", 60, 5)));
        boolean[] ran = new boolean[1];
        port.withLock(ErrorTest.LOCK_FILE, () -> ran[0] = true);
        assertTrue(ran[0]);
    }
}
