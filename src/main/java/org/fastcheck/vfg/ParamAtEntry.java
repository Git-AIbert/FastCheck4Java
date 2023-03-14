package org.fastcheck.vfg;

import org.fastcheck.Main;
import soot.SootMethod;
import soot.Value;
import soot.jimple.Stmt;

public class ParamAtEntry extends VFGNode{
    public Value par;
    public ParamAtEntry(Value value, SootMethod m) {
        super(m);
        par = value;
    }

    @Override
    public Stmt getCFGNode() {
        return Main.cfgInfo.getIdentityStmt(method, par);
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
