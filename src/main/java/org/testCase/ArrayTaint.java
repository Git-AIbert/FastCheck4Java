package org.testCase;


public class ArrayTaint {
    public static void main(String[] args) {
        String tainted = SourceSink.source();

        String[] array = new String[2];
        array[1] = "neutral";
        array[0] = tainted;

        ClassWithFinal<String> c = new ClassWithFinal<String>(array);
        String[] taintTaint = c.a;
        String y = taintTaint[0];

        SourceSink.sink(y);
    }
}
