package org.fastcheck.sourceSink;

import soot.SootMethod;

public interface ITaintConfig {
    public boolean isSourceMethod(SootMethod method);

    public boolean isSinkMethod(SootMethod method);

    public boolean isTransferMethod(SootMethod method);
}
