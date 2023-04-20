package org.fastcheck.bool;

import org.fastcheck.util.BDDExpr;
import org.fastcheck.util.TwoLevelMap;
import soot.jimple.IfStmt;
import soot.jimple.Stmt;

import java.util.Collection;
import java.util.HashSet;

public class Atom extends Terminal {
    public Stmt cond;
    public int val;
    static final int FALSE_BRANCH = 0;
    static final int TRUE_BRANCH = 1;

    private Atom(Stmt c, int val) {
        cond = c;
        this.val = val;
    }
    static TwoLevelMap<Stmt, Integer, BoolExpr> atoms = new TwoLevelMap<Stmt, Integer, BoolExpr>();

    public static BoolExpr get(Stmt c, int b) {
        BoolExpr g = atoms.get(c, b);
        if (g == null) { //如果还未生成该分支条件的原子
            if (c instanceof IfStmt && b == FALSE_BRANCH)  //如果要的是if-else语句的假分支条件
                g = get(c, TRUE_BRANCH).not(); //递归获取真分支，取非
            else {
                if (isTrue(c)) //真布尔常量
                    g = TRUE;
                else if (isFalse(c)) //假布尔常量
                    g = FALSE;
                else
                    g = new Atom(c, b); //创建一个布尔原子
            }
            atoms.put(c, b, g);
        }
        return g;
    }

    public BoolExpr toDNF() {
        return this;
    }

    public BoolExpr toCNF() {
        return this;
    }

    public BDDExpr toBDD() { //Atom转化为BDD，左边是true的BDD，右边是false的BDD
        BDDExpr res = BDDExpr.getExpr(this, TRUE.toBDD(), FALSE.toBDD());
        return res;
    }

    public Collection<Atom> getAtoms() {
        Collection<Atom> s = new HashSet<Atom>();
        s.add(this);
        return s;
    }

    public Stmt getTest() {
        return cond;
    }

    public int getBranchNum() {
        return val;
    }

    @Override
    public String internalString(BoolExpr b) {
        return "c" + id;
    }

    public String longMessage(boolean not){ //生成原子的条件信息
        return message(not, val, cond); //生成分支节点cond的第val条分支的信息
    }
}
