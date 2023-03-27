package org.fastcheck.vfg;

import org.fastcheck.Main;
import org.fastcheck.sourceSink.TaintTransfer;
import org.fastcheck.analysis.ReachingDefAnalysis;
import org.fastcheck.bool.BoolExpr;
import org.fastcheck.util.ThreeLevelMap;
import soot.*;
import soot.jimple.*;
import soot.jimple.internal.JInstanceFieldRef;
import soot.jimple.spark.sets.PointsToSetInternal;
import soot.jimple.toolkits.callgraph.CallGraph;
import soot.jimple.toolkits.callgraph.Edge;
import soot.toolkits.scalar.FlowSet;

import java.util.*;

public class VFGraph {

    public ThreeLevelMap<Stmt, Value, Boolean, VFGNode> nodes = new ThreeLevelMap<Stmt, Value, Boolean, VFGNode>();
    public Map<Object, RegionNode> regions = new HashMap<Object, RegionNode>();

    public VFGraph() {
    }

    public void addMethodDependences(SootMethod method, ReachingDefAnalysis reachDef) throws Exception {
        for (Unit unit : method.getActiveBody().getUnits()) {
            assert unit instanceof Stmt;
            Stmt stmt = (Stmt)unit;
            //如果是
            if(stmt instanceof IdentityStmt)
                continue;
            //TODO：对有多个值的语句做合适的处理
            Value defValue = getDefValue(stmt);
            VFGNode node = null;
            //创建新节点
            if(defValue != null && isRelevant(defValue)){
                node = get(stmt, defValue, true, method, -1);
                if(!(defValue instanceof Local)){
                    node.addSucc(getRegion(defValue, stmt, method), BoolExpr.TRUE);
                }
            }
            //如果是非调用的赋值语句，与其等号右侧变量的定义连接
            if(node != null && stmt instanceof AssignStmt && !stmt.containsInvokeExpr()){
                Value rightVal = ((AssignStmt) stmt).getRightOp();
                connectWithDef(method, stmt, rightVal, reachDef.getFlowBefore(stmt), node);
            }
            //如果是有返回值的返回语句
            if(node == null && stmt instanceof ReturnStmt){
                Value retVal = ((ReturnStmt)stmt).getOp();
                VFGNode ret = get(stmt, retVal, false, method, 0);
                connectWithDef(method, stmt, retVal, reachDef.getFlowBefore(stmt), ret);
            }
            //如果是调用语句
            if(stmt.containsInvokeExpr()){
                CallGraph cg = Scene.v().getCallGraph(); //获取调用图
                Iterator<Edge> edgeIterator = cg.edgesOutOf(stmt); //调用图边迭代器
                InvokeExpr invokeExpr = stmt.getInvokeExpr(); //调用表达式
                //TODO：java可变参数
                if(invokeExpr instanceof DynamicInvokeExpr){
                    throw new Exception("未处理的调用类型");
                }
                int isInstanceInvokeExpr = 0;
                if(invokeExpr instanceof InstanceInvokeExpr){
                    //base定值->base
                    isInstanceInvokeExpr = 1;
                    InstanceInvokeExpr instanceInvokeExpr = (InstanceInvokeExpr) invokeExpr;
                    Value baseVal = instanceInvokeExpr.getBase();
                    VFGNode base = get(stmt, baseVal, false, method, -1);
                    connectWithDef(method, stmt, baseVal, reachDef.getFlowBefore(stmt), base);
                }
                //实参定值->实参
                for(int i = 0; i < stmt.getInvokeExpr().getArgCount(); i++){
                    Value argVal = stmt.getInvokeExpr().getArg(i);
                    if(isRelevant(argVal)){
                        VFGNode arg = get(stmt, argVal, false, method, i); //实参节点
                        connectWithDef(method, stmt, argVal, reachDef.getFlowBefore(stmt), arg);
                    }
                }
                while(edgeIterator.hasNext()){
                    SootMethod tgt = edgeIterator.next().tgt();
                    if(tgt != null &&
                            tgt.getSubSignature().equals(invokeExpr.getMethod().getSubSignature())){
                        ArrayList<IdentityStmt> ids = Main.cfgInfo.getIdentityStmts(tgt);
                        //如果是source或sink函数，不对函数内部进行分析
                        if(Main.taintConfig.isSourceMethod(tgt) || Main.taintConfig.isSinkMethod(tgt))
                            break;
                        //如果是transfer函数，直接使用转移规则
                        if(Main.taintConfig.isTransferMethod(tgt)){
                            Set<TaintTransfer> transfers = Main.taintConfig.getTransfers(tgt);
                            for (TaintTransfer transfer : transfers) {
                                VFGNode from = null;
                                VFGNode from_region = null;
                                if(transfer.from == TaintTransfer.BASE && invokeExpr instanceof InstanceInvokeExpr){
                                    InstanceInvokeExpr instanceInvokeExpr = (InstanceInvokeExpr) invokeExpr;
                                    Value baseVal = instanceInvokeExpr.getBase();
                                    SootClass sootClass = Scene.v().getSootClass(baseVal.getType().toString());
//                                    if(transfer.to == TaintTransfer.RESULT)
                                    from = get(stmt, baseVal, false, method, -1);
//                                    else
                                    from_region = getRegion(baseVal, stmt, method);
                                }
                                if(transfer.from >= 0){
                                    Value argVal = stmt.getInvokeExpr().getArg(transfer.from);
                                    from = get(stmt, argVal, false, method, transfer.from);
                                }

                                VFGNode to = null;
                                if(transfer.to == TaintTransfer.RESULT && stmt instanceof AssignStmt){
                                    to = node;
                                }
                                if(transfer.to == TaintTransfer.BASE && invokeExpr instanceof InstanceInvokeExpr){
                                    InstanceInvokeExpr instanceInvokeExpr = (InstanceInvokeExpr) invokeExpr;
                                    Value baseVal = instanceInvokeExpr.getBase();
//                                    to = get(stmt, baseVal, false, method, -1);
                                    to = getRegion(baseVal, stmt, method);
                                }

                                assert from != null;
                                from.addSucc(to, BoolExpr.TRUE);
                                if(from_region != null)
                                    from_region.addSucc(to, BoolExpr.TRUE);
                            }
                            break;
                        }
                        if(!tgt.hasActiveBody()){
                            break;
                        }
                        if(ids == null){
                            for (Unit u : tgt.getActiveBody().getUnits()) {
                                if(u instanceof IdentityStmt){
                                    Main.cfgInfo.addIdentityStmt(tgt, (IdentityStmt) u);
                                }else {
                                    break;
                                }
                            }
                            ids = Main.cfgInfo.getIdentityStmts(tgt);
                        }
                        //base->this
                        if(invokeExpr instanceof InstanceInvokeExpr){
                            InstanceInvokeExpr instanceInvokeExpr = (InstanceInvokeExpr) invokeExpr;
                            Value baseVal = instanceInvokeExpr.getBase();
                            VFGNode base = get(stmt, baseVal, false, method, -1);
                            IdentityStmt identityStmt = ids.get(0);
                            Value thizVal = identityStmt.getLeftOp();
                            VFGNode thiz = get(identityStmt, thizVal, true, tgt, -1);
                            base.addSucc(thiz, BoolExpr.TRUE);
                        }
                        //实参->形参
                        for(int i = 0; i < stmt.getInvokeExpr().getArgCount(); i++){
                            Value argVal = stmt.getInvokeExpr().getArg(i);
                            if(isRelevant(argVal)){
                                VFGNode arg = get(stmt, argVal, false, method, i); //实参节点
                                IdentityStmt identityStmt = ids.get(i + isInstanceInvokeExpr); //形参对应的CFG节点
                                Value parVal = identityStmt.getLeftOp();
                                VFGNode par = get(identityStmt, parVal, true, tgt, i); //形参节点
                                arg.addSucc(par, BoolExpr.TRUE);
                            }
                        }
                        //返回变量->lhs
                        if(node != null){
                            ArrayList<ReturnStmt> rets = Main.cfgInfo.getReturnStmt(tgt);
                            if(rets == null){
                                for (Unit u : tgt.getActiveBody().getUnits()) {
                                    if(u instanceof ReturnStmt){
                                        Main.cfgInfo.addReturnStmt(tgt, (ReturnStmt) u);
                                    }
                                }
                                rets = Main.cfgInfo.getReturnStmts(tgt);
                            }
                            for (ReturnStmt returnStmt : rets) {
                                Value retVal = returnStmt.getOp();
                                VFGNode ret = get(returnStmt, retVal, false, tgt, 0);
                                ret.addSucc(node, BoolExpr.TRUE);
                            }
                        }
                    }
                }
            }
        }
    }

