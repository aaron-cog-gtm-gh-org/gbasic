package org.gbasic.migration.examples;

import java.nio.file.Path;
import org.gbasic.migration.runtime.GbError;
import org.gbasic.migration.runtime.GbPrint;
import org.gbasic.migration.stdlib.AriDiscover;

/**
 * Port of {@code examples/ari_discover_profile.bas}.
 */
public final class AriDiscoverProfile {
    private static final String SOURCE = "examples/ari_discover_profile.bas";

    private AriDiscoverProfile() {}

    public static void main(String[] args) {
        try {
            run(AriDiscoverInput.CWD, args);
        } catch (GbError error) {
            AriDiscoverInput.fail(error);
        }
    }

    static void run(Path cwd, String[] args) {
        String path = "examples/fixtures/ari_discover/01_branch_activity.rpt";
        if (args != null && args.length > 0) {
            path = args[0];
        }
        String text = AriDiscoverInput.read(cwd, path, SOURCE, 16, 5);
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
