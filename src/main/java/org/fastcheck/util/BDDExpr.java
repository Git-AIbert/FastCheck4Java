package org.fastcheck.util;

import org.fastcheck.bool.BoolExpr;
import org.fastcheck.bool.Terminal;

/** Bdd representation of boolean formulas to simplify our guards before
 * calling the SAT solver */
public class BDDExpr { //在调用SAT求解器之前使用BDD表示来化简布尔表达式
    Terminal test;
    BDDExpr t;
    BDDExpr f;
    static BDDExpr T = new BDDExpr();
    static BDDExpr F = new BDDExpr();
    static BDDExpr U = new BDDExpr();

    static ThreeLevelMap<BDDExpr, BDDExpr, Terminal, BDDExpr> map = new ThreeLevelMap<BDDExpr, BDDExpr, Terminal, BDDExpr> ();

    static {
        T.test = BoolExpr.TRUE;
        F.test = BoolExpr.FALSE;
        U.test = BoolExpr.UNK;
    }

    public static BDDExpr getExpr(Terminal a, BDDExpr t, BDDExpr f) { //通过map合并同构子树
        if (a == BoolExpr.TRUE )
            return T;
        if (a == BoolExpr.FALSE)
            return F;
        if (a == BoolExpr.UNK)
            return U;

        BDDExpr b = map.get(t,f,a);
        if (b == null) {
            b = new BDDExpr(); //新建一个test为a，true和false分别为t和f的BDD表达式
            b.test = a;
            b.t = t;
            b.f = f;
            map.put(t, f, a, b); //将结果放入map
        }
        return b;
    }

    static boolean larger(BDDExpr a, BDDExpr b) { //a比b大
        return a == U || (a.test.id > b.test.id && b != U);
    }

    public static BDDExpr combineOr(BDDExpr a, BDDExpr b) { //or组合
        if (a == U || b == U)
            return U;

        if (a.test == BoolExpr.TRUE || b.test == BoolExpr.TRUE)
            return T;
        if (a.test == BoolExpr.FALSE)
            return b;
        if (b.test == BoolExpr.FALSE)
            return a;
        if (a == b)
            return a;

        if (a.test == b.test)
            return getExpr(a.test, combineOr(a.t, b.t), combineOr(a.f, b.f));

        if (larger(a,b)) {
            BDDExpr s = a;
            a = b;
            b = s;
        }

        return getExpr(a.test, combineOr(a.t, b), combineOr(a.f, b));

    }

    public static BDDExpr combineAnd(BDDExpr a, BDDExpr b) { //and组合
        if (a == U || b == U)
            return U;

        if (a.test == BoolExpr.FALSE || b.test == BoolExpr.FALSE) //如果有一个的测试条件是false，返回false
            return F;
        if (a.test == BoolExpr.TRUE) //如果a的测试条件是true，结果是b
            return b;
        if (b.test == BoolExpr.TRUE) //如果b的测试条件是true，结果是a
            return a;
        if (a == b) //a和b相同
            return a;

        if (a.test == b.test)  //如果a和b的测试条件相同，对a和b的true和false对应进行and组合 TODO：什么时候test会相同，循环？但是同一条边不会访问两次
            return getExpr(a.test, combineAnd(a.t, b.t), combineAnd(a.f, b.f));

        if (larger(a,b)) { //如果a比b更大，交换a和b
            BDDExpr s = a;
            a = b;
            b = s;
        }

        return getExpr(a.test, combineAnd(a.t, b), combineAnd(a.f, b)); //分别将a的t和f与b进行and

    }

    public static BDDExpr swapTF(BDDExpr n) { //交换true和false的结果
        if (n == T)
            return F;
        if (n == F)
            return T;
        if (n == U)
            return U;
        return getExpr(n.test, swapTF(n.t), swapTF(n.f));
    }

    public void simplify() { //移除冗余节点
        if (t != null) {
            t.simplify(); //对true进行递归
            while (t.t == t.f && t.t != null) //如果true是冗余节点（其true和false的结果相同），移除true
                t = t.t;
        }
        if (f != null) {
            f.simplify();
            while (f.t == f.f && f.t != null)
                f = f.t;
        }
    }

    public String toString() {
        String s = " [ ";
        if (t != null && t != F) //如果t不是false
            s += test + ((t != T) ? " && " + t : ""); //如果t不是true，s = test && t，否则s = test

        if (f != null && f != F) { //如果f不是false
            if (t != null && t != F) //如果已经有了t部分，需要加上||
                s += " || ";
            s += "!" + test + ((f != T) ? " && " + f : ""); //如果f不是true，s = !test && f，否则s = !test
        }
        if (t == null && f == null) //如果t和f都是null，BDD是true或false或unknown，也就是二元决策图中的叶节点
            s += test;
        s += "]";
        return s;
    }

    public BoolExpr toGuard() { //将BDD转换为BoolExpr
        if (t == null && f == null) //如果true和false都为null，该BDD是true或false或unknown
            return test;

        BoolExpr s = null;
        if (t != null) //如果true不是null
            s = test.and(t.toGuard()); //对test和true的递归结果进行and运算
        else //如果true是null
            s = BoolExpr.FALSE; //该布尔表达式为false

        if (f != null)
            s = s.or(test.not().and(f.toGuard())); //s和（对test的not和false的递归结果进行and运算的结果）进行or运算

        return s;
    }
}