    private static boolean isRelevant(Value e) {
        //TODO：判断e是否是要追踪的表达式
        return true;
    }

    public static Value getDefValue(Stmt stmt){
        List<ValueBox> defBoxes = stmt.getDefBoxes();
        if(defBoxes != null && defBoxes.size() == 1){
            ValueBox valueBox = defBoxes.get(0);
            return valueBox.getValue();
        }
        return null;
    }

    //如果left为true，v是语句stmt中的lhs，该语句在方法method中，如果v是调用语句的形参，则argNum表示的形参的索引，argNum的唯一用处是看是否是sink
    public VFGNode get(Stmt stmt, Value v, boolean left, SootMethod method, int argNum) throws Exception {
        if(v instanceof CastExpr){
            v = ((CastExpr) v).getOp();
        }
        VFGNode node = nodes.get(stmt, v, left);
        if(node == null){
            if(isSinkCall(stmt, argNum)){ //stmt是对sink函数的调用，且传递的是第argNum个参数
                node = new SinkNode(stmt, argNum, method);
            } else if (v == getDefValue(stmt) &&
                    (isSourceCall(stmt) || stmt instanceof AssignStmt)){ //赋值和对source函数的调用都对应 VFG赋值节点
                node = new AssignNode(stmt, method);
            } else if (stmt.containsInvokeExpr()) { //调用
                node = new ParamAtCall(stmt, v, method);
            }else if (stmt instanceof IdentityStmt) { //入口
                node = new ParamAtEntry(v, method);
            } else if (stmt instanceof ReturnStmt){ //返回
                node = new ReturnNode(stmt, method);
            } else {
                throw new Exception("未找到的值流类型");
            }
            nodes.put(stmt, v, left, node);
        }
        return node;
    }

