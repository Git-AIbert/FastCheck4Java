package org.fastcheck.bool;

import org.fastcheck.Options;
import org.fastcheck.util.BDDExpr;
import org.fastcheck.util.TwoLevelMap;

import java.util.Collection;
import java.util.HashSet;
import java.util.LinkedList;
import java.util.List;

public class And extends BoolExpr {
    BoolExpr a;
    BoolExpr b;

    private And(BoolExpr a, BoolExpr b) {
        this.a = a;
        this.b = b;
        height = Math.max(a.height, b.height) + 1;
    }

    /** single object per guard expression: and */
    static TwoLevelMap<BoolExpr, BoolExpr, BoolExpr> ands = new TwoLevelMap<BoolExpr, BoolExpr, BoolExpr>();

    public static BoolExpr get(BoolExpr t, BoolExpr g) {
        BoolExpr r = ands.get(t, g);
        if (r != null)
            return r;

        if (Options.simplifyBoolExpr) {
            if (t == TRUE)
                return g;

            if (g == TRUE)
                return t;

            if (t == FALSE || g == FALSE)
                return FALSE;

            if (t == g)
                return t;

            if ((t instanceof Not) && (((Not)t).base == g))
                r = FALSE;

            if ((g instanceof Not) && (((Not)g).base == t))
                r = FALSE;

        }
        if (r == null)
            r = new And(t, g);

        ands.put(t, g, r);
        return r;
    }

    public BoolExpr toDNF() {
        BoolExpr ga = a.toDNF();
        BoolExpr gb = b.toDNF();
        if (ga instanceof Or) {
            Or o = (Or)ga;
            BoolExpr oa = o.a.and(gb).toDNF();
            BoolExpr ob = o.b.and(gb).toDNF();
            return oa.or(ob);
        }
        if (gb instanceof Or) {
            Or o = (Or)gb;
            BoolExpr oa = o.a.and(ga).toDNF();
            BoolExpr ob = o.b.and(ga).toDNF();
            return oa.or(ob);
        }
        return ga.and(gb);
    }

    @Override
    public BoolExpr toCNF() {
        return a.toCNF().and(b.toCNF());
    }

    @Override
    public BDDExpr toBDD() {
        BDDExpr l = a.toBDD(); //将a转换成BDD
        BDDExpr r = b.toBDD(); //将b转换成BDD
        BDDExpr res = BDDExpr.combineAnd(l, r); //将结果进行and组合
        return res;
    }

    @Override
    public Collection<Atom> getAtoms() {
        Collection<Atom> s = new HashSet<Atom>();
        s.addAll(a.getAtoms());
        s.addAll(b.getAtoms());
        return s;
    }


    public void flatDNFhelper(List<BoolExpr> l) {
        a.flatDNFhelper(l);
        b.flatDNFhelper(l);
        boolean clear = l.contains(FALSE);
        if (!clear)
            for (BoolExpr g : l)
                if (l.contains(g.not())) {
                    clear = true;
                    break;
                }
        if (clear) {
            l.clear();
            l.add(FALSE);
        }
    }

    public void flatCNF(List<List<BoolExpr>> l) {
        a.flatCNF(l);
        b.flatCNF(l);
        List<BoolExpr> tt = new LinkedList<BoolExpr>();
        tt.add(FALSE);
        if (l.contains(tt)) {
            l.clear();
            l.add(tt);
        }
    }

    public boolean containsUnk() {
        return a.containsUnk() || b.containsUnk();
    }

    @Override
    public String internalString(BoolExpr last){
        String s = a.internalString(this) + " and " + b.internalString(this);
        if (last != null && !(last instanceof And))
            s = "(" + s + ")";
        return s;
    }
}

