package org.gbasic.migration.stdlib;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Stream;
import org.gbasic.migration.runtime.GbError;
import org.gbasic.migration.runtime.GbFunction;
import org.gbasic.migration.runtime.GbNumber;
import org.gbasic.migration.runtime.GbPrint;
import org.gbasic.migration.runtime.GbRuntimeException;
import org.gbasic.migration.runtime.GbWarnings;
import org.junit.jupiter.api.DynamicTest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestFactory;

import static org.gbasic.migration.runtime.GbPrint.Missing.UNKNOWN;
import static org.gbasic.migration.runtime.GbValues.record;
import static org.junit.jupiter.api.Assertions.assertEquals;

class AutomationLabDiagnosticsTest {
    private static final String NATIVE_CALLER = "java/src/test/resources/wave-2-08-diagnostics.bas";
    private static final Path ROOT = Path.of(System.getProperty("gbasic.repo.root")).normalize();
    private static final Function<GbNumber, Object> IDENTITY = x -> x;
    private static final Function<GbNumber, Object> LIMITED = x -> x.doubleValue() > 1 ? UNKNOWN : x;

    public static void main(String[] args) throws Exception {
        System.exit(run(args[0]));
    }

    @TestFactory Stream<DynamicTest> nativeDiagnostics() throws Exception {
        var path = ROOT.resolve("java/src/test/resources/wave-2-08-diagnostics.tsv");
        return Files.readAllLines(path).stream().map(line -> line.split("\t", -1)).map(expected ->
                DynamicTest.dynamicTest(expected[0], () -> GbWarnings.inNewRun(() -> compare(expected))));
    }

    @Test void painMalformedMarkupReportsAcceptedStaxDiagnostic() {
        compare(new String[]{"finio_pain001.bad-markup", "1", "",
                "runtime error at stdlib/finio_pain001.bas:82:5: xml: ParseError at [row,col]:[1,4]\n"
                        + "Message: Element type \"a\" must be followed by either attribute specifications, \">\" or \"/>\"."
                        + " (line 1, column 4)\n"});
    }

    private static void compare(String[] expected) {
        var out = new ByteArrayOutputStream();
        var err = new ByteArrayOutputStream();
        var previousOut = System.out;
        var previousErr = System.err;
        int status;
        try (var stdout = new PrintStream(out, true, StandardCharsets.UTF_8);
             var stderr = new PrintStream(err, true, StandardCharsets.UTF_8)) {
            System.setOut(stdout);
            System.setErr(stderr);
            status = run(expected[0]);
        } catch (Exception e) {
            throw new AssertionError(e);
        } finally {
            System.setOut(previousOut);
            System.setErr(previousErr);
        }
        assertEquals(expected[2].replace("\\n", "\n"), out.toString(StandardCharsets.UTF_8), "stdout");
        assertEquals(expected[3].equals("-") ? "" : expected[3].replace("\\n", "\n"),
                err.toString(StandardCharsets.UTF_8), "stderr");
        assertEquals(Integer.parseInt(expected[1]), status, "status");
    }

    private static int run(String scenario) throws Exception {
        try {
            invoke(scenario);
            return 0;
        } catch (GbError e) {
            System.err.printf("runtime error at %s:%d:%d: %s%n", e.source(), e.line(), e.column(), e.getMessage());
            return 1;
        } catch (GbRuntimeException e) {
            System.err.println(e.diagnostic());
            return 1;
        }
    }

    private static Map<String, Object> combine(Map<String, Object> initial, Map<String, Object> overrides) {
        var result = new java.util.LinkedHashMap<>(initial);
        result.putAll(overrides);
        return result;
    }

    private static Frame makeFrame(int count) {
        var rows = new ArrayList<Map<String, Object>>();
        int[] deltas = {-40, 1, 2, 3, 4};
        for (int i = 0; i < count; i++) {
            rows.add(record("cell", Integer.toString(i), "p", "old", "v", 100));
            rows.add(record("cell", Integer.toString(i), "p", "new", "v", 100 + deltas[i]));
        }
        return Frame.fromRows(rows);
    }

