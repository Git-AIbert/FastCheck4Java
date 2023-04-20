package org.fastcheck.tag;

import soot.JastAddJ.ASTNode;
import soot.tagkit.AttributeValueException;
import soot.tagkit.Tag;

public class ASTNodeTag implements Tag {

    public static final String NAME = "ASTNodeTag";

    private final ASTNode location;

    public ASTNodeTag(ASTNode l) {
        location = l;
    }

    @Override
    public String getName() {
        return NAME;
    }

    public ASTNode getLocation(){
        return location;
    }

    @Override
    public byte[] getValue() throws AttributeValueException {
        return new byte[0];
    }

    @Override
    public String toString() {
        return "ASTNodeTag{" +
                "location=" + location +
                '}';
    }
}
