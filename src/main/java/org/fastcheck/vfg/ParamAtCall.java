package org.fastcheck.vfg;

import soot.SootMethod;
import soot.Value;
import soot.jimple.Stmt;

public class ParamAtCall extends VFGNode{
    Stmt call;
    public Value arg;

    ParamAtCall(Stmt stmt, Value value, SootMethod m) {
        super(m);
        call = stmt;
        arg = value;
    }

    @Override
    public Stmt getCFGNode() {
        return call;
    }

    public Value getArg(){
        return arg;
    }

    @Override
    public <I, O> O accept(VFGNodeVisitor<I, O> v, I in) {
        return v.visit(this, in);
    }
}
