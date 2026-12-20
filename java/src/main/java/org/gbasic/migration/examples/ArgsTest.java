package org.gbasic.migration.examples;

import org.gbasic.migration.runtime.GbPrint;

public final class ArgsTest {
    private ArgsTest() {}

    public static void main(String[] args) {
        GbPrint.print("argc: " + args.length);
        if (args.length > 0) {
            GbPrint.print("first: " + args[0]);
        }
        for (String arg : args) {
            GbPrint.print("arg: " + arg);
        }
    }
}
