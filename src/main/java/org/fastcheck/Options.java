package org.fastcheck;

import soot.toolkits.scalar.Pair;

import java.util.ArrayList;
import java.util.List;

public class Options {

    public static final String OUTDIR = "output";
    static final boolean printallVFG = false;
    public static boolean genDot = true;
    public static boolean genHtml = true;
    public static boolean notToSink = false;
    public static int maxTrackedHeight = 30;
    public static int outputHeightLimit = 10;
    public static boolean simplifyBoolExpr = true;
    static final boolean printFW = false; //TODO:false
    public static boolean cleanupPath = true;
    public static String taintConfig = "src/main/resources/taint-config.yml";
}