    public static boolean isSourceCall(Stmt n) {
        if (n.containsInvokeExpr()) {
            return Main.taintConfig.isSourceMethod(n.getInvokeExpr().getMethod());
        }
        return false;
    }

    public static boolean isSource(SootMethod method) {
        if (method == null)
            return false;
        return Main.taintConfig.isSourceMethod(method);
    }

    static boolean isSinkCall(Stmt n, int argNum) {
        if (n.containsInvokeExpr()) {
            return Main.taintConfig.isSink(n.getInvokeExpr().getMethod(), argNum);
        }
        return false;
    }

    public VFGNode getRegion(Value v, Stmt where, SootMethod method) throws Exception {
        //首先获取v的指向集
        //然后从指向集中找到哈希值最小的那个Node
        //如果regions中有这个Node，直接返回该Node
        //否则使用v创建一个RegionNode，将<Node, RegionNode>添加到regions中，最后返回
        soot.PointsToAnalysis pta = Scene.v().getPointsToAnalysis();
        if(v instanceof StaticFieldRef){
            StaticFieldRef staticFieldRef = (StaticFieldRef) v;
            SootField field = staticFieldRef.getField();
            PointsToSet pointsToSet = pta.reachingObjects(field);
            return getRegionInternal(v, where, method, pointsToSet);
        }else if(v instanceof InstanceFieldRef){
            InstanceFieldRef instanceFieldRef = (InstanceFieldRef) v;
            Value base = instanceFieldRef.getBase();
            SootField field = instanceFieldRef.getField();
            assert base instanceof Local;
            PointsToSet pointsToSet = pta.reachingObjects((Local) base, field);
            return getRegionInternal(v, where, method, pointsToSet);
        }else if(v instanceof ArrayRef){
            ArrayRef arrayRef = (ArrayRef) v;
            Value base = arrayRef.getBase();
            assert base instanceof Local;
            PointsToSet pointsToSet = pta.reachingObjects((Local) base);
            pointsToSet = pta.reachingObjectsOfArrayElement(pointsToSet);
            return getRegionInternal(v, where, method, pointsToSet);
        }else if(v instanceof Local){ //表示污染Local.taint，区域节点是通过Local.taint表示的，但是该区域是通过local的hashCode检索的
            //查找v的别名
            Local local = (Local)v;
            PointsToSet pointsToSet = pta.reachingObjects(local);
            PointsToSetInternal p2s = (PointsToSetInternal) pointsToSet;
            Integer hashCode = p2s.pointsToSetHashCode();
            //表示该区域
            SootClass sootClass = Scene.v().getSootClass(local.getType().toString());
            AbstractSootFieldRef fieldRef = new AbstractSootFieldRef(sootClass, "taint", G.v().soot_VoidType(), false);
            JInstanceFieldRef instanceFieldRef = new JInstanceFieldRef(local, fieldRef);
            //创建区域，并将其放入regions
            RegionNode regionNode = regions.get(hashCode);
            if(regionNode == null){
                regionNode = new RegionNode(instanceFieldRef);
                regions.put(hashCode, regionNode);
            }
            regionNode.addStmt(method, where);
            return regionNode;
        }

        throw new Exception("未处理的区域类型");
    }

