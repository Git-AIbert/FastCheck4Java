package org.fastcheck.tag;

import soot.JastAddJ.Case;
import soot.JastAddJ.ConstCase;
import soot.JastAddJ.DefaultCase;
import soot.JastAddJ.Expr;
import soot.tagkit.AttributeValueException;
import soot.tagkit.Tag;
import soot.util.Cons;

import java.util.ArrayList;

public class SwitchTag implements Tag {
    public static final String NAME = "SwitchTag";

    private final Expr test;
    private final DefaultCase defaultCase;
    private final ArrayList<ConstCase> constCases;

    public SwitchTag(Expr test, DefaultCase defaultCase, ArrayList<ConstCase> constCases) {
        this.test = test;
        this.defaultCase = defaultCase;
        this.constCases = constCases;
    }

    @Override
    public String getName() {
        return NAME;
    }

    public Expr getTest() {
        return test;
    }

    public boolean isDefault(int branch){
        return branch == constCases.size() && defaultCase != null;
    }

    public DefaultCase getDefaultCase() {
        return defaultCase;
    }

    public ConstCase getConstCase(int branch){
        if(branch < 0){
            return null;
        }
        if(branch < constCases.size()){
            return constCases.get(branch);
        }
        return null;
    }

    @Override
    public byte[] getValue() throws AttributeValueException {
        return new byte[0];
    }
}
