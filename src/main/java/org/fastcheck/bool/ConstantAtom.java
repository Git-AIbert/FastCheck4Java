package org.fastcheck.bool;

import org.fastcheck.util.BDDExpr;

import java.util.Collection;
import java.util.HashSet;

public class ConstantAtom extends Terminal {

    String name;

    ConstantAtom(String n) {
        name = n;
    }

    public BoolExpr toDNF() {
        return this;
    }

    public BoolExpr toCNF() {
        return this;
    }

    public BDDExpr toBDD() {
        BDDExpr res = BDDExpr.getExpr(this, null, null);
        return res;
    }

    public Collection<Atom> getAtoms() {
        return new HashSet<Atom>();
    }

    @Override
    public String internalString(BoolExpr e) {
        return name;
    }

    public String longMessage(boolean not){
        return message(not, -1, null);
    }
}