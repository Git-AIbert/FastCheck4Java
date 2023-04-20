package org.fastcheck.vfg;

import soot.SootField;
import soot.SootMethod;
import soot.Value;
import soot.jimple.Stmt;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

public class RegionNode extends VFGNode{

    public Value rep;
    Map<SootMethod, Set<Stmt>> where;

    public RegionNode(Value value) {
        super(null);
        rep = value;
        where = new HashMap<SootMethod, Set<Stmt>>();
    }

    public void addStmt(SootMethod method, Stmt stmt) {
        Set<Stmt> w = where.get(method);
        if (w == null) {
            w = new HashSet<Stmt>();
            where.put(method, w);
        }
        if (!w.contains(stmt))
            w.add(stmt);
    }

    @Override
    public Stmt getCFGNode() {
        return null;
    }

    public Value getRep(){
        return rep;
    }

    public Map<SootMethod, Set<Stmt>> getwhere(){
        return where;
    }

    @Override
    public <I, O> O accept(VFGNodeVisitor<I, O> v, I in) {
        return v.visit(this, in);
    }
}
