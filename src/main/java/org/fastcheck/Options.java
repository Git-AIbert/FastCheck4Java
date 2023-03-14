package org.fastcheck;

import soot.toolkits.scalar.Pair;

import java.util.ArrayList;
import java.util.List;

public class Options {
    public static int maxTrackedHeight = 30;
    public static int outputHeightLimit = 10;
    public static boolean simplifyBoolExpr = true;
    static final boolean printFW = false;
    public static final List<String> sourceNames;
    public static final List<String> sinkNames;

    public static String taintConfig = "src/main/resources/taint-config.yml";

    static {
        sourceNames = new ArrayList<String>();
        sourceNames.add("<org.testCase.SourceSink: java.lang.String source()>");

        sinkNames = new ArrayList<String>();
        sinkNames.add("<org.testCase.SourceSink: void sink(java.lang.String)>");
        sinkNames.add("<org.testCase.SourceSink: void sink(java.lang.String, int)>");
        sinkNames.add("<org.testCase.SourceSink: void sink(java.lang.String, java.lang.String)>");
    }
}
