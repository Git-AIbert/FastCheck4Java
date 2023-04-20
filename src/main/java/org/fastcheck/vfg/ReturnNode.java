package org.fastcheck.vfg;

import soot.SootMethod;
import soot.Value;
import soot.jimple.Expr;
import soot.jimple.ReturnStmt;
import soot.jimple.Stmt;

public class ReturnNode extends SinkLikeNode{
    public Stmt ret;
    public ReturnNode(Stmt stmt, SootMethod m) {
        super(m);
        ret = stmt;
    }

    public void setSink() {
        sink = true;
    }
    @Override
    public Value getSinkValue() {
        return ((ReturnStmt)ret).getOp();
    }
    @Override
    public Stmt getCFGNode() {
        return ret;
    }

    public Value getRetVal(){
        return ((ReturnStmt)ret).getOp();
    }

    @Override
    public <I, O> O accept(VFGNodeVisitor<I, O> v, I in) {
        return v.visit(this, in);
    }
}