    private static void invoke(String scenario) throws Exception {
        var ev = record("kind", "prior_action", "controlled", true, "effect", 1, "about", record("measure", "v", "intervention", "a"));
        var ev2 = combine(ev, record("about", record("measure", "other", "intervention", "a")));
        var ev3 = combine(ev, record("about", record("measure", "v", "intervention", "b")));
        var ctx = record("authority", record("spend_limit", 5));
        var opts = List.of(record("name", "action", "cost", 0, "recovers", 1));
        var df = makeFrame(5);
        var s = record("measure", "v", "period", "p", "baseline", "old", "current", "new", "dimensions", List.of("cell"),
                "comparison", "period_over_period", "null", "siblings");
        var f = Insight.explainChange(df, s);
        switch (scenario) {
            case "scoring.38" -> GbPrint.print(Scoring.woeTable(List.of(record("goods", 1, "bads", 1, "n", 2)), record("orientation", "invalid")));
            case "scoring.50" -> GbPrint.print(Scoring.auc(List.of(), List.of()));
            case "scoring.61" -> GbPrint.print(Scoring.auc(List.of(1, 2), List.of(0, 2)));
            case "scoring.66" -> GbPrint.print(Scoring.auc(List.of(1, 2), List.of(0, 0)));
            case "scoring.86" -> GbPrint.print(Scoring.binNumeric(List.of(1), List.of(0, 1), List.of()));
            case "scoring.91" -> GbPrint.print(Scoring.binNumeric(List.of(1, 2), List.of(0, 1), List.of()));
            case "scoring.95" -> GbPrint.print(Scoring.binNumeric(List.of(1, 2), List.of(0, 1), List.of(2, 1)));
            case "scoring.94" -> GbPrint.print(Scoring.binNumeric(List.of(1, 2), List.of(0, 1), List.of(2, record())));
            case "scoring.121" -> GbPrint.print(Scoring.binNumeric(List.of(record(), 2), List.of(0, 1), List.of(1)));
            case "scoring.134" -> GbPrint.print(Scoring.binCategorical(List.of(1), List.of(0, 1), List.of()));
            case "scoring.139" -> GbPrint.print(Scoring.binCategorical(List.of(1, 2), List.of(0, 1), List.of()));
            case "scoring.144" -> GbPrint.print(Scoring.binCategorical(List.of(1, 2), List.of(0, 1), List.of(record())));
            case "scoring.147" -> GbPrint.print(Scoring.binCategorical(List.of(1, 2), List.of(0, 1), List.of(record("label", "a", "values", List.of(1)), record("label", "a", "values", List.of(2)))));
            case "scoring.162" -> GbPrint.print(Scoring.binCategorical(List.of(1, 2), List.of(0, 1), List.of(record("label", "a", "values", List.of(1)))));
            case "scoring.209" -> GbPrint.print(Scoring.woeTable(List.of(), record()));
            case "scoring.212" -> GbPrint.print(Scoring.woeTable(List.of(record()), null));
            case "scoring.216" -> GbPrint.print(Scoring.woeTable(List.of(record()), record()));
            case "scoring.226" -> GbPrint.print(Scoring.woeTable(List.of(record()), record("orientation", "good_bad", "smoothing", -1)));
            case "scoring.236" -> GbPrint.print(Scoring.woeTable(List.of(record("goods", 0, "bads", 1, "n", 1)), record("orientation", "good_bad")));
            case "scoring.250" -> GbPrint.print(Scoring.woeTable(List.of(record("label", "a", "goods", 0, "bads", 1, "n", 1), record("label", "b", "goods", 1, "bads", 0, "n", 1)), record("orientation", "good_bad")));
            case "scoring.267" -> GbPrint.print(Scoring.woeTable(List.of(record("label", "a", "goods", 1, "bads", 1, "n", 0)), record("orientation", "good_bad")));
            case "scoring.281" -> GbPrint.print(Scoring.woeOf(record("rows", List.of()), "absent"));
            case "scoring.299" -> GbPrint.print(Scoring.auc(List.of(1), List.of(0, 1)));
            case "scoring.328" -> GbPrint.print(Scoring.auc(List.of(record(), 1), List.of(0, 1)));
            case "scoring.360" -> GbPrint.print(Scoring.ks(List.of(1), List.of(0, 1)));
            case "scoring.370" -> GbPrint.print(Scoring.ks(List.of(record(), 1), List.of(0, 1)));
            case "scoring.403" -> GbPrint.print(Scoring.scaling(null));
            case "scoring.407" -> GbPrint.print(Scoring.scaling(record()));
            case "scoring.412" -> GbPrint.print(Scoring.scaling(record("base_score", 1, "base_odds", 0, "pdo", 0)));
            case "scoring.415" -> GbPrint.print(Scoring.scaling(record("base_score", 1, "base_odds", 2, "pdo", 0)));
            case "scoring.430" -> GbPrint.print(Scoring.logOddsOf(record("offset", 0, "factor", GbNumber.parse("1e-400")), 1));
            case "scoring.440" -> GbPrint.print(Scoring.psi(List.of(1), List.of()));
            case "scoring.450" -> GbPrint.print(Scoring.psi(List.of(0), List.of(1)));
            case "scoring.458" -> GbPrint.print(Scoring.psi(List.of(0, 1), List.of(1, 1)));
            case "decision.50" -> GbPrint.print(Decision.calibrate(0));
            case "decision.54" -> GbPrint.print(Decision.calibrate(List.of(record())));
            case "decision.63" -> GbPrint.print(Decision.calibrate(List.of(record("kind", "other"), record())));
            case "decision.62" -> GbPrint.print(Decision.calibrate(List.of(record(), record())));
            case "decision.67" -> GbPrint.print(Decision.calibrate(List.of(record("kind", "prior_action", "controlled", false), record())));
            case "decision.66" -> GbPrint.print(Decision.calibrate(List.of(record("kind", "prior_action"), record())));
            case "decision.72" -> GbPrint.print(Decision.calibrate(List.of(record("kind", "prior_action", "controlled", true), record())));
            case "decision.88" -> GbPrint.print(Decision.calibrate(List.of(record("kind", "prior_action", "controlled", true, "effect", 1), record())));
            case "decision.96" -> GbPrint.print(Decision.calibrate(List.of(ev, ev2)));
            case "decision.103" -> GbPrint.print(Decision.calibrate(List.of(ev, ev3)));
            case "decision.129" -> GbPrint.print(Decision.evaluate(record(), record(), List.of(), record()));
            case "decision.133" -> GbPrint.print(Decision.evaluate(f, ctx, List.of(), record()));
            case "decision.136" -> GbPrint.print(Decision.evaluate(f, ctx, opts, 0));
            case "decision.140" -> GbPrint.print(Decision.evaluate(f, record(), opts, record()));
            case "decision.159" -> GbPrint.print(Decision.evaluate(f, ctx, opts, record()));
            case "decision.165" -> GbPrint.print(Decision.evaluate(f, ctx, opts, record("sizing", "invalid")));
            case "decision.170" -> GbPrint.print(Decision.evaluate(f, ctx, opts, record("sizing", "aggregate")));
            case "decision.182" -> GbPrint.print(Decision.evaluate(f, ctx, List.of(record()), record()));
            case "decision.219" -> GbPrint.print(Decision.evaluate(f, ctx, opts, record("sizing", "leading_cell", "calibration", record())));
            case "decision.224" -> GbPrint.print(Decision.evaluate(f, ctx, opts, record("sizing", "leading_cell", "calibration", record("low", 1, "high", 2, "estimate", 0))));
            case "decision.239" -> GbPrint.print(Decision.evaluate(f, ctx, opts, record("sizing", "leading_cell")));
            case "decision.246" -> GbPrint.print(Decision.evaluate(f, ctx, opts, record("sizing", "leading_cell", "sensitivity_range", List.of(2, 3))));
            case "decision.294" -> GbPrint.print(Decision.evaluate(f, ctx, List.of(record("name", "action", "cost", 2000000000000L, "recovers", 0)), record("sizing", "leading_cell", "sensitivity_range", List.of(0, 2))));
            case "decision.372" -> GbPrint.print(Decision.quantity(0));
            case "decision.376" -> GbPrint.print(Decision.quantity(record()));
            case "decision.385" -> GbPrint.print(Decision.quantity(record("parameter", record(), "map", IDENTITY, "model", "m")));
            case "decision.392" -> GbPrint.print(Decision.quantity(record("parameter", record("estimate", 0, "low", 1, "high", 0), "map", IDENTITY, "model", "m")));
            case "decision.405" -> GbPrint.print(Decision.quantity(record("parameter", record("estimate", 0, "low", 0, "high", 1), "map", 0, "model", "m")));
            case "decision.436" -> GbPrint.print(Decision.quantity(record("parameter", record("estimate", 2, "low", 0, "high", 1), "map", LIMITED, "model", "m")));
            case "decision.443" -> GbPrint.print(Decision.quantity(record("parameter", record("estimate", 1, "low", GbNumber.parse("1e-300"), "high", GbNumber.parse("1e300")), "map", IDENTITY, "model", "m")));
            case "insight.38" -> GbPrint.print(Insight.explainChange(df, 0));
            case "insight.48" -> GbPrint.print(Insight.explainChange(df, combine(s, record("null", UNKNOWN))));
            case "insight.56" -> GbPrint.print(Insight.explainChange(df, combine(s, record("comparison", UNKNOWN))));
            case "insight.62" -> GbPrint.print(Insight.explainChange(df, record()));
            case "insight.66" -> GbPrint.print(Insight.explainChange(df, combine(s, record("comparison", "invalid"))));
            case "insight.73" -> GbPrint.print(Insight.explainChange(df, combine(s, record("null", "invalid"))));
            case "insight.79" -> GbPrint.print(Insight.explainChange(df, combine(s, record("dimensions", List.of()))));
            case "insight.84" -> GbPrint.print(Insight.explainChange(Frame.fromRows(List.of()), s));
            case "insight.89" -> GbPrint.print(Insight.explainChange(df, combine(s, record("dimensions", List.of("missing")))));
            case "insight.95" -> GbPrint.print(Insight.explainChange(df, combine(s, record("measure", "missing"))));
            case "insight.104" -> GbPrint.print(Insight.explainChange(df, combine(s, record("associations", List.of("missing")))));
            case "insight.114" -> GbPrint.print(Insight.explainChange(makeFrame(1), s));
            case "insight.155" -> GbPrint.print(Insight.explainChange(df, combine(s, record("alpha", 0))));
            case "insight.177" -> GbPrint.print(Insight.explainChange(makeFrame(2), s));
            case "insight.219" -> GbPrint.print(Insight.explainChange(df, combine(s, record("repetitions", GbNumber.parse("1.00000000000000001")))));
            case "insight.230" -> GbPrint.print(Insight.explainChange(df, combine(s, record("max_causes", GbNumber.parse("1.99999999999999999")))));
            case "insight.235" -> GbPrint.print(Insight.explainChange(df, combine(s, record("max_causes", GbNumber.parse("9223372036854775808")))));
            case "insight.250" -> GbPrint.print(Insight.explainChange(df, combine(s, record("max_causes", 2))));
            case "insight.278" -> GbPrint.print(Insight.explainChange(df, combine(s, record("null", "siblings_permuted", "draws", 199))));
            case "insight.562" -> GbPrint.print(Insight.weigh(record(), List.of()));
            case "insight.565" -> GbPrint.print(Insight.weigh(f, List.of()));
            case "insight.575" -> GbPrint.print(Insight.weigh(record("contributors", List.of(record("clears", false)), "search", record("dimensions", List.of("cell"))), List.of(record())));
            case "insight.584" -> GbPrint.print(Insight.weigh(f, List.of(record())));
            case "insight.682" -> GbPrint.print(Insight.weigh(f, List.of(record("predicts", record("missing", "0"), "discriminator", "test"))));
            case "insight.1040" -> GbPrint.print(Insight.explainChange(df, combine(s, record("null", "siblings_permuted", "permute_seed", GbNumber.parse("0.5")))));
            case "finio_pain001.449" -> GbPrint.print(FinioPain001.writeDoc(AutomationLabLibraryWitness.read(ROOT.resolve("tests/finio/pain/wrong_currency.xml"))));
            case "finio_pain001.251", "finio_pain001.188" -> {
                var transaction = "<CdtTrfTxInf><Amt><InstdAmt Ccy=\"EUR\">4611686018427.387904</InstdAmt></Amt></CdtTrfTxInf>";
                var blocks = scenario.endsWith(".251") ? "<PmtInf>" + transaction + transaction + "</PmtInf>"
                        : ("<PmtInf>" + transaction + "</PmtInf>").repeat(2);
                var xml = "<Document xmlns=\"urn:iso:std:iso:20022:tech:xsd:pain.001.001.03\"><CstmrCdtTrfInitn>"
                        + blocks + "</CstmrCdtTrfInitn></Document>";
                var registry = AutomationLabLibraryWitness.registry();
                var doc = Finio.readText(registry, new Finio.Raw(xml), Map.of());
                GbPrint.print(FinioPain001.validateDoc(doc));
            }
            case "scoring.woe-overflow" -> {
                GbPrint.print(Scoring.woeTable(List.of(record("label", "x", "goods", 9223372036854775807L, "bads", 9223372036854775807L, "n", 2)), record("orientation", "good_bad", "smoothing", 1)));
                GbPrint.print(Scoring.woeTable(List.of(record("label", "x", "goods", 9223372036854775806L, "bads", 9223372036854775806L, "n", 2), record("label", "y", "goods", 2, "bads", 2, "n", 4)), record("orientation", "good_bad")));
            }
            case "scoring.points-overflow" -> {
                GbPrint.print(Scoring.pointsOf(record("offset", 0, "factor", 9223372036854775807L), 2));
                GbPrint.print(Scoring.pointsOf(record("offset", 9223372036854775807L, "factor", 1), 1));
                GbPrint.print(Scoring.logOddsOf(record("offset", -1, "factor", 2), 9223372036854775807L));
            }
            case "decision.benefit-overflow" -> GbPrint.print(Decision.evaluate(f, ctx, List.of(record("name", "action", "cost", 0, "recovers", 9223372036854775807L)), record("sizing", "leading_cell", "sensitivity_range", List.of(1, 1))).get("expected_value"));
            case "decision.ev-overflow" -> GbPrint.print(Decision.evaluate(f, ctx, List.of(record("name", "action", "cost", -1, "benefit", 9223372036854775807L)), record()).get("expected_value"));
            case "decision.quantity-overflow" -> GbPrint.print(Decision.quantity(record("parameter", record("estimate", 1, "low", 1, "high", 9223372036854775807L), "map", IDENTITY, "model", "m")));
            case "insight.wide-repetitions" -> GbPrint.print(Insight.explainChange(df, combine(s, record("repetitions", 9223372036854775807L))).get("search"));
            case "insight.insufficient-wide-draws" -> GbPrint.print(Insight.explainChange(df, combine(s, record("null", "siblings_permuted", "repetitions", 9223372036854775807L, "draws", 2147483648L))).get("search"));
            case "insight.wide-changes" -> {
                var rows = List.of(record("cell", "a", "p", "old", "v", -1), record("cell", "a", "p", "new", "v", 9223372036854775807L), record("cell", "b", "p", "new", "v", 4000000000L), record("cell", "c", "p", "new", "v", 1), record("cell", "d", "p", "new", "v", 2));
                GbPrint.print(Insight.explainChange(Frame.fromRows(rows), s).get("observation"));
            }
            case "insight.square" -> {
                var rows = List.of(record("cell", "a", "p", "new", "v", 4000000000L), record("cell", "b", "p", "new", "v", 1), record("cell", "c", "p", "new", "v", 2), record("cell", "d", "p", "new", "v", 3));
                GbPrint.print(Insight.explainChange(Frame.fromRows(rows), s).get("strength"));
            }
            case "boundary.scoring" -> {
                GbPrint.print(Scoring.binNumeric(List.of(GbNumber.parse("0.99999999999999999"), GbNumber.parse("1.00000000000000001"), GbNumber.parse("0.99999999999999999e0")), List.of(0, 1, 0), List.of(1)));
                GbPrint.print(Scoring.auc(List.of(9223372036854775807L, GbNumber.parse("9223372036854775808"), GbNumber.parse("9223372036854775809")), List.of(0, 1, 0)));
                GbPrint.print(Scoring.psi(List.of(2147483647, 2147483648L, 2147483649L), List.of(2147483647, 2147483648L, 2147483649L)));
            }
            case "warnings.dedup" -> {
                for (int i = 0; i < 2; i++) {
                    GbPrint.print(Scoring.pointsOf(record("offset", 0, "factor", Long.MAX_VALUE), 2));
                    GbPrint.print(Scoring.pointsOf(record("offset", Long.MAX_VALUE, "factor", 1), 1));
                    invoke("decision.ev-overflow");
                    invoke("insight.square");
                }
            }
            case "scoring.bad-goods" -> GbPrint.print(Scoring.woeTable(List.of(record("label","x","goods","bad","bads",1,"n",2)), record("orientation","good_bad")));
            case "scoring.bad-bads" -> GbPrint.print(Scoring.woeTable(List.of(record("label","x","goods",1,"n",2)), record("orientation","good_bad")));
            case "scoring.bad-pdo" -> GbPrint.print(Scoring.scaling(record("base_score",1,"base_odds",2,"pdo","bad")));
            case "scoring.bad-score" -> GbPrint.print(Scoring.scaling(record("base_score","bad","base_odds",2,"pdo",1)));
            case "scoring.bad-factor" -> GbPrint.print(Scoring.pointsOf(record("offset",0,"factor","bad"),1));
            case "scoring.bad-offset" -> GbPrint.print(Scoring.pointsOf(record("offset","bad","factor",1),1));
            case "scoring.bad-divisor" -> GbPrint.print(Scoring.logOddsOf(record("offset",0,"factor","bad"),1));
            case "scoring.bad-points" -> GbPrint.print(Scoring.logOddsOf(record("offset",0,"factor",1),"bad"));
            case "scoring.psi-overflow" -> GbPrint.print(Scoring.psi(List.of(Long.MAX_VALUE,2),List.of(Long.MAX_VALUE,2)));
            case "scoring.woe-underflow" -> GbPrint.print(Scoring.woeTable(List.of(record("label","x","goods",1,"bads",GbNumber.parse("1e-300"),"n",2), record("label","y","goods",1,"bads",GbNumber.parse("1e300"),"n",2)), record("orientation","good_bad")));
            case "decision.sweep-overflow" -> GbPrint.print(Decision.evaluate(f,ctx,List.of(record("name","action","cost",-1,"benefit",Long.MAX_VALUE),record("name","recovery","cost",0,"recovers",1)),record("sizing","leading_cell","sensitivity_range",List.of(0,Long.MAX_VALUE))).get("expected_value"));
            case "decision.quantity-span" -> GbPrint.print(Decision.quantity(record("parameter",record("estimate",0,"low",-1,"high",Long.MAX_VALUE),"map",IDENTITY,"model","m")).get("recommended"));
            case "insight.shuffle-wide" -> GbPrint.print(Insight.explainChange(df,combine(s,record("null","siblings_permuted","permute_seed",Long.MAX_VALUE))).get("search"));
            case "insight.bad-baseline" -> GbPrint.print(Insight.explainChange(Frame.fromRows(List.of(record("cell", "a", "p", "old", "v", record("bad", 1)))), s));
            case "insight.bad-current" -> GbPrint.print(Insight.explainChange(Frame.fromRows(List.of(record("cell", "a", "p", "new", "v", record("bad", 1)))), s));
            case "scoring.bad-odds" -> GbPrint.print(Scoring.scaling(record("base_score",1,"base_odds","bad","pdo",1)));
            case "decision.bad-limit" -> GbPrint.print(Decision.evaluate(f,record("authority",record("spend_limit","bad")),List.of(record("name","action","cost",0,"benefit",1)),record()));
            case "finio_pain001.empty-source", "finio_pain001.bad-source",
                    "finio_pain001.blank-source", "finio_pain001.bad-closing-tag", "finio_pain001.extra-root",
                    "finio_pain001.bad-markup" -> {
                var raw = new Finio.Raw(switch (scenario) {
                    case "finio_pain001.empty-source" -> "";
                    case "finio_pain001.blank-source" -> " ";
                    case "finio_pain001.bad-closing-tag" -> "<Open></Wrong>";
                    case "finio_pain001.extra-root" -> "<A/><B/>";
                    case "finio_pain001.bad-markup" -> "<a &>";
                    default -> "<Open>";
                });
                var source = Finio.openText(raw, Map.of("format", "iso20022.pain001", "revision", "pain.001.001.03"));
                GbPrint.print(FinioPain001.readSource(source, "pain.001.001.03"));
            }
            case "decision.bad-effect" -> GbPrint.print(Decision.calibrate(List.of(combine(ev,record("effect","bad")),ev)));
            case "insight.bad-draws" -> GbPrint.print(Insight.explainChange(df,combine(s,record("null","siblings_permuted","draws","bad"))));
            case "insight.bad-seed" -> GbPrint.print(Insight.explainChange(df,combine(s,record("null","siblings_permuted","permute_seed",record("bad",1)))));
            case "insight.private-bit" -> GbPrint.print(Insight.permutationBit(record("bad", 1), 2, 3));
            case "decision.private-sweep" -> GbPrint.print(Decision.sweepRecovery(opts, 0, List.of("bad", 1), "action"));
            case "scoring.woe-log-zero" -> GbPrint.print(Scoring.woeTable(List.of(record("label","x","goods",GbNumber.parse("1e-300"),"bads",1,"n",2),record("label","y","goods",GbNumber.parse("1e300"),"bads",1,"n",2)),record("orientation","good_bad")));
            case "scoring.odds-not-number" -> GbPrint.print(Scoring.scaling(record("base_score",1,"base_odds",true,"pdo",1)));
            case "scoring.psi-log-zero" -> GbPrint.print(Scoring.psi(List.of(GbNumber.parse("1e300"),GbNumber.parse("1e300")),List.of(GbNumber.parse("1e-100"),GbNumber.parse("1e223"))));
            case "decision.bad-round-point" -> {
                Function<GbNumber, Object> broken = x -> x.doubleValue() > 0 ? UNKNOWN : "bad";
                GbPrint.print(Decision.quantity(record("parameter", record("estimate", 0, "low", 0, "high", 1),
                        "map", broken, "model", "m")));
            }
            case "decision.bad-estimate" -> {
                var limited = new GbFunction(new GbFunction.Name("limited", null), 1, call -> {
                    Object x = call.argument(0);
                    try {
                        return Decision.Numbers.order(x, GbNumber.integer(1)) == GbNumber.Order.GREATER ? UNKNOWN : x;
                    } catch (IllegalArgumentException e) {
                        throw new GbRuntimeException(1003, e.getMessage(), NATIVE_CALLER, 13, 10);
                    }
                });
                try {
                    GbPrint.print(Decision.quantity(record("parameter", record("estimate", "bad", "low", 0, "high", 1),
                            "map", limited, "model", "m")));
                } catch (GbRuntimeException e) {
                    throw e.addFrame(new GbRuntimeException.Frame("main", null, NATIVE_CALLER, 436, 9));
                }
            }
            case "insight.even-median" -> {
                var rows = Stream.of("a", "b", "c", "d")
                        .map(cell -> record("cell", cell, "p", "old", "v", Long.MAX_VALUE)).toList();
                var search = (Map<?, ?>) Insight.explainChange(Frame.fromRows(rows), s).get("search");
                GbPrint.print(((Map<?, ?>) search.get("detectable")).get("typical_cell"));
            }
            case "insight.baseline-overflow", "insight.current-overflow" -> {
                String period = scenario.equals("insight.baseline-overflow") ? "old" : "new";
                var rows = List.of(record("cell", "a", "p", period, "v", Long.MAX_VALUE),
                        record("cell", "a", "p", period, "v", 1));
                GbPrint.print(Insight.explainChange(Frame.fromRows(rows), s));
            }
            case "scoring.psi-record-expected" -> GbPrint.print(Scoring.psi(List.of(record("bad", 1)), List.of(1)));
            case "scoring.psi-record-actual" -> GbPrint.print(Scoring.psi(List.of(1), List.of(record("bad", 1))));
            case "scoring.psi-string-expected" -> GbPrint.print(Scoring.psi(List.of("1"), List.of(1)));
            case "scoring.psi-string-actual" -> GbPrint.print(Scoring.psi(List.of(1), List.of("1")));
            case "scoring.missing-offset" -> GbPrint.print(Scoring.pointsOf(record("factor", 1), 1));
            case "scoring.missing-factor" -> GbPrint.print(Scoring.pointsOf(record("offset", 1), 1));
            case "scoring.missing-inverse-offset" -> GbPrint.print(Scoring.logOddsOf(record("factor", 1), 1));
            case "scoring.missing-inverse-factor" -> GbPrint.print(Scoring.logOddsOf(record("offset", 1), 1));
            case "scoring.missing-bin-goods" -> GbPrint.print(Scoring.woeTable(List.of(record("bads", 1, "n", 1)), record("orientation", "good_bad")));
            case "scoring.missing-bin-n" -> GbPrint.print(Scoring.woeTable(List.of(record("label", "x", "goods", 1, "bads", 1)), record("orientation", "good_bad")));
            case "scoring.missing-bin-label" -> GbPrint.print(Scoring.woeTable(List.of(record("goods", 1, "bads", 1, "n", 2)), record("orientation", "good_bad")));
            case "scoring.bad-bin-rate" -> GbPrint.print(Scoring.woeTable(List.of(record("label", "x", "goods", 1, "bads", 1, "n", "bad")), record("orientation", "good_bad")));
            case "decision.bad-interval" -> GbPrint.print(Decision.quantity(record("parameter", record("estimate", 0, "low", "bad", "high", 1), "map", IDENTITY, "model", "m")));
            case "decision.bad-range-low" -> GbPrint.print(Decision.evaluate(f, ctx, opts, record("sizing", "leading_cell", "sensitivity_range", List.of("bad", 1))));
            case "decision.bad-range-high" -> GbPrint.print(Decision.evaluate(f, ctx, opts, record("sizing", "leading_cell", "sensitivity_range", List.of(0, "bad"))));
            case "insight.bad-assoc-baseline" -> GbPrint.print(Insight.explainChange(Frame.fromRows(List.of(record("cell", "a", "p", "old", "v", 1, "assoc", record("bad", 1)))), combine(s, record("associations", List.of("assoc")))));
            case "insight.bad-assoc-current" -> GbPrint.print(Insight.explainChange(Frame.fromRows(List.of(record("cell", "a", "p", "new", "v", 1, "assoc", record("bad", 1)))), combine(s, record("associations", List.of("assoc")))));
            case "decision.unknown-benefit-cost" -> GbPrint.print(Decision.evaluate(f, ctx, List.of(record("name", "x", "cost", record("bad", 1), "benefit", 1)), record()));
            case "scoring.array-order" -> GbPrint.print(Scoring.binNumeric(List.of(1, 2), List.of(0, 1), List.of(1, List.of())));
            case "scoring.function-order" -> GbPrint.print(Scoring.binNumeric(List.of(1, 2), List.of(0, 1), List.of(1, new GbFunction(new GbFunction.Name("id", null), 1, call -> call.argument(0)))));
            case "scoring.unknown-order" -> GbPrint.print(Scoring.binNumeric(List.of(1, 2), List.of(0, 1), List.of(1, UNKNOWN)));
            case "scoring.missing-empty-label" -> GbPrint.print(Scoring.woeTable(List.of(record("goods", 0, "bads", 1, "n", 1), record("label", "y", "goods", 1, "bads", 1, "n", 2)), record("orientation", "good_bad")));
            case "scoring.woe-wrong-bin" -> GbPrint.print(Scoring.woeTable(List.of(3), record("orientation", "good_bad")));
            case "scoring.woe-string-bads" -> GbPrint.print(Scoring.woeTable(List.of(record("label", "x", "goods", 1, "bads", "bad", "n", 2)), record("orientation", "good_bad")));
            case "decision.bad-recovers" -> GbPrint.print(Decision.evaluate(f, ctx, List.of(record("name", "x", "cost", 0, "recovers", "bad")), record("sizing", "leading_cell", "sensitivity_range", List.of(0, 1))));
            case "decision.bad-materiality" -> GbPrint.print(Decision.evaluate(f, combine(ctx, record("thresholds", record("v", "bad"))), List.of(record("name", "x", "cost", 0, "benefit", 1)), record()));
            case "decision.bad-cal-low" -> GbPrint.print(Decision.evaluate(f, ctx, opts, record("sizing", "leading_cell", "calibration", record("estimate", 1, "low", "bad", "high", 1))));
            case "decision.bad-cal-high" -> GbPrint.print(Decision.evaluate(f, ctx, opts, record("sizing", "leading_cell", "calibration", record("estimate", 1, "low", 0, "high", "bad"))));
            case "insight.bad-associations" -> GbPrint.print(Insight.explainChange(df, combine(s, record("associations", 8))));
            case "insight.string-baseline" -> GbPrint.print(Insight.explainChange(Frame.fromRows(List.of(record("cell", "a", "p", "old", "v", "bad"), record("cell", "b", "p", "old", "v", 1))), s));
            case "insight.string-current" -> GbPrint.print(Insight.explainChange(Frame.fromRows(List.of(record("cell", "a", "p", "new", "v", "bad"), record("cell", "b", "p", "old", "v", 1))), s));
            case "decision.model-mixed-order" -> GbPrint.print(Decision.quantity(record("parameter", record("estimate", 0, "low", 0, "high", 1),
                        "map", (Function<GbNumber, Object>) x -> x.doubleValue() > 0 ? "bad" : 1, "model", "m")));
            case "decision.model-nonnumeric-range" -> GbPrint.print(Decision.quantity(record("parameter", record("estimate", 0, "low", 0, "high", 1),
                        "map", (Function<GbNumber, Object>) x -> "bad", "model", "m")));
            case "decision.quantity-underflow-denominator" -> GbPrint.print(Decision.quantity(record("parameter", record("estimate", 0, "low", -1, "high", GbNumber.parse("1e-400")),
                        "map", IDENTITY, "model", "m")));
            case "insight.string-assoc" -> GbPrint.print(Insight.explainChange(Frame.fromRows(Stream.of("a", "b", "c", "d")
                        .map(cell -> record("cell", cell, "p", "old", "v", 1, "assoc", "a".equals(cell) ? "bad" : 1)).toList()),
                        combine(s, record("associations", List.of("assoc")))));
            case "insight.net-overflow" -> GbPrint.print(Insight.explainChange(Frame.fromRows(List.of(record("cell", "a", "p", "old", "v", -1),
                        record("cell", "b", "p", "new", "v", Long.MAX_VALUE))), s));
            case "finio.fixed" -> GbPrint.print(Finio.readText(AutomationLabLibraryWitness.registry(),
                    new Finio.Raw(""), record("adapter", "iso20022.pain001", "framing", "fixed")));
            case "finio.terminated" -> GbPrint.print(Finio.readText(AutomationLabLibraryWitness.registry(),
                    new Finio.Raw(""), record("adapter", "iso20022.pain001", "framing", "terminated")));
            case "finio.framing" -> GbPrint.print(Finio.readText(AutomationLabLibraryWitness.registry(),
                    new Finio.Raw(""), record("adapter", "iso20022.pain001", "framing", "bad")));
            case "finio.option" -> GbPrint.print(Finio.readText(AutomationLabLibraryWitness.registry(),
                    new Finio.Raw(""), record("bad", 1)));
            case "finio.adapter" -> GbPrint.print(Finio.readText(AutomationLabLibraryWitness.registry(),
                    new Finio.Raw(""), record("adapter", "bad")));
            case "finio.revision" -> GbPrint.print(Finio.readText(AutomationLabLibraryWitness.registry(),
                    new Finio.Raw(""), record("adapter", "iso20022.pain001", "revision", "bad")));
            default -> throw new IllegalArgumentException(scenario);
        }
    }
}
