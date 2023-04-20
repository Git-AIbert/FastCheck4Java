package org.fastcheck.vfg;

import soot.SootMethod;
import soot.Value;
import soot.jimple.Stmt;

public abstract class SinkLikeNode extends VFGNode {
    boolean sink = false;
    public SinkLikeNode(SootMethod m) {
        super(m);
    }
    public abstract Value getSinkValue();
    public abstract Stmt getCFGNode();
    public boolean isSink() {
        return sink;
    }
}
