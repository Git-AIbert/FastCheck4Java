package org.fastcheck;

import soot.Scene;
import soot.SootMethod;
import soot.jimple.Stmt;
import soot.jimple.infoflow.InfoflowManager;

import java.util.Collection;
import java.util.HashSet;

public class FastSourceSinkManager {
    protected Collection<String> sourceDefs;
    protected Collection<String> sinkDefs;

    private Collection<SootMethod> sources;
    private Collection<SootMethod> sinks;

    public FastSourceSinkManager(Collection<String> sources, Collection<String> sinks) {
        this.sourceDefs = sources;
        this.sinkDefs = sinks;
    }

    public void initialize() {
        if (sourceDefs != null) {
            sources = new HashSet<>();
            for (String signature : sourceDefs) {
                SootMethod sm = Scene.v().grabMethod(signature); //解析方法签名
                if (sm != null)
                    sources.add(sm);
            }
            sourceDefs = null;
        }

        if (sinkDefs != null) {
            sinks = new HashSet<>();
            for (String signature : sinkDefs) {
                SootMethod sm = Scene.v().grabMethod(signature);
                if (sm != null)
                    sinks.add(sm);
            }
            sinkDefs = null;
        }
    }

    public boolean isSourceMethod(SootMethod method){
        return sources.contains(method);
    }

    public boolean isSinkMethod(SootMethod method){
        return sinks.contains(method);
    }
}
