package org.fastcheck.bool;

import org.fastcheck.Options;
import org.fastcheck.util.BDDExpr;
import org.fastcheck.util.TwoLevelMap;

import java.util.Collection;
import java.util.HashSet;
import java.util.LinkedList;
import java.util.List;

public class Or extends BoolExpr {
    BoolExpr a;
    BoolExpr b;

    private Or(BoolExpr a, BoolExpr b) {
        this.a = a;
        this.b = b;
        height = Math.max(a.height, b.height) + 1;
    }

    /** single object per guard expression: or */
    static TwoLevelMap<BoolExpr, BoolExpr, BoolExpr> ors = new TwoLevelMap<BoolExpr, BoolExpr, BoolExpr>();

    public static BoolExpr get(BoolExpr t, BoolExpr g) {
        BoolExpr r = ors.get(t, g);
        if (r != null)
            return r;

        if (Options.simplifyBoolExpr) {
            //四种简单的情况不加入缓存ors
            if (t == FALSE) //t是false返回g
                return g;

            if (g == FALSE) //g是false返回t
                return t;

            if (t == TRUE || g == TRUE) //有一个是真返回真
                return TRUE;

            if (t == g) //如果t和g相同，返回t
                return t;
            //之后的情况都会加入缓存ors
            if ((t instanceof Not) && (((Not)t).base == g)) //!c or c = true
                r = TRUE;

            if ((g instanceof Not) && (((Not)g).base == t)) //c or !c = true
                r = TRUE;

            if ((t instanceof And) && (g instanceof And)) { //t和g都是and
                And ta = (And) t;
                And gg = (And) g;
                if (ta.a == gg.a) //如果t和g有一项相同，使用反向分配律 (a and b) or (a and c) = a and (b or c)
                    r = ta.a.and(ta.b.or(gg.b));
                else if (ta.a == gg.b)
                    r = ta.a.and(ta.b.or(gg.a));
                else if (ta.b == gg.a)
                    r = ta.b.and(ta.a.or(gg.b));
                else if (ta.b == gg.b)
                    r = ta.b.and(ta.a.or(gg.a));
            }
        }
        if (r == null) //如果不是上面的任何一种情况，生成一个新的or变量
            r = new Or(t, g);

        ors.put(t, g, r);
        return r;
    }

    public BoolExpr toDNF() {
        return a.toDNF().or(b.toDNF());
    }

    public BoolExpr toCNF() { //(a and b) or (c and d)
        BoolExpr ga = a.toCNF(); // ga = (a and b)
        BoolExpr gb = b.toCNF(); // gb = (c and d)
        if (ga instanceof And) { //ga和gb中有一个是and，按照分配律进行规范化
            And o = (And)ga; // o = (a and b)
            BoolExpr oa = o.a.or(gb).toCNF(); // o.a.or(gb) = a or (c and d)     oa = (a or c) and (a or d)
            BoolExpr ob = o.b.or(gb).toCNF(); // o.b.or(gb) = b or (c and d)     ob = (b or c) and (b or d)
            return oa.and(ob); // oa = (a or c) and (a or d) and (b or c) and (b or d)
        }
        if (gb instanceof And) {
            And o = (And)gb;
            BoolExpr oa = o.a.or(ga).toCNF();
            BoolExpr ob = o.b.or(ga).toCNF();
            return oa.and(ob);
        }
        return ga.or(gb);
    }

    public BDDExpr toBDD() {
        BDDExpr l = a.toBDD();
        BDDExpr r = b.toBDD();
        BDDExpr res = BDDExpr.combineOr(l, r);
        return res;
    }

    public Collection<Atom> getAtoms() {
        Collection<Atom> s = new HashSet<Atom>();
        s.addAll(a.getAtoms());
        s.addAll(b.getAtoms());
        return s;
    }

    public void flatDNF(List<List<BoolExpr>> l) {
        a.flatDNF(l);
        b.flatDNF(l);
        List<BoolExpr> tt = new LinkedList<BoolExpr>();
        tt.add(TRUE);
        if (l.contains(tt)) {
            l.clear();
            l.add(tt);
        }
    }

    public void flatCNFhelper(List<BoolExpr> l) {
        a.flatCNFhelper(l);
        b.flatCNFhelper(l);
        boolean clear = l.contains(TRUE); //如果l包含true，代表a和b之一中出现过c以及c的非
        if (!clear)
            for (BoolExpr g : l)
                if (l.contains(g.not())) { //如果a和b中出现过c以及c的非，clear设置为true
                    clear = true;
                    break;
                }
        if (clear) { //如果包含true，使l只包含true
            l.clear();
            l.add(TRUE);
        }
    }

    public boolean containsUnk() {
        return a.containsUnk() || b.containsUnk();
    }

    @Override
    public String internalString(BoolExpr last) {
        String s = a.internalString(this) + " or " + b.internalString(this);
        if (last != null && !(last instanceof Or))
            s = "(" + s + ")";
        return s;
    }
}
