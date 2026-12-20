package org.gbasic.migration.examples;

import java.io.IOException;
import java.nio.file.AccessDeniedException;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import org.gbasic.migration.runtime.GbFs;
import org.gbasic.migration.runtime.GbNumber;
import org.gbasic.migration.runtime.GbPrint;
import org.gbasic.migration.runtime.GbXml;
import org.gbasic.migration.runtime.GbXmlException;
import org.gbasic.migration.stdlib.Mdna;

public final class MdnaPrepassTest {
    private static final String SOURCE = "examples/mdna_prepass_test.bas";

    private MdnaPrepassTest() {}

    public static void main(String[] args) {
        if (!run(Path.of("."))) System.exit(1);
    }

    static boolean run(Path root) {
        var parser = new GbXml.HtmlSession();
        var fs = new GbFs(root);
        var warnings = new GbFs.ReadWarnings(System.err);
        var prior = sections(root, fs, warnings, 2024, 10, parser);
        if (prior == null) return false;
        var curr = sections(root, fs, warnings, 2025, 11, parser);
        if (curr == null) return false;
        var diff = Mdna.riskDiff(prior.get("risk_factors"), curr.get("risk_factors"));
        GbPrint.print("== real risk_diff FY2024->FY2025 ==");
        GbPrint.print("prior_sentences=" + diff.get("prior_count") + " current_sentences=" + diff.get("current_count"));
        printCounts(diff);
        var hp = Mdna.hedgeStats(prior.get("mdna"));
        var hc = Mdna.hedgeStats(curr.get("mdna"));
        GbPrint.print("== real hedge density (MD&A) ==");
        printDensity("FY2024", hp);
        printDensity("FY2025", hc);
        GbPrint.print("shift per10k=" + per10k(GbNumber.inexact(rate(hc.get("rate")) - rate(hp.get("rate")))));

        String previous = "We depend on key suppliers for materials. Currency fluctuations may hurt our reported results. Our brand remains concentrated in clogs footwear. Cybersecurity incidents could disrupt operations.";
        String current = "We depend on key suppliers for materials. Currency fluctuations may hurt our reported results. New import tariffs may materially increase our costs. Cybersecurity incidents could disrupt operations. Ongoing litigation risk has increased this year.";
        var synthetic = Mdna.riskDiff(previous, current);
        GbPrint.print("== synthetic risk_diff ==");
        printCounts(synthetic);
        for (Object added : (List<?>) synthetic.get("added")) GbPrint.print("ADDED: " + added);
        for (Object removed : (List<?>) synthetic.get("removed")) GbPrint.print("REMOVED: " + removed);
        GbPrint.print("== hedge_rate spot check ==");
        GbPrint.print("hedgy per10k=" + per10k(Mdna.hedgeRate("We believe results may possibly improve and could likely expand.")));
        GbPrint.print("plain per10k=" + per10k(Mdna.hedgeRate("Revenue was four billion dollars for the year ended.")));
        var scorecard = Map.of("accrual_ratio", GbNumber.parse("0.08"), "m_score", GbNumber.parse("-1.78"),
                "red_flags", List.of("rising DSO", "negative FCF"));
        var evidence = Mdna.evidence(prior, curr, scorecard);
        GbPrint.print("== evidence record ==");
        GbPrint.print("risk_added=" + evidence.get("risk_added_count") + " risk_removed=" + evidence.get("risk_removed_count"));
        GbPrint.print("hedge_shift per10k=" + per10k(evidence.get("hedge_shift")));
        Map<?, ?> carried = (Map<?, ?>) evidence.get("scorecard");
        GbPrint.print("scorecard carried: m_score=" + carried.get("m_score")
                + " red_flags=" + ((List<?>) carried.get("red_flags")).size());
        return true;
    }

    private static Map<String, Object> sections(Path root, GbFs fs, GbFs.ReadWarnings warnings,
                                                int year, int line, GbXml.HtmlSession parser) {
        String path = "examples/fixtures/edgar/tenk_crox_" + year + "_sample.htm";
        Path file = root.resolve(path);
        try {
            if (Files.isDirectory(file)) {
                readError(line, path, "Is a directory");
                return null;
            }
            byte[] html = fs.readJoinedLines(new GbFs.FileRef(path), new GbFs.ReadSite(SOURCE, line, 5), warnings);
            return Mdna.sectionsFromHtmlBytes(html, parser);
        } catch (IOException ex) {
            String reason = ex instanceof NoSuchFileException ? "No such file or directory"
                    : ex instanceof AccessDeniedException ? "Permission denied" : ex.getMessage();
            readError(line, path, reason);
            return null;
        } catch (GbXmlException ex) {
            System.err.println("runtime error at examples/../stdlib/mdna.bas:33:9: " + ex.getMessage());
            return null;
        }
    }

    private static void readError(int line, String path, String reason) {
        System.err.println("runtime error at " + SOURCE + ":" + line
                + ":5: could not read file: " + path + " (" + reason + ")");
    }

    private static void printCounts(Map<String, Object> diff) {
        GbPrint.print("added=" + diff.get("added_count") + " removed=" + diff.get("removed_count")
                + " common=" + diff.get("common_count"));
    }

    private static void printDensity(String label, Map<String, Object> stats) {
        GbPrint.print(label + " hedge=" + stats.get("hedge") + "/" + stats.get("total")
                + " per10k=" + per10k(stats.get("rate")));
    }

    private static double rate(Object value) {
        return value instanceof GbNumber n ? n.doubleValue() : ((Number) value).doubleValue();
    }

    private static String per10k(Object value) {
        if (value == GbPrint.Missing.UNKNOWN) return GbPrint.format(value);
        return GbPrint.format(GbNumber.inexact(rate(value) * 10000).round(0));
    }
}
