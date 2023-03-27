package org.fastcheck.tag;

import soot.SootMethod;
import soot.tagkit.AttributeValueException;
import soot.tagkit.Tag;

public class MethodTag implements Tag {
    public static final String NAME = "MethodTag";

    private final SootMethod method;

    public MethodTag(SootMethod method) {
        this.method = method;
    }

    @Override
    public String getName() {
        return NAME;
    }

    public SootMethod getMethod(){
        return method;
    }

    @Override
    public byte[] getValue() throws AttributeValueException {
        return new byte[0];
    }
}
