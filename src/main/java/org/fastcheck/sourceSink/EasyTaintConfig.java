package org.fastcheck.sourceSink;

import soot.SootMethod;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class EasyTaintConfig implements ITaintConfig{
    private Set<String> sources;
    private Set<String> sinks;

//    private Set<SootMethod> sourceSet = new HashSet<>();
//    private Set<SootMethod> sinkSet = new HashSet<>();

    public EasyTaintConfig(List<String> sources, List<String> sinks) {
        this.sources = new HashSet<>(sources);
        this.sinks = new HashSet<>(sinks);

//        for (String source : sources) {
//            SootMethod method = Scene.v().getMethod(source);
//            sourceSet.add(method);
//        }
//        for (String sink : sinks) {
//            SootMethod method = Scene.v().getMethod(sink);
//            sinkSet.add(method);
//        }
    }

    @Override
    public boolean isSourceMethod(SootMethod method) {
        return sources.contains(method.getSignature());
    }

    @Override
    public boolean isSinkMethod(SootMethod method) {
        return sinks.contains(method.getSignature());
    }

    @Override
    public boolean isTransferMethod(SootMethod method) {
        return false;
    }
}
