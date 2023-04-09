package org.fastcheck.vfg;

import soot.SootMethod;
import soot.Value;
import soot.jimple.Stmt;

public class ParamAtCall extends VFGNode{
    Stmt call;
    private Value arg;
    public boolean isWrapper;

    ParamAtCall(Stmt stmt, Value value, SootMethod m, boolean isWrapper) {
        super(m);
        call = stmt;
        arg = value;
        this.isWrapper = isWrapper;
    }

    @Override
    public Stmt getCFGNode() {
        return call;
    }

    public Value getArg(){
        return arg;
    }

    public boolean isWrapper() {
        return isWrapper;
    }

    @Override
    public <I, O> O accept(VFGNodeVisitor<I, O> v, I in) {
        return v.visit(this, in);
    }
}
