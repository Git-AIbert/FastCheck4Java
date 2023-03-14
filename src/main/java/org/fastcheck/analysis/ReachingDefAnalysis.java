package org.fastcheck.analysis;

import soot.*;
import soot.jimple.Stmt;
import soot.toolkits.graph.UnitGraph;
import soot.toolkits.scalar.ArraySparseSet;
import soot.toolkits.scalar.FlowSet;
import soot.toolkits.scalar.ForwardFlowAnalysis;

import java.util.List;

public class ReachingDefAnalysis extends ForwardFlowAnalysis<Unit, FlowSet<Stmt>> {

    private static final FlowSet<Stmt> EMPTY_SET = new ArraySparseSet<Stmt>();

    public ReachingDefAnalysis(UnitGraph graph) {
        super(graph);
        doAnalysis();

//        System.out.println(graph.getBody().getMethod().getSignature());
//        UnitPatchingChain units = graph.getBody().getUnits();
//        for (Unit unit : units) {
//            System.out.println(unit + ":");
//            System.out.println("    " + getFlowAfter(unit));
//        }
//        System.out.println();
    }

    @Override
    protected FlowSet<Stmt> newInitialFlow() {
        return EMPTY_SET.clone();
    }

    protected FlowSet<Stmt> entryInitialFlow() {
        return EMPTY_SET.clone();
    }

    @Override
    protected void merge(FlowSet<Stmt> in1, FlowSet<Stmt> in2, FlowSet<Stmt> out) {
        in1.union(in2, out);
    }

    @Override
    protected void copy(FlowSet<Stmt> source, FlowSet<Stmt> dest) {
        source.copy(dest);
    }

    @Override
    protected void flowThrough(FlowSet<Stmt> in, Unit unit, FlowSet<Stmt> out) {
//        assert unit instanceof Stmt;
//        FlowSet<Stmt> before = in; //流过unit之前的集合
//        FlowSet<Stmt> after = in.clone(); //流过unit之后的集合
//
//        List<ValueBox> wrBoxes = unit.getDefBoxes(); //定义Box列表
//        if(wrBoxes != null && wrBoxes.size() == 1){
//            Value wr = wrBoxes.get(0).getValue(); //定义的变量
//            if(wr instanceof Local){ //wr是本地变量
//                for(Stmt rd : before){ //对之前的可达定义进行遍历
//                    List<ValueBox> rdBoxes = rd.getDefBoxes();
//                    if(rdBoxes != null && rdBoxes.size() == 1){
//                        Value d = rdBoxes.get(0).getValue();
//                        if(d.equivTo(wr)){
//                            after.remove(rd); //kill原本对wr进行定义的语句
//                        }
//                    }
//                }
//            }
//            after.add((Stmt) unit); //gen新的定义语句
//        }
//
////        if(unit instanceof JReturnStmt){
////            after.add((Stmt) unit); //gen新的定义语句
////        }
//        after.copy(out);
        assert unit instanceof Stmt;
        FlowSet<Stmt> before = in; //流过unit之前的集合
        FlowSet<Stmt> after = in.clone(); //流过unit之后的集合

        List<ValueBox> wrBoxes = unit.getDefBoxes(); //定义Box列表
        if(wrBoxes != null && wrBoxes.size() == 1){
            Value wr = wrBoxes.get(0).getValue(); //定义的变量
            if(wr instanceof Local){ //wr是本地变量
                for(Stmt rd : before){ //对之前的可达定义进行遍历
                    List<ValueBox> rdBoxes = rd.getDefBoxes();
                    if(rdBoxes != null && rdBoxes.size() == 1){
                        Value d = rdBoxes.get(0).getValue(); //之前定义的变量
                        if(d.equivTo(wr)){
                            after.remove(rd); //kill原本对wr进行定义的语句
                        }
                    }
                }
            }
            after.add((Stmt) unit); //gen新的定义语句
        }

//        if(unit instanceof JReturnStmt){
//            after.add((Stmt) unit); //gen新的定义语句
//        }
        after.copy(out);
    }
}
