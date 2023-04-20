package org.fastcheck.vfg;

import org.fastcheck.FastCheck;
import soot.SootMethod;
import soot.Value;
import soot.jimple.IdentityStmt;
import soot.jimple.Stmt;

public class ParamAtEntry extends VFGNode{
    public Stmt stmt;
    public Value par;
    public ParamAtEntry(Stmt identityStmt, Value value, SootMethod m) {
        super(m);
        stmt = identityStmt;
        par = value;
    }

    @Override
    public Stmt getCFGNode() {
//        return FastCheck.cfgInfo.getIdentityStmt(method, par);
        return stmt;
    }

    public Value getPar(){
        return par;
    }

    public boolean hasDef() {
        return true;
    }

    public Value getDef() {
        return par;
    }

    @Override
    public <I, O> O accept(VFGNodeVisitor<I, O> v, I in) {
        return v.visit(this, in);
    }
}
