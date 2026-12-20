import org.gbasic.migration.stdlib.Finance;
import org.gbasic.migration.runtime.GbNumber;
import org.gbasic.migration.runtime.GbWarnings;
import org.gbasic.migration.runtime.Money;
class WarningControl {
    public static void main(String[] args) {
        for (String method : args) GbWarnings.inNewRun(() -> {
            var rate=GbNumber.parse("9007199254740993");
            var p=Money.of("USD","-25.000001");
            var z=Money.of("USD","0");
            try {
                switch (method) {
                    case "pv" -> Finance.pv(rate,4,p,z,"end");
                    case "pmt" -> Finance.pmt(rate,4,Money.of("USD","25.000001"),z,"end");
                    case "fv" -> Finance.fv(rate,4,p,z,"end");
                }
            } catch (RuntimeException failure) {
                System.err.println(failure.getMessage());
            }
        });
    }
}
