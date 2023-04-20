package org.fastcheck.vfg;

import soot.SootMethod;
import soot.Value;
import soot.jimple.Expr;
import soot.jimple.Stmt;

public class AssignNode extends VFGNode{
    Stmt assign;
    AssignNode(Stmt stmt, SootMethod m) {
        super(m);
        assign = stmt;
    }

    @Override
    public Stmt getCFGNode() {
        return assign;
    }

    public boolean hasDef() {
        return true;
    }

    public Value getDef() {
        return assign.getDefBoxes().get(0).getValue();
    }

    @Override
    public <I, O> O accept(VFGNodeVisitor<I, O> v, I in) {
        return v.visit(this, in);
    }
}
