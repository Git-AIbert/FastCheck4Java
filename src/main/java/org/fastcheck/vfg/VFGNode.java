package org.fastcheck.vfg;

import org.fastcheck.bool.BoolExpr;
import soot.SootMethod;
import soot.Value;
import soot.jimple.Stmt;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public abstract class VFGNode {

    boolean visiting = false;

    static int sid = 0;
    public int id = sid++;

    protected SootMethod method;

    public List<VFGNode> succs = new ArrayList<VFGNode>();

    public Map<VFGNode, BoolExpr> guards = new HashMap<VFGNode, BoolExpr>();

    public List<VFGNode> preds = new ArrayList<VFGNode>();

    VFGNode(SootMethod m) {
        method = m;
    }

    public SootMethod getMethod(){
        return method;
    }

    public abstract Stmt getCFGNode();

    void addSucc(VFGNode succ, BoolExpr c) {
        addSucc(succ);
        BoolExpr old = guards.get(succ);
        if (old == null) {
            assert c != null;
        } else
            c = old.or(c);
        guards.put(succ, c);
    }

    void addSucc(VFGNode succ) {
        if (!succs.contains(succ)) {
            succs.add(succ);
            succ.preds.add(this);
        }
    }

    public boolean isSink() {
        return false;
    }

    public boolean hasDef() {
        return false;
    }

    public Value getDef() {
        return null;
    }

    public static interface VFGNodeVisitor<I,O> {

        public O visit(AssignNode n, I in);

        public O visit(SinkNode n, I in);

        public O visit(ParamAtCall n, I in);

        public O visit(ParamAtEntry n, I in);

        public O visit(RegionNode n, I in);

        public O visit(ReturnNode n, I in);
    }

    public abstract <I,O> O accept(VFGNodeVisitor<I,O> v, I in);
}


