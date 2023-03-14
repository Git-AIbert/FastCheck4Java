package org.fastcheck.vfg;

import soot.SootMethod;
import soot.Value;
import soot.jimple.InvokeStmt;
import soot.jimple.Stmt;

public class SinkNode extends SinkLikeNode{

    Stmt sinkIns;
    int sinkExprNum = 0;

    SinkNode(Stmt ins, int argNum, SootMethod method) {
        super(method);
        sink = true;
        sinkIns = ins;
        sinkExprNum = argNum;
    }

    @Override
    public Stmt getCFGNode() {
        return sinkIns;
    }

    public final Value getSinkValue() {
        return sinkIns.getInvokeExpr().getArg(sinkExprNum);
    }

    @Override
    public <I, O> O accept(VFGNodeVisitor<I, O> v, I in) {
        return v.visit(this, in);
    }
}
