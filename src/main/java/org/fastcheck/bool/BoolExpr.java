package org.fastcheck.bool;

import org.fastcheck.Code;
import org.fastcheck.Main;
import org.fastcheck.Options;
import org.fastcheck.PrintDot;
import org.fastcheck.tag.ASTNodeTag;
import org.fastcheck.tag.SwitchTag;
import org.fastcheck.util.BDDExpr;
import soot.JastAddJ.Case;
import soot.JastAddJ.ConstCase;
import soot.JastAddJ.DefaultCase;
import soot.jimple.IfStmt;
import soot.jimple.Stmt;
import soot.jimple.SwitchStmt;
import soot.jimple.internal.JLookupSwitchStmt;
import soot.jimple.internal.JTableSwitchStmt;

import java.util.*;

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

    public Stmt getTest() {
        return null;
    }

    static boolean printed = false;
    public int getBranchNum() {
        if (!printed) {
            printed = true;
            System.out.println("getBranchNum not supported for: " + this);
        }
        return -1;
    }

    public abstract String internalString(BoolExpr last);


    public String longMessage(boolean not){
        return null;
    }

    String message(boolean not, int branch, Stmt cond){ //返回分支节点cond的第branch条分支的信息，如果not为true，条件带!
        String str;

        char pre = not ? '!' : ' ';
        if (cond != null) { //解释一个条件
            String message = null;
            //如果是If
            //1、找到对应的test
            if(cond instanceof IfStmt){
                IfStmt ifStmt = (IfStmt) cond;
                message = ifStmt.getCondition().toString();
            }
            //如果是Switch
            //1、找到对应的test
            //2、找到对应的case
            else if(cond instanceof SwitchStmt){
                SwitchStmt switchStmt = (SwitchStmt) cond;
                message = switchStmt.getKey().toString();

                SwitchTag switchTag = Main.getSwitchTag(switchStmt);

                if(switchTag.isDefault(branch)){
                    message = "[case " + message + " = default]";
                }else {
                    ConstCase constCase = switchTag.getConstCase(branch);
                    message = "[case " + message + " = " + constCase.getValue().constant().intValue() + "]";
                }
            }

            str = String.format("  %c %-30s %s\n", pre, message , PrintDot.location(cond));
        }
        else { //解释true/false/unknown
            if (this == FALSE || this == TRUE)
                str = String.format("  %c %-30s %s\n", pre, this, " trivial ");
            else
                str = String.format("  %c %-30s %s\n", pre, this , " unk [too complex]");
        }
        return str;
    }
}





