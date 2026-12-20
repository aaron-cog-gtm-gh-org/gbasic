package org.gbasic.migration.examples;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Path;
import java.time.Instant;
import java.util.List;

import org.gbasic.migration.runtime.GbDateTime;
import org.gbasic.migration.runtime.GbFs;
import org.gbasic.migration.runtime.GbFs.FileRef;

import static org.gbasic.migration.runtime.GbPrint.print;

public final class NapFsTest {
    private NapFsTest() {}

    public static void main(String[] args) {
        try {
            run(GbFs.defaultBase());
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    public static void run(Path base) throws IOException {
        GbFs fs = new GbFs(base);
        String folder = "examples/nap_fs_fixture/";
        FileRef empty = new FileRef(folder + "empty.txt");
        FileRef known = new FileRef(folder + "known.txt");
        FileRef binary = new FileRef(folder + "binary.bin");
        FileRef large = new FileRef(folder + "large.txt");
        FileRef dest = new FileRef(folder + "dest.txt");
        FileRef temp = new FileRef(folder + "temp.txt");
        FileRef newDest = new FileRef(folder + "newdest.txt");
        FileRef spaced = new FileRef(folder + "name with spaces.txt");
        FileRef uni = new FileRef(folder + "greek_pi_π.txt");
        FileRef uniTemp = new FileRef(folder + "greek_pi_π.tmp");
        List<FileRef> files = List.of(empty, known, binary, large, dest, temp, newDest, spaced, uni, uniTemp);
        deleteExisting(fs, files);

        fs.write(empty, "");
        print(fs.fileSize(empty));
        fs.write(known, "hello");
        print(fs.fileSize(known));
        fs.write(binary, "a\0b\0c");
        print(fs.fileSize(binary));
        fs.write(large, "0123456789".repeat(1000));
        print(fs.fileSize(large));

        GbDateTime modified = fs.fileModified(known);
        print("datetime");
        print(!modified.value().isAfter(GbDateTime.utc(Instant.now()).value()));

        fs.write(dest, "OLD");
        fs.write(temp, "NEW-CONTENT");
        print(fs.atomicReplace(temp, dest));
        print(fs.read(dest));
        print(fs.exists(temp));
        print(fs.exists(dest));

        fs.write(temp, "FRESH");
        print(fs.atomicReplace(temp, newDest));
        print(fs.read(newDest));
        print(fs.exists(temp));

        fs.write(spaced, "spaces work");
        print(fs.fileSize(spaced));
        fs.write(uni, "π");
        print(fs.fileSize(uni));
        fs.write(uniTemp, "replaced");
        print(fs.atomicReplace(uniTemp, uni));
        print(fs.read(uni));

        deleteExisting(fs, files);
    }

    private static void deleteExisting(GbFs fs, List<FileRef> files) throws IOException {
        for (FileRef file : files) {
            if (fs.exists(file)) {
                fs.delete(file);
            }
        }
    }
}
