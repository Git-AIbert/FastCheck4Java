package org.fastcheck.sourceSink;

import soot.SootMethod;
import soot.Type;

import java.util.Objects;

public class TaintTransfer {
    public SootMethod method;
    public int from;
    public int to;
    public Type type;

    public static final int BASE = -1;
    private static final String BASE_STR = "base";
    public static final int RESULT = -2;
    private static final String RESULT_STR = "result";

    public TaintTransfer(SootMethod method, int from, int to, Type type) {
        this.method = method;
        this.from = from;
        this.to = to;
        this.type = type;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        TaintTransfer that = (TaintTransfer) o;
        return
                from == that.from && to == that.to &&
                Objects.equals(method, that.method)
                && Objects.equals(type, that.type)
                ;
    }

    @Override
    public int hashCode() {
        return Objects.hash(method
                , from, to, type
        );
    }

    @Override
    public String toString() {
        return method + ": " + toString(from) + " -> " + toString(to) +
                "(" + type + ")";
    }

    /**
     * Coverts string to index.
     */
    static int toInt(String s) {
        switch (s.toLowerCase()) {
            case BASE_STR : return BASE;
            case RESULT_STR : return  RESULT;
            default : return Integer.parseInt(s);
        }
    }

    /**
     * Converts index to string.
     */
    private static String toString(int index) {
        switch (index) {
            case BASE : return  BASE_STR;
            case RESULT : return  RESULT_STR;
            default : return  Integer.toString(index);
        }
    }
}