    private VFGNode getRegionInternal(Value v, Stmt where, SootMethod method, PointsToSet pointsToSet) {
        assert pointsToSet instanceof PointsToSetInternal;
        PointsToSetInternal p2s = (PointsToSetInternal) pointsToSet;
        Integer hashCode = p2s.pointsToSetHashCode();
        RegionNode regionNode = regions.get(hashCode);
        if(regionNode == null){
            regionNode = new RegionNode(v);
            regions.put(hashCode, regionNode);
        }
        regionNode.addStmt(method, where);
        return regionNode;
    }

    // 找到方法method中语句where中的v的到达定义语句defs，创建或查找其对应的VFG节点，将其连接到节点node
    private void connectWithDef(SootMethod method, Stmt where,  Value v, FlowSet<Stmt> defs, VFGNode node) throws Exception {
        if(v != null){
            if(v instanceof Local){
                for (Stmt defStmt : defs) {
                    if(defines(defStmt, v, method)){
                        VFGNode def = get(defStmt, v, true, method, -1);
                        BoolExpr b;
                        if(node instanceof RegionNode){
                            b = BoolExpr.TRUE;
                        } else {
                            b = BoolExpr.TMP;
                        }
                        def.addSucc(node, b);
                    }
                }
            } else if( v instanceof StaticFieldRef
                    || v instanceof InstanceFieldRef
                    || v instanceof ArrayRef) {
                getRegion(v, where, method).addSucc(node, BoolExpr.TRUE);
            } else if (v instanceof Expr) {
                //TODO：处理其他Value
//                if (!(v instanceof NewExpr))
//                    throw new Exception("未处理的Value类型");
            }
        }
    }

    private boolean defines(Stmt n, Value v, SootMethod method) throws Exception { //n定义了v吗
        Value defVal = getDefValue(n);
        if (defVal == null) { //如果到达定义n没有进行内存写入，n一定是Entry或Return
            throw new Exception("defines未处理的定义语句");
        }
        return v == defVal; //如果到达定义n对e进行了内存写入，返回true
    }
}
