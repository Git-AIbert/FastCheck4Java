package org.testCase;

public class ClassWithFinal<E> {
    public final E[] a;

    public ClassWithFinal(E[] value){
        if (value==null)
            throw new NullPointerException();
        a = value;
    }
}
