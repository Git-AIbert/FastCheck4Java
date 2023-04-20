package org.fastcheck.bool;

import org.fastcheck.util.BDDExpr;
import soot.jimple.Stmt;
import soot.jimple.SwitchStmt;

import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;

public class Not extends BoolExpr {
    public BoolExpr base;

    private Not (BoolExpr g) {
        base = g;
        height = g.height + 1;
    }

    static Map<BoolExpr, BoolExpr> nots = new HashMap<BoolExpr, BoolExpr>();

    static {
        nots.put(TRUE, FALSE);
        nots.put(FALSE, TRUE);
    }

    public static BoolExpr get(BoolExpr t) {
        BoolExpr g = nots.get(t);
        if (g == null) {
            g = new Not(t);
            nots.put(t, g);
            nots.put(g, t);
        }
        return g;
    }

    public BoolExpr toDNF() {
        /* pushes not down */
        if (base instanceof And) {
            And a = (And) base;
            return a.a.not().or(a.b.not()).toDNF();
        }
        if (base instanceof Or) {
            Or a = (Or) base;
            return a.a.not().and(a.b.not()).toDNF();
        }
        return this;
    }

    public BoolExpr toCNF() {
        /* pushes not down */
        if (base instanceof And) {
            And a = (And) base;
            return a.a.not().or(a.b.not()).toCNF();
        }
        if (base instanceof Or) {
            Or a = (Or) base;
            return a.a.not().and(a.b.not()).toCNF();
        }
        return this;
    }

    public BDDExpr toBDD() { //对Not求BDD
        BDDExpr bbdd = base.toBDD(); //把base转换成BDD
        BDDExpr res = BDDExpr.swapTF(bbdd); //交换true和false的结果
        return res;
    }

    public Collection<Atom> getAtoms() {
        Collection<Atom> s = new HashSet<Atom>();
        s.addAll(base.getAtoms());
        return s;
    }

    public boolean containsUnk() {
        return base.containsUnk();
    }

    public Stmt getTest() {
        assert base instanceof Terminal;
        return base.getTest();
    }

    public int getBranchNum() {
        assert base instanceof Atom;
        Atom b = (Atom) base; //not的base
        if (b.cond instanceof SwitchStmt) //如果b代表的不只两个分支，返回-1代表!b不只一个分支
            return -1;
        return 1 - b.val; //如果!b代表一个分支，如果是base是0，则返回1，如果base是1，则返回0
    }

    @Override
    public String internalString(BoolExpr last){
        return "! " + base.internalString(this);
    }

    public String longMessage(boolean not){
        return base.longMessage(true);
    }
}
