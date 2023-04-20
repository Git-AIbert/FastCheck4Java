package org.fastcheck.sourceSink;

import soot.SootMethod;

import java.util.Objects;

public class Sink {
    SootMethod method;
    int index;

    public Sink(SootMethod method, int index) {
        this.method = method;
        this.index = index;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        Sink sink = (Sink) o;
        return index == sink.index
                && Objects.equals(method, sink.method)
                ;
    }

    @Override
    public int hashCode() {
        return Objects.hash(method
                , index
        );
    }

    @Override
    public String toString() {
        return method + "/" + index;
    }
}
