package org.fastcheck.sourceSink;

import soot.SootMethod;
import soot.Type;

import java.util.Objects;

public class Source {
    SootMethod method;
    Type type;

    public Source(SootMethod method, Type type) {
        this.method = method;
        this.type = type;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        Source source = (Source) o;
        return Objects.equals(method, source.method)
                && Objects.equals(type, source.type)
                ;
    }

    @Override
    public int hashCode() {
        return Objects.hash(method
                , type
        );
    }

    @Override
    public String toString() {
        return method + "(" + type + ")";
    }
}
