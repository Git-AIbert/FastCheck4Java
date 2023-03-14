package org.fastcheck.bool;

import org.fastcheck.Options;
import org.fastcheck.util.BDDExpr;
import soot.jimple.Stmt;

import java.util.Collection;
import java.util.LinkedList;
import java.util.List;

public abstract class BoolExpr {
    public int height = 0;

    public static ConstantAtom TRUE = new ConstantAtom(" true ");
    public static ConstantAtom FALSE = new ConstantAtom(" false ");
    public static ConstantAtom TMP = new ConstantAtom(" tmp ");
    public static ConstantAtom UNK = new ConstantAtom(" ? ");

    public static boolean isTrue(Stmt cond) { //TODO：
//        CoreExpr e = cond.getCoreKid(0); //CFGSwitchNode.test
//        if (e.isNumConstant())
//            return e != CoreExpr.zero;
        return false;
    }

    public static boolean isFalse(Stmt cond) { //TODO：
//        CoreExpr e = cond.getCoreKid(0);
//        if (e.isNumConstant())
//            return e == CoreExpr.zero;
        return false;
    }

    public static BoolExpr getAtom(Stmt c, int b) {
        return Atom.get(c, b);
    }

    public BoolExpr not() {
        if (height >= Options.maxTrackedHeight)
            return UNK;
        return Not.get(this);
    }

    /** return (this && g) */
    public BoolExpr and(BoolExpr g) {
        if (height >= Options.maxTrackedHeight || //如果this和g的高度大于等于树的最大跟踪高度，返回unknown
                g.height >= Options.maxTrackedHeight)
            return UNK;
        return And.get(this, g);
    }

    /** return (this || g) */
    public BoolExpr or(BoolExpr g) {
        if (height >= Options.maxTrackedHeight || //如果this和g的高度大于等于树的最大跟踪高度，返回unknown
                g.height >= Options.maxTrackedHeight)
            return UNK;
        return Or.get(this, g);
    }

    /** convert to disjuntive normal form */
    public abstract BoolExpr toDNF();

    /** convert to conjunctive normal form */
    public abstract BoolExpr toCNF();

    public abstract BDDExpr toBDD();

    public abstract Collection<Atom> getAtoms();

    /** used to flat a dnf formula */
    public void flatDNF(List<List<BoolExpr>> l) {
        List<BoolExpr> li = new LinkedList<BoolExpr>();
        flatDNFhelper(li);
        if (li.size() == 1 && li.contains(FALSE))
            return;

        if (!l.contains(li))
            l.add(li);

    }

    /** used to flat an internal conjunction subformula in a dnf formula */
    public void flatDNFhelper(List<BoolExpr> l) {
        if (l.contains(not())) {
            l.clear();
            l.add(FALSE);
        } else
        if (!l.contains(this))
            l.add(this);
    }

    /** used to flat a cnf formula */
    public void flatCNF(List<List<BoolExpr>> l) { //拍平合取范式
        List<BoolExpr> li = new LinkedList<BoolExpr>();
        flatCNFhelper(li);
        if (li.size() == 1 && li.contains(TRUE)) //li中只有true
            return;

        if (!l.contains(li))
            l.add(li);
    }


    /** used to flat an internal disjunction subformula in a cnf formula */
    public void flatCNFhelper(List<BoolExpr> l) { //拍平合取公式中的内部析取子公式
        if (l.contains(not())) { //如果l中包含this的非，清除l并添加true
            l.clear();
            l.add(TRUE);
        } else
        if (!l.contains(this))
            l.add(this);
    }

    public String toString() {
        if (height > Options.outputHeightLimit)
            return " ... (" + height + ((this == UNK) ? "?" : "" ) + ") ...";
        return internalString(null);
    }

    public boolean containsUnk() {
        return this == UNK;
    }

    public abstract String internalString(BoolExpr last);
}





