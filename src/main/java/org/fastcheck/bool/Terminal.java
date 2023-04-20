package org.fastcheck.bool;

public abstract class Terminal extends BoolExpr {
    static int sid = 0;
    public int id = sid++;
}
