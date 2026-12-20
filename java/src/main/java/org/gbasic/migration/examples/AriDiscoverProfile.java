package org.gbasic.migration.examples;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import org.gbasic.migration.runtime.GbPrint;
import org.gbasic.migration.stdlib.AriDiscover;

/**
 * Port of {@code examples/ari_discover_profile.bas}.
 */
public final class AriDiscoverProfile {
    private AriDiscoverProfile() {}

    public static void main(String[] args) {
        String path = "examples/fixtures/ari_discover/01_branch_activity.rpt";
        if (args != null && args.length > 0) {
            path = args[0];
        }
        String text;
        try {
            Path p0 = Path.of(path);
            if (!Files.exists(p0)) {
                String root = System.getProperty("gbasic.repo.root");
                if (root != null && !root.isEmpty()) {
                    p0 = Path.of(root).resolve(path);
                }
            }
            text = Files.readString(p0, StandardCharsets.UTF_8);
        } catch (IOException ex) {
            throw new UncheckedIOException(ex);
        }
        AriDiscover.Profile p = AriDiscover.profile(text);

        GbPrint.print(AriDiscover.explain(p));
        GbPrint.print("");

        AriDiscover.Furniture f = p.furniture();
        if (f.why() != null && !f.why().isEmpty()) {
            GbPrint.print("furniture: " + f.why());
        } else {
            GbPrint.print("furniture: " + f.lines().size()
                    + " lines over " + f.pages()
                    + " pages, by " + f.evidence());
            for (AriDiscover.Offset off : f.offsets()) {
                GbPrint.print("  offset " + off.offset() + "  " + off.shape());
            }
        }
    }
}
