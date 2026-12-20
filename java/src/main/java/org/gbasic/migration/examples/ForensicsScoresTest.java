package org.gbasic.migration.examples;

import java.io.PrintStream;
import java.nio.file.Path;
import java.util.Map;
import org.gbasic.migration.runtime.GbPrint;
import org.gbasic.migration.stdlib.Forensics;

import static org.gbasic.migration.examples.ForensicsDistressTest.APPLE;
import static org.gbasic.migration.examples.ForensicsDistressTest.Fixtures;
import static org.gbasic.migration.examples.ForensicsDistressTest.at;
import static org.gbasic.migration.examples.ForensicsDistressTest.fyAt;
import static org.gbasic.migration.examples.ForensicsDistressTest.last;
import static org.gbasic.migration.examples.ForensicsDistressTest.launch;
import static org.gbasic.migration.examples.ForensicsDistressTest.model;
import static org.gbasic.migration.examples.ForensicsDistressTest.round;
import static org.gbasic.migration.runtime.GbText.concat;

public final class ForensicsScoresTest {
    private static final String SOURCE = "examples/forensics_scores_test.bas";
    private static final String JPM = "companyfacts_CIK0000019617.json";

    private ForensicsScoresTest() {}

    public static void main(String[] args) {
        launch(ForensicsScoresTest::run);
    }

    private static void run(Path root, PrintStream out) {
        var fixtures = new Fixtures(root, SOURCE);
        Object appleInput = fixtures.decode(APPLE, 7, 43);
        Object jpmInput = fixtures.decode(JPM, 7, 44);
        var aapl = fixtures.factsRecord(appleInput, 47);
        var accruals = model(SOURCE, 47, () -> Forensics.accruals(aapl));
        int ai = last(accruals);
        GbPrint.print(out, concat("accruals AAPL ", at(accruals, "end", ai, SOURCE, 49, 38),
                " prior=", accruals.get("prior_end").get(ai)));
        GbPrint.print(out, concat("  net_income=", accruals.get("net_income").get(ai),
                " operating_cash_flow=", accruals.get("operating_cash_flow").get(ai),
                " avg_total_assets=", accruals.get("avg_total_assets").get(ai)));
        GbPrint.print(out, "  accrual_ratio=" + round(accruals.get("accrual_ratio").get(ai), 6, SOURCE, 51, 30));

        var apple = model(SOURCE, 54, () -> Forensics.piotroski(aapl));
        int pi = last(apple);
        Object cur = apple.get("end").get(pi), prior = apple.get("prior_end").get(pi);
        GbPrint.print(out, concat("piotroski AAPL ", cur, " prior=", prior));
        GbPrint.print(out, concat("  f_roa=", apple.get("f_roa").get(pi), " f_cfo=", apple.get("f_cfo").get(pi),
                " f_droa=", apple.get("f_droa").get(pi), " f_accrual=", apple.get("f_accrual").get(pi)));
        GbPrint.print(out, concat("  f_dlever=", apple.get("f_dlever").get(pi), " f_dliquid=", apple.get("f_dliquid").get(pi),
                " f_shares=", apple.get("f_shares").get(pi)));
        GbPrint.print(out, concat("  f_dmargin=", apple.get("f_dmargin").get(pi), " f_dturn=", apple.get("f_dturn").get(pi)));
        GbPrint.print(out, concat("  f_score=", apple.get("f_score").get(pi)));
        ingredients(out, aapl, "cur", cur);
        ingredients(out, aapl, "prior", prior);

        var jpmFacts = fixtures.factsRecord(jpmInput, 72);
        var jpm = model(SOURCE, 72, () -> Forensics.piotroski(jpmFacts));
        int ji = last(jpm);
        GbPrint.print(out, concat("piotroski JPM ", at(jpm, "end", ji, SOURCE, 74, 39), ": f_cfo=", jpm.get("f_cfo").get(ji),
                " f_dmargin=", jpm.get("f_dmargin").get(ji), " f_dturn=", jpm.get("f_dturn").get(ji),
                " f_score=", jpm.get("f_score").get(ji)));
    }

    private static void ingredients(PrintStream out, Map<String, ?> facts, String label, Object end) {
        GbPrint.print(out, concat("  ingredients ", label, " ", end, ": ni=", fyAt(facts, "net_income", end),
                " cfo=", fyAt(facts, "operating_cash_flow", end), " ta=", fyAt(facts, "total_assets", end),
                " ltd=", fyAt(facts, "long_term_debt", end)));
        GbPrint.print(out, concat("    ca=", fyAt(facts, "current_assets", end), " cl=", fyAt(facts, "current_liabilities", end),
                " shares=", fyAt(facts, "shares_outstanding", end), " gp=", fyAt(facts, "gross_profit", end),
                " rev=", fyAt(facts, "revenue", end)));
    }
}